package dev.trishtzy.rssreader.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * What the app knows without reading articles: the feeds, and counts. Articles are read a page at a time
 * through [Repository.articles], because a large library holds far too many to keep in memory.
 */
data class Library(
    val folders: List<String> = emptyList(),
    val feeds: List<Feed> = emptyList(),
    val loaded: Boolean = false,
    /** Feeds no longer subscribed to that saved articles came from. Not shown in Sources or refreshed. */
    val keptFeeds: List<Feed> = emptyList(),
    /** Unread articles per subscribed feed. Feeds with none are left out. */
    val unread: Map<Long, Int> = emptyMap(),
    val saved: Int = 0,
    /** Whether anything is stored at all, including saved articles from feeds since unsubscribed. */
    val hasArticles: Boolean = false,
    /** Goes up with every change, so a list knows to read its articles again. */
    val revision: Long = 0,
) {
    val everyFeed: List<Feed> get() = feeds + keptFeeds

    /** The feeds a selection draws from. */
    fun feedsOf(selection: Selection): List<Feed> = when (selection) {
        is Selection.Folder -> feeds.filter { it.folder == selection.name }
        is Selection.OneFeed -> feeds.filter { it.id == selection.id }
        else -> feeds
    }

    fun unread(selection: Selection): Int = feedsOf(selection).sumOf { unread[it.id] ?: 0 }
}

/** The id after [current] in the queue, skipping articles that no longer exist. [existing] picks those out of a few ids. */
fun nextInQueue(queue: List<Long>, current: Long, existing: (List<Long>) -> Set<Long>): Long? {
    val at = queue.indexOf(current)
    return if (at < 0) null else queue.drop(at + 1).chunked(100).firstNotNullOfOrNull { ids ->
        existing(ids).let { stored -> ids.firstOrNull { it in stored } }
    }
}

/** How far a running refresh has come. */
data class Refreshing(val done: Int, val total: Int)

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

/** How a refresh went: the feeds that failed, and how many of those never answered at all. */
data class Refreshed(val failed: Int, val unreachable: Int = 0)

/** A site that answered, but not with the feed. */
class HttpStatusException(val status: Int) : IOException("HTTP $status")

/** Whether a failure says nothing about the site: no answer came, as when the device is offline. */
fun isUnreachable(e: Throwable): Boolean = e is IOException && e !is HttpStatusException && !refusesSecureConnection(e)

class Repository(
    private val store: Store,
    private val http: Http,
    /** Without it, pictures of saved articles stay on the web. */
    private val images: SavedImages? = null,
    private val archive: Archive = WaybackMachine(),
    private val pollEvery: Long = 5_000,
    /** How many feeds are fetched at once, and how many of those from one site. */
    private val workers: Int = 12,
    private val perHost: Int = 3,
    /** While a refresh runs, what it has brought so far is shown this often. */
    private val showEvery: Long = 1_500,
) {
    private val state = MutableStateFlow(Library())
    val library: StateFlow<Library> = state
    private val progress = MutableStateFlow<Refreshing?>(null)
    /** Null when no refresh is running. */
    val refreshing: StateFlow<Refreshing?> = progress
    private var plan: RefreshPlan? = null
    private val planLock = Any()

    /** The newest [limit] articles of [selection]. */
    suspend fun articles(selection: Selection, limit: Int = -1): List<Article> =
        withContext(Dispatchers.IO) { store.articles(selection, limit) }

    suspend fun article(id: Long): Article? = withContext(Dispatchers.IO) { store.article(id) }

    /**
     * Where Next article leads from [current], or null on the last one. [queue] is the part of a list that had
     * been read when the article was opened. Past its end, the rest of that list, [from], is asked for the next one.
     */
    suspend fun next(queue: List<Long>, current: Long, from: Selection? = null): Long? = withContext(Dispatchers.IO) {
        nextInQueue(queue, current, store::existing) ?: from?.let { store.after(it, current) }
    }

    suspend fun search(query: String, limit: Int): Found = withContext(Dispatchers.IO) {
        val context = currentCoroutineContext()
        // Stops reading as soon as the answer is no longer wanted, such as when another letter is typed.
        search(query, state.value.everyFeed, limit) { each -> store.scan { context.isActive && each(it) } }
    }

    suspend fun load() = change { }

    suspend fun discover(url: String): List<FeedCandidate> = withContext(Dispatchers.IO) { Discovery(http).find(url) }

    /** Returns false when already subscribed. */
    suspend fun subscribe(candidate: FeedCandidate, folder: String): Boolean = change {
        val feed = candidate.feed
        val id = store.addFeed(candidate.url, feed.siteUrl, feed.title, folder) ?: return@change false
        store.saveArticles(id, feed, null, null, System.currentTimeMillis())
        true
    }

    /** Returns how many feeds were new. They have no articles until the next [refresh]. */
    suspend fun importOpml(bytes: ByteArray): Int = change {
        Opml.parse(bytes).count { feed ->
            val url = normalizeInput(feed.url) ?: return@count false
            store.addFeed(url, feed.siteUrl, feed.title.ifEmpty { hostOf(url) }, feed.folder.ifEmpty { "Other" }) != null
        }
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

    /**
     * Refreshes every feed, those in [first] before the rest, and returns how many could not be reached.
     * What has arrived is shown as it goes. [onShown] is called once the feeds in [first] are done and listed,
     * or with [first] empty, each time more is listed: the wait for something new is over, though the refresh
     * goes on. It may be called more than once. While a refresh is already running this joins it instead:
     * feeds subscribed since are added, [first] moves to the front, and null is returned at once.
     */
    suspend fun refresh(first: Set<Long> = emptySet(), onShown: () -> Unit = {}): Refreshed? = withContext(Dispatchers.IO) {
        val plan = synchronized(planLock) {
            plan?.let {
                it.add(store.feedStates())
                it.prefer(first)
                return@withContext null
            }
            RefreshPlan(store.feedStates(), first, perHost).also { plan = it }
        }
        var failed = 0
        var unreachable = 0
        try {
            coroutineScope {
                // Null is the tick of a clock: time to list what has arrived, even while slow feeds are still out.
                val fetched = Channel<Pair<FeedState, Throwable?>?>(Channel.UNLIMITED)
                val clock = launch {
                    while (true) {
                        delay(showEvery)
                        fetched.send(null)
                    }
                }
                var active = 0
                var unseen = false
                while (true) {
                    while (active < workers) {
                        val feed = plan.take() ?: break
                        active++
                        launch { fetched.send(feed to refreshFeed(feed)) }
                    }
                    progress.value = Refreshing(plan.finished, plan.total)
                    if (active == 0) {
                        if (synchronized(planLock) { plan.isEmpty.also { if (it) this@Repository.plan = null } }) break
                        // Feeds joined between the last look and that check. Nothing is running, so look again, not wait.
                        continue
                    }
                    val answer = fetched.receive()
                    if (answer == null) {
                        if (unseen) {
                            load()
                            unseen = false
                            if (plan.everything) onShown()
                        }
                        continue
                    }
                    val (feed, failure) = answer
                    active--
                    plan.done(feed)
                    if (failure != null) failed++
                    if (failure != null && isUnreachable(failure)) unreachable++
                    unseen = true
                    if (plan.preferredDone()) {
                        load()
                        unseen = false
                        onShown()
                    }
                }
                clock.cancel()
                if (unseen) load()
            }
        } finally {
            synchronized(planLock) { if (this@Repository.plan === plan) this@Repository.plan = null }
            progress.value = null
        }
        Refreshed(failed, unreachable)
    }

    /** Moves these feeds to the front of a running refresh, such as when another folder is opened. */
    fun prefer(first: Set<Long>) = synchronized(planLock) { plan?.prefer(first) }

    // One broken feed must not stop the others. Sources shows which one failed.
    private fun refreshFeed(feed: FeedState): Throwable? = fetch(feed).onFailure { store.setFailed(feed.id, true) }.exceptionOrNull()

    /** Saves what the feed has now and returns the address that answered. A failure changes nothing. */
    private fun fetch(feed: FeedState): Result<String> = try {
        val result = http.get(feed.url, feed.etag, feed.lastModified)
        when (result.status) {
            // A feed unsubscribed while its answer was on the way is not a failure. Nothing is stored for it.
            200 -> store.saveArticles(
                feed.id, FeedParser.parse(result.body, result.url, result.charset),
                result.etag, result.lastModified, System.currentTimeMillis(),
            )
            304 -> store.setFailed(feed.id, false)
            else -> throw HttpStatusException(result.status)
        }
        Result.success(result.url)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun html(articleId: Long): String = withContext(Dispatchers.IO) { store.html(articleId) }
    suspend fun setRead(ids: Collection<Long>, read: Boolean) = change { store.setRead(ids, read) }

    /** Marks everything unread in [selection] as read and returns what that was, so it can be undone. */
    suspend fun markAllRead(selection: Selection): List<Long> = change {
        store.unreadIds(selection).also { store.setRead(it, true) }
    }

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
        val article = store.article(articleId) ?: return@withContext Snapshot()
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
    suspend fun renameFolder(from: String, to: String): Boolean = change { store.renameFolder(from, to) }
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
        synchronized(store) {
            state.value = Library(
                store.folders(), store.feeds(), loaded = true, keptFeeds = store.feeds(removed = true),
                unread = store.unread(), saved = store.savedCount(), hasArticles = store.hasArticles(),
                revision = state.value.revision + 1,
            )
        }
        result
    }
}
