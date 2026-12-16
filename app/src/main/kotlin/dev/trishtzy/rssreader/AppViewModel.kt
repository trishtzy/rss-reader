package dev.trishtzy.rssreader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.trishtzy.rssreader.data.Article
import dev.trishtzy.rssreader.data.Library
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.ui.Tab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A screen that covers the tabs. */
sealed interface Overlay {
    data class Reader(val articleId: Long) : Overlay
    data object AddFeed : Overlay
}

data class UiState(
    val tab: Tab = Tab.Today,
    val overlay: Overlay? = null,
    /** What Today is narrowed to. At most one of these is set. */
    val folder: String? = null,
    val feedId: Long? = null,
    /** The list the open article came from, so Next article follows the order on screen. */
    val queue: List<Long> = emptyList(),
    val refreshing: Boolean = false,
    /** Shown once in a snackbar. */
    val message: String? = null,
)

/** Navigation and actions shared between screens. State used by one screen stays with that screen. */
class AppViewModel(application: Application) : AndroidViewModel(application) {
    val repository: Repository = (application as ReaderApp).repository!!
    val library: StateFlow<Library> = repository.library
    private val state = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = state
    val preferences = ReaderPreferences(application)

    init {
        viewModelScope.launch {
            repository.load()
            refresh()
        }
    }

    fun selectTab(tab: Tab) = state.update {
        // Tapping Today again clears the filter.
        if (tab == it.tab && tab == Tab.Today) it.copy(folder = null, feedId = null) else it.copy(tab = tab)
    }

    /** Null shows every folder. */
    fun showFolder(folder: String?) = state.update { it.copy(tab = Tab.Today, folder = folder, feedId = null) }
    fun showFeed(feedId: Long) = state.update { it.copy(tab = Tab.Today, folder = null, feedId = feedId) }
    fun showAddFeed() = state.update { it.copy(overlay = Overlay.AddFeed) }

    fun openArticle(id: Long, queue: List<Long>) {
        state.update { it.copy(overlay = Overlay.Reader(id), queue = queue) }
        setRead(listOf(id), true)
    }

    /** Where Next article leads from the open one, or null on the last article. */
    fun nextArticle(ui: UiState, library: Library): Long? {
        val reader = ui.overlay as? Overlay.Reader ?: return null
        return nextInQueue(ui.queue, reader.articleId, library.articles.mapTo(HashSet()) { it.id })
    }

    fun openNextArticle() {
        nextArticle(state.value, library.value)?.let { openArticle(it, state.value.queue) }
    }

    fun markUnreadAndClose(id: Long) {
        setRead(listOf(id), false)
        closeOverlay()
    }

    fun closeOverlay() = state.update { it.copy(overlay = null) }

    /** Returns false when there is nothing left to go back to, so the system can close the app. */
    fun canGoBack(ui: UiState) = ui.overlay != null || ui.tab != Tab.Today || ui.folder != null || ui.feedId != null

    fun back() = state.update {
        when {
            it.overlay != null -> it.copy(overlay = null)
            it.tab != Tab.Today -> it.copy(tab = Tab.Today)
            else -> it.copy(folder = null, feedId = null)
        }
    }

    fun refresh() {
        if (state.value.refreshing || library.value.feeds.isEmpty()) return
        state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val failed = repository.refresh()
            val message = when (failed) {
                0 -> null
                library.value.feeds.size -> "Couldn't refresh. Check your connection."
                1 -> "1 feed couldn't be refreshed"
                else -> "$failed feeds couldn't be refreshed"
            }
            state.update { it.copy(refreshing = false, message = message ?: it.message) }
        }
    }

    fun setRead(ids: List<Long>, read: Boolean) = launch { repository.setRead(ids, read) }
    fun setSaved(article: Article, saved: Boolean) = launch { repository.setSaved(article.id, saved) }

    fun showMessage(message: String) = state.update { it.copy(message = message) }
    fun messageShown() = state.update { it.copy(message = null) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}

/** The id after [current] in the queue, skipping articles that no longer exist. */
fun nextInQueue(queue: List<Long>, current: Long, existing: Set<Long>): Long? {
    val at = queue.indexOf(current)
    return if (at < 0) null else queue.drop(at + 1).firstOrNull { it in existing }
}
