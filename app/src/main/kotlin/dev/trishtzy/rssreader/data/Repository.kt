package dev.trishtzy.rssreader.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

class Repository(private val store: Store, private val http: Http) {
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
    suspend fun setSaved(id: Long, saved: Boolean) = change { store.setSaved(id, saved) }
    suspend fun addFolder(name: String) = change { store.addFolder(name) }
    suspend fun moveFeed(id: Long, folder: String) = change { store.moveFeed(id, folder) }
    suspend fun removeFeed(id: Long) = change { store.removeFeed(id) }

    private suspend fun <T> change(block: () -> T): T = withContext(Dispatchers.IO) {
        val result = block()
        synchronized(store) { state.value = Library(
                store.folders(), store.feeds(), store.articles(), loaded = true,
                keptFeeds = store.feeds(removed = true), keptArticles = store.articles(removed = true),
            ) }
        result
    }
}
