package dev.trishtzy.rssreader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.trishtzy.rssreader.data.FeedCandidate
import dev.trishtzy.rssreader.data.insecure
import dev.trishtzy.rssreader.data.isInsecure
import dev.trishtzy.rssreader.data.normalizeInput
import dev.trishtzy.rssreader.data.refusesSecureConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

sealed interface Lookup {
    /** Nothing typed that could be an address yet. */
    data object Idle : Lookup
    data object Searching : Lookup
    /** An empty list means the address answered but has no feed. */
    data class Found(val feeds: List<FeedCandidate>) : Lookup
    /** [insecureUrl] is set when the site may answer without encryption. Using it needs the person's agreement. */
    data class Failed(val message: String, val insecureUrl: String? = null) : Lookup
}

data class AddFeedState(
    val text: String = "",
    val lookup: Lookup = Lookup.Idle,
    val selected: Int = 0,
    /** Null until a chip is tapped, which means the library's first folder. */
    val folder: String? = null,
    /** Folders named here. They reach the library when a feed is subscribed into them. */
    val newFolders: List<String> = emptyList(),
    val subscribing: Boolean = false,
    /** Why subscribing did not close the screen. */
    val notice: String? = null,
) {
    val candidate: FeedCandidate? get() = (lookup as? Lookup.Found)?.feeds?.getOrNull(selected)
}

/** State of the Add a feed screen. Takes functions rather than the repository so it runs in JVM tests. */
class AddFeedViewModel(
    private val discover: suspend (String) -> List<FeedCandidate>,
    private val subscribe: suspend (FeedCandidate, String) -> Boolean,
) : ViewModel() {
    // Compose state, because a text field needs its value back in the same frame.
    var state by mutableStateOf(AddFeedState())
        private set
    private var lookup: Job? = null

    fun setText(text: String) {
        if (text == state.text) return
        state = state.copy(text = text, lookup = Lookup.Idle, selected = 0, notice = null)
        find(DEBOUNCE)
    }

    fun retry() = find(0)

    /** Looks again without encryption. Call only once the person has agreed. */
    fun connectInsecurely() {
        val url = (state.lookup as? Lookup.Failed)?.insecureUrl ?: return
        find(0, url)
    }

    private fun find(wait: Long, address: String? = null) {
        lookup?.cancel()
        val url = address ?: normalizeInput(state.text) ?: return
        lookup = viewModelScope.launch {
            delay(wait)
            state = state.copy(lookup = Lookup.Searching)
            val result = try {
                Lookup.Found(discover(url))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Lookup.Failed(connectionError(e), insecure(url).takeIf { refusesSecureConnection(e) && !isInsecure(url) })
            }
            // The text may have changed while a lookup that can't be interrupted was finishing.
            ensureActive()
            state = state.copy(lookup = result)
        }
    }

    fun select(index: Int) {
        state = state.copy(selected = index, notice = null)
    }

    fun pickFolder(folder: String) {
        state = state.copy(folder = folder)
    }

    /** Selects the folder a typed name means. Returns false for a blank name. */
    fun addFolder(name: String, existing: List<String>): Boolean {
        val known = existing + state.newFolders
        val folder = folderNamed(name, known) ?: return false
        state = state.copy(folder = folder, newFolders = if (folder in known) state.newFolders else state.newFolders + folder)
        return true
    }

    fun subscribe(folder: String, onSubscribed: (title: String) -> Unit) {
        val candidate = state.candidate ?: return
        if (state.subscribing) return
        state = state.copy(subscribing = true, notice = null)
        viewModelScope.launch {
            val added = runCatching { subscribe(candidate, folder) }.getOrNull()
            val notice = when (added) {
                true -> null
                false -> "You're already subscribed to ${candidate.feed.title}"
                null -> "Couldn't subscribe. Try again."
            }
            state = state.copy(subscribing = false, notice = notice)
            if (added == true) onSubscribed(candidate.feed.title)
        }
    }

    fun reset() {
        lookup?.cancel()
        state = AddFeedState()
    }

    companion object {
        const val DEBOUNCE = 600L
    }
}

/** The folder a typed name means: trimmed, an existing folder when it matches ignoring case, null when blank. */
fun folderNamed(name: String, existing: List<String>): String? {
    val trimmed = name.trim()
    return existing.firstOrNull { it.equals(trimmed, ignoreCase = true) } ?: trimmed.ifEmpty { null }
}

fun foundHeading(count: Int) = when (count) {
    0 -> "No feed found at this address"
    1 -> "Found 1 feed"
    else -> "Found $count feeds"
}

/** Says why a lookup failed without showing the system's own wording. */
fun connectionError(e: Exception): String = when (e) {
    is UnknownHostException -> "Couldn't find that site. Check the address and your connection."
    is SocketTimeoutException -> "The site took too long to answer."
    is SSLException -> "Couldn't connect securely to that site."
    // Discovery's own message for an error status is already written for people.
    is IOException -> e.message?.takeIf { it.startsWith("The site answered") } ?: UNREACHABLE
    else -> UNREACHABLE
}

private const val UNREACHABLE = "Couldn't reach that site. Check your connection."
