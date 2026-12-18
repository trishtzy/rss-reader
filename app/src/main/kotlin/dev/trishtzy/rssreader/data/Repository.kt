package dev.trishtzy.rssreader.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.IOException

data class Library(
    val folders: List<String> = emptyList(),
    val feeds: List<Feed> = emptyList(),
    val articles: List<Article> = emptyList(),
    val loaded: Boolean = false,
    /** Feeds no longer subscribed to that saved articles came from. Not shown in Sources or refreshed. */
    val keptFeeds: List<Feed> = emptyList(),
    /** Saved articles from [keptFeeds]. They appear in Saved and in search, never in Today. */
    val keptArticles: List<Article> = emptyList(),
) {
    /** Every stored article, newest first, including saved ones from feeds since unsubscribed. */
    val everyArticle: List<Article>
        get() = if (keptArticles.isEmpty()) articles else (articles + keptArticles).sortedByDescending { it.publishedAt }
    val everyFeed: List<Feed> get() = feeds + keptFeeds
}

/** How a feed answered when asked to connect without encryption. */
enum class Connection { Secure, Insecure, Failed }

/** What saving an article managed to keep. */
data class Snapshot(
    /** Whether the full article was copied from its own page. False when the feed's text is all there is. */
    val fullCopy: Boolean = false,
    /** Null when publishing was not asked for. */
    val archive: Published? = null,
)

enum class Published { New, Existing, Failed }

class Repository(
    private val store: Store,
    private val http: Http,
    /** Without it, pictures of saved articles stay on the web. */
    private val images: SavedImages? = null,
    private val archive: Archive = WaybackMachine(),
    private val pollEvery: Long = 5_000,
) {
    private val state = MutableStateFlow(Library())
    val library: StateFlow<Library> = state

    suspend fun load() = change { }

    suspend fun discover(url: String): List<FeedCandidate> = withContext(Dispatchers.IO) { Discovery(http).find(url) }

    /** Returns false when already subscribed. */
    suspend fun subscribe(candidate: FeedCandidate, folder: String): Boolean = change {
        val feed = candidate.feed
        val id = store.addFeed(candidate.url, feed.siteUrl, feed.title, folder) ?: return@change false
        store.saveArticles(id, feed, null, null, System.currentTimeMillis())
        true
    }

    /** Returns how many feeds were new. */
    suspend fun importOpml(bytes: ByteArray): Int {
        val added = change {
            Opml.parse(bytes).count { feed ->
                val url = normalizeInput(feed.url) ?: return@count false
                store.addFeed(url, feed.siteUrl, feed.title.ifEmpty { hostOf(url) }, feed.folder.ifEmpty { "Other" }) != null
            }
        }
        if (added > 0) refresh()
        return added
    }

    /**
     * Call once the person agreed to read this feed without encryption. The secure address is tried
     * first, because a feed fails for many reasons, and only a site that refuses it is switched over.
     */
    suspend fun connectInsecurely(feedId: Long): Connection = change {
        val feed = store.feedStates().firstOrNull { it.id == feedId } ?: return@change Connection.Failed
        val refused = fetch(FeedState(feed.id, feed.url, null, null)).fold({ return@change Connection.Secure }, { it })
        if (!refusesSecureConnection(refused)) return@change Connection.Failed
        val url = insecure(feed.url)
        val reached = fetch(FeedState(feed.id, url, null, null)).getOrElse { return@change Connection.Failed }
        // A redirect to a secure address is better than what was agreed to.
        if (isInsecure(reached)) store.setUrl(feed.id, url).let { Connection.Insecure }
        else store.setUrl(feed.id, reached).let { Connection.Secure }
    }

    fun exportOpml(): String = Opml.write(state.value.feeds)

    /** Refreshes every feed and returns how many could not be reached. */
    suspend fun refresh(): Int = withContext(Dispatchers.IO) {
        val limit = Semaphore(6)
        val results = coroutineScope {
            store.feedStates().map { feed -> async { limit.withPermit { refreshFeed(feed) } } }.awaitAll()
        }
        load()
        results.count { !it }
    }

    // One broken feed must not stop the others. Sources shows which one failed.
    private fun refreshFeed(feed: FeedState): Boolean = fetch(feed).onFailure { store.setFailed(feed.id, true) }.isSuccess

    /** Saves what the feed has now and returns the address that answered. A failure changes nothing. */
    private fun fetch(feed: FeedState): Result<String> = try {
        val result = http.get(feed.url, feed.etag, feed.lastModified)
        when (result.status) {
            200 -> store.saveArticles(
                feed.id, FeedParser.parse(result.body, result.url, result.charset),
                result.etag, result.lastModified, System.currentTimeMillis(),
            )
            304 -> store.setFailed(feed.id, false)
            else -> throw IOException("HTTP ${result.status}")
        }
        Result.success(result.url)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun html(articleId: Long): String = withContext(Dispatchers.IO) { store.html(articleId) }
    suspend fun setRead(ids: Collection<Long>, read: Boolean) = change { store.setRead(ids, read) }

    suspend fun setSaved(id: Long, saved: Boolean) = change {
        store.setSaved(id, saved)
        if (!saved) images?.delete(id)
    }

    /**
     * Makes a saved article independent of the web: copies the full text from its own page when that has
     * more than the feed sent, and stores its pictures. With [publishWith], also asks archive.org for a
     * public snapshot, which sends the article's address there.
     */
    suspend fun snapshot(articleId: Long, publishWith: ArchiveKeys? = null): Snapshot = withContext(Dispatchers.IO) {
        val article = state.value.everyArticle.firstOrNull { it.id == articleId } ?: return@withContext Snapshot()
        val feed = state.value.everyFeed.firstOrNull { it.id == article.feedId }
        val web = article.link.startsWith("http://", true) || article.link.startsWith("https://", true)
        val fullCopy = web && copyPage(article, feed)
        copyImages(article)
        val published = if (web && publishWith != null) publish(article, publishWith) else null
        load()
        Snapshot(fullCopy, published)
    }

    private fun copyPage(article: Article, feed: Feed?): Boolean = runCatching {
        // Agreeing to read a feed without encryption covers that site's own pages, and nothing else.
        val sameInsecureSite = feed != null && isInsecure(feed.url) && hostOf(feed.url) == hostOf(article.link)
        val page = http.get(if (sameInsecureSite) article.link else secure(article.link), null, null)
        if (page.status != 200) return false
        val text = page.body.toString(runCatching { charset(page.charset!!) }.getOrDefault(Charsets.UTF_8))
        val found = Readable.extract(text, page.url) ?: return false
        fun words(html: String) = ArticleBody.words(ArticleBody.parse(html, page.url))
        // The feed's own text stays unless the page clearly has more of the article.
        if (words(found) < words(store.feedHtml(article.id)) * MORE_THAN_FEED) return false
        store.setFullCopy(article.id, found)
        true
    }.getOrDefault(false)

    private fun copyImages(article: Article) {
        val images = images ?: return
        val pictures = ArticleBody.parse(store.html(article.id), article.link).filterIsInstance<Block.Image>().map { it.url }.distinct()
        var room = MAX_IMAGE_BYTES
        for (url in pictures.take(MAX_IMAGES)) {
            val bytes = runCatching { http.get(url, null, null).takeIf { it.status == 200 }?.body }.getOrNull() ?: continue
            if (bytes.isEmpty() || bytes.size > room) continue
            room -= bytes.size
            images.write(article.id, url, bytes)
        }
    }

    private suspend fun publish(article: Article, keys: ArchiveKeys): Published {
        val captured = runCatching {
            val job = archive.start(article.link, keys)
            var status: Capture = Capture.Pending
            var waited = 0L
            while (status == Capture.Pending && waited < MAX_CAPTURE_WAIT) {
                delay(pollEvery)
                waited += pollEvery
                status = archive.status(job, keys)
            }
            (status as? Capture.Done)?.url
        }.onFailure { if (it is CancellationException) throw it }.getOrNull()
        // An older public snapshot is better than none.
        val url = captured ?: runCatching { archive.closest(article.link) }.getOrNull() ?: return Published.Failed
        store.setArchiveUrl(article.id, url)
        return if (captured != null) Published.New else Published.Existing
    }

    /** The stored copy of one of a saved article's pictures, as an address the reader can load. */
    fun savedImage(articleId: Long, url: String): String? = images?.find(articleId, url)?.toURI()?.toString()
    suspend fun addFolder(name: String) = change { store.addFolder(name) }
    suspend fun moveFeed(id: Long, folder: String) = change { store.moveFeed(id, folder) }
    suspend fun removeFeed(id: Long) = change { store.removeFeed(id) }

    private companion object {
        const val MORE_THAN_FEED = 1.2
        const val MAX_IMAGES = 30
        const val MAX_IMAGE_BYTES = 40 * 1024 * 1024
        const val MAX_CAPTURE_WAIT = 120_000L
    }

    private suspend fun <T> change(block: () -> T): T = withContext(Dispatchers.IO) {
        val result = block()
        synchronized(store) { state.value = Library(
                store.folders(), store.feeds(), store.articles(), loaded = true,
                keptFeeds = store.feeds(removed = true), keptArticles = store.articles(removed = true),
            ) }
        result
    }
}
