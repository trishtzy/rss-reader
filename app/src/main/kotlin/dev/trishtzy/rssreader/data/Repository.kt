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
)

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

    private fun refreshFeed(feed: FeedState): Boolean = try {
        val result = http.get(feed.url, feed.etag, feed.lastModified)
        when (result.status) {
            200 -> store.saveArticles(
                feed.id, FeedParser.parse(result.body, result.url, result.charset),
                result.etag, result.lastModified, System.currentTimeMillis(),
            )
            304 -> store.setFailed(feed.id, false)
            else -> throw IOException("HTTP ${result.status}")
        }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // One broken feed must not stop the others. Sources shows which one failed.
        store.setFailed(feed.id, true)
        false
    }

    suspend fun html(articleId: Long): String = withContext(Dispatchers.IO) { store.html(articleId) }
    suspend fun setRead(ids: Collection<Long>, read: Boolean) = change { store.setRead(ids, read) }
    suspend fun setSaved(id: Long, saved: Boolean) = change { store.setSaved(id, saved) }
    suspend fun addFolder(name: String) = change { store.addFolder(name) }
    suspend fun moveFeed(id: Long, folder: String) = change { store.moveFeed(id, folder) }
    suspend fun removeFeed(id: Long) = change { store.removeFeed(id) }

    private suspend fun <T> change(block: () -> T): T = withContext(Dispatchers.IO) {
        val result = block()
        synchronized(store) { state.value = Library(store.folders(), store.feeds(), store.articles(), loaded = true) }
        result
    }
}
