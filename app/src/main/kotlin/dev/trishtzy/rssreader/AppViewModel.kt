package dev.trishtzy.rssreader

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.trishtzy.rssreader.data.Article
import dev.trishtzy.rssreader.data.Connection
import dev.trishtzy.rssreader.data.Feed
import dev.trishtzy.rssreader.data.Library
import dev.trishtzy.rssreader.data.Opml
import dev.trishtzy.rssreader.data.Published
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.Selection
import dev.trishtzy.rssreader.data.Snapshot
import dev.trishtzy.rssreader.data.Refreshed
import dev.trishtzy.rssreader.ui.SearchState
import dev.trishtzy.rssreader.ui.grouped
import dev.trishtzy.rssreader.ui.Tab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** A screen that covers the tabs. */
sealed interface Overlay {
    data class Reader(val articleId: Long) : Overlay
    data object AddFeed : Overlay
    data object Search : Overlay
}

data class UiState(
    val tab: Tab = Tab.Today,
    val overlay: Overlay? = null,
    /** What Today is narrowed to. At most one of these is set. */
    val folder: String? = null,
    val feedId: Long? = null,
    /** The list the open article came from, so Next article follows the order on screen. */
    val queue: List<Long> = emptyList(),
    /** The list [queue] is the first part of, when it had more to read. Next article carries on into it. */
    val queueFrom: Selection? = null,
    /** Set while search is open, also underneath an article opened from it, so closing the article returns to it. */
    val search: SearchState? = null,
    /** A refresh is running. [refreshingShown] is true until the feeds on screen have been fetched. */
    val refreshing: Boolean = false,
    val refreshingShown: Boolean = false,
    /** Shown once in a snackbar. */
    val message: String? = null,
)

/** Navigation and actions shared between screens. State used by one screen stays with that screen. */
class AppViewModel(application: Application) : AndroidViewModel(application) {
    val repository: Repository = (application as ReaderApp).repository!!
    val library: StateFlow<Library> = repository.library
    val preferences = ReaderPreferences(application)
    private val state = MutableStateFlow(UiState(folder = preferences.todayFolder))
    val ui: StateFlow<UiState> = state

    init {
        viewModelScope.launch {
            repository.load()
            // The remembered folder may have lost its last feed since the app was open.
            if (state.value.folder !in library.value.feeds.map { it.folder }) showFolder(null, tab = state.value.tab)
            refresh()
        }
    }

    fun selectTab(tab: Tab) {
        // Tapping Today again clears the filter.
        if (tab == state.value.tab && tab == Tab.Today) showFolder(null) else state.update { it.copy(tab = tab) }
    }

    /** Null shows every folder. The choice is remembered for the next time the app opens. */
    fun showFolder(folder: String?, tab: Tab = Tab.Today) {
        preferences.todayFolder = folder
        state.update { it.copy(tab = tab, folder = folder, feedId = null) }
        preferShown()
    }

    fun showFeed(feedId: Long) {
        preferences.todayFolder = null
        state.update { it.copy(tab = Tab.Today, folder = null, feedId = feedId) }
        preferShown()
    }

    /** What Today lists: one feed, one folder, or everything. A feed that has since been removed counts as no filter. */
    fun selection(ui: UiState, library: Library): Selection = when {
        library.feeds.any { it.id == ui.feedId } -> Selection.OneFeed(ui.feedId!!)
        ui.folder != null -> Selection.Folder(ui.folder)
        else -> Selection.All
    }

    /** The feeds behind what Today lists, which a refresh fetches first. Empty when that is all of them. */
    private fun shownFeeds(): Set<Long> = selection(state.value, library.value)
        .takeIf { it != Selection.All }?.let { shown -> library.value.feedsOf(shown).mapTo(HashSet()) { it.id } }.orEmpty()

    // A refresh already running turns to what is now on screen.
    private fun preferShown() {
        if (state.value.refreshing) repository.prefer(shownFeeds())
    }
    fun showAddFeed() = state.update { it.copy(overlay = Overlay.AddFeed) }
    /** Always starts a new, empty search. */
    fun showSearch() = state.update { it.copy(overlay = Overlay.Search, search = SearchState()) }

    fun openArticle(id: Long, queue: List<Long>, from: Selection? = null) {
        state.update { it.copy(overlay = Overlay.Reader(id), queue = queue, queueFrom = from) }
        setRead(listOf(id), true)
    }

    fun markUnreadAndClose(id: Long) {
        setRead(listOf(id), false)
        closeOverlay()
    }

    /** An article opened from search closes back to the search. Everything else closes to the tabs. */
    fun closeOverlay() = state.update {
        if (it.overlay is Overlay.Reader && it.search != null) it.copy(overlay = Overlay.Search)
        else it.copy(overlay = null, search = null)
    }

    /** Returns false when there is nothing left to go back to, so the system can close the app. */
    fun canGoBack(ui: UiState) = ui.overlay != null || ui.tab != Tab.Today || ui.folder != null || ui.feedId != null

    fun back() {
        if (state.value.overlay != null) return closeOverlay()
        if (state.value.tab != Tab.Today) state.update { it.copy(tab = Tab.Today) } else showFolder(null)
    }

    /**
     * Failures are always reported. [done] is shown when every feed was reached, for callers with no other sign of it.
     * Asking again while a refresh runs brings in feeds added since and moves the ones on screen to the front.
     */
    fun refresh(done: String? = null) {
        if (library.value.feeds.isEmpty()) return
        state.update { it.copy(refreshing = true, refreshingShown = true) }
        viewModelScope.launch {
            val failed = repository.refresh(shownFeeds()) { state.update { it.copy(refreshingShown = false) } }
            if (failed == null) {
                // The refresh already running took this over, and reports its own failures.
                repository.refreshing.first { it == null }
                state.update { if (repository.refreshing.value == null) it.copy(refreshing = false, refreshingShown = false) else it }
                return@launch
            }
            val message = refreshMessage(failed, library.value.feeds.size, done)
            state.update { it.copy(refreshing = false, refreshingShown = false, message = message ?: it.message) }
        }
    }

    fun setRead(ids: List<Long>, read: Boolean) = launch { repository.setRead(ids, read) }
    /** Saving also copies the article and its pictures onto the device, and publishes it when that is switched on. */
    fun setSaved(article: Article, saved: Boolean) = launch {
        repository.setSaved(article.id, saved)
        if (!saved) return@launch
        val keys = preferences.archive.value.keys
        if (keys != null) showMessage("Publishing to archive.org…")
        savedMessage(repository.snapshot(article.id, keys))?.let(::showMessage)
    }

    fun moveFeed(id: Long, folder: String) = launch { repository.moveFeed(id, folder) }

    /** Today keeps showing the folder under its new name, now and the next time the app opens. */
    fun renameFolder(from: String, to: String) = launch {
        if (!repository.renameFolder(from, to) || state.value.folder != from) return@launch
        preferences.todayFolder = to
        state.update { if (it.folder == from) it.copy(folder = to) else it }
    }

    /** Call only once the person has agreed to an unencrypted connection for this feed. */
    fun connectInsecurely(feed: Feed) = launch {
        showMessage(
            when (repository.connectInsecurely(feed.id)) {
                Connection.Insecure -> "Connected to ${feed.title}"
                Connection.Secure -> "${feed.title} connected securely after all"
                Connection.Failed -> "Couldn't reach ${feed.title}. Try again later."
            },
        )
    }

    fun unsubscribe(feed: Feed) = launch {
        repository.removeFeed(feed.id)
        state.update { it.copy(feedId = it.feedId.takeIf { id -> id != feed.id }, message = "Unsubscribed from ${feed.title}") }
    }

    /** Where both file pickers end. Reads at most [MAX_OPML] bytes, off the main thread. */
    fun importOpml(uri: Uri) = launch {
        importOpml(withContext(Dispatchers.IO) {
            runCatching {
                resolver.openInputStream(uri)!!.use { input ->
                    val bytes = ByteArrayOutputStream()
                    val buffer = ByteArray(16 * 1024)
                    while (bytes.size() <= MAX_OPML) bytes.write(buffer, 0, input.read(buffer).takeIf { it >= 0 } ?: break)
                    bytes.toByteArray().takeIf { it.size <= MAX_OPML }
                }
            }.getOrNull()
        })
    }

    /** Null means the file could not be read, or is far too large to be a list of feeds. */
    suspend fun importOpml(bytes: ByteArray?) {
        var added = 0
        val message = if (bytes == null) "Couldn't read that file" else try {
            val listed = withContext(Dispatchers.Default) { Opml.parse(bytes).size }
            added = repository.importOpml(bytes)
            importMessage(listed, added)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Not only exceptions: a file nested deeply enough overflows the stack while it is read.
            "This isn't an OPML file"
        }
        // New feeds are worth looking at, so Add a feed steps aside for them.
        state.update { it.copy(message = message, overlay = it.overlay.takeIf { o -> added == 0 || o != Overlay.AddFeed }) }
        // Their articles arrive as each feed answers. Nothing waits for the last one.
        if (added > 0) refresh()
    }

    fun exportOpml(uri: Uri) = launch {
        val written = withContext(Dispatchers.IO) {
            runCatching { resolver.openOutputStream(uri, "wt")!!.use { it.write(repository.exportOpml().toByteArray()) } }
        }
        showMessage(if (written.isSuccess) "Feeds exported" else "Couldn't export your feeds")
    }

    private val resolver get() = getApplication<Application>().contentResolver

    fun showMessage(message: String) = state.update { it.copy(message = message) }
    fun messageShown() = state.update { it.copy(message = null) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private companion object {
        const val MAX_OPML = 5 * 1024 * 1024
    }
}

/** What to say once a saved article has been copied. Nothing when it went as anyone would expect. */
fun savedMessage(snapshot: Snapshot): String? = when (snapshot.archive) {
    Published.New -> "Published to archive.org"
    Published.Existing -> "Couldn't publish, so linked to an older archive.org copy"
    Published.Failed -> "Couldn't publish to archive.org"
    null -> null
}

/** What to say after a refresh. The connection is blamed only when no feed answered at all, not when sites answered badly. */
fun refreshMessage(refreshed: Refreshed, feeds: Int, done: String?): String? = when {
    refreshed.failed == 0 -> done
    refreshed.unreachable >= feeds -> "Couldn't refresh. Check your connection."
    refreshed.failed == 1 -> "1 feed couldn't be refreshed"
    else -> "${grouped(refreshed.failed)} feeds couldn't be refreshed"
}

/** What to say after an import, given how many feeds the file lists and how many were new. */
fun importMessage(listed: Int, added: Int) = when {
    listed == 0 -> "There are no feeds in this file"
    added == 0 -> if (listed == 1) "That feed is already in your sources" else "All $listed feeds are already in your sources"
    added == 1 -> "1 feed added"
    else -> "$added feeds added"
}
