package dev.trishtzy.rssreader.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.trishtzy.rssreader.data.Article

/**
 * What the search screen shows. It outlives the screen while an article opened from it is on top, so coming
 * back finds the same query, results and scroll position on the first frame.
 */
class SearchState {
    var query by mutableStateOf("")

    /** The results on screen and the query they answer, which trails [query] while a search runs. */
    var results by mutableStateOf(emptyList<Article>())
    /** Whether more articles matched than [results] lists. */
    var more by mutableStateOf(false)
    var answered by mutableStateOf("")
    val list = LazyListState()
}

@Composable
fun SearchScreen(vm: AppViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val state = ui.search ?: return
    val library by vm.library.collectAsStateWithLifecycle()
    val feeds = remember(library.feeds, library.keptFeeds) { library.everyFeed.associateBy { it.id } }
    val now = remember(state.results) { System.currentTimeMillis() }
    val query = state.query.trim()

    // Matching reads every stored article off the main thread. It runs again after each change to the library,
    // one run at a time, so a refresh that changes it often never starves the answer.
    LaunchedEffect(query) {
        vm.library.collect {
            if (!it.loaded) return@collect
            val found = vm.repository.search(query, MAX_RESULTS)
            // Scrolling lays the list out, which must happen on the main thread. Compose tests run effects on their own.
            withContext(Dispatchers.Main) {
                // A new query starts at the top. The same query after a change, such as an article being read, stays put.
                val fresh = state.answered != query
                state.results = found.articles
                state.more = found.more
                state.answered = query
                if (fresh) state.list.scrollToItem(0)
            }
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, top = 8.dp, end = 20.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.Back, "Back", onClick = vm::closeOverlay)
            SearchField(state.query, { state.query = it }, Modifier.weight(1f).testTag("search_field"))
        }
        Hairline()
        LazyColumn(Modifier.fillMaxSize().testTag("results"), state.list) {
            val results = state.results
            when {
                query.isEmpty() -> item {
                    Text(
                        "Find any article by its title, text, author or feed, read or not.",
                        Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 32.dp),
                        style = sans(14, color = Palette.Muted, line = 1.45).copy(textAlign = TextAlign.Center),
                    )
                }
                // Nothing is said about a query until its first answer arrives.
                state.answered.isEmpty() -> Unit
                results.isEmpty() -> item {
                    EmptyState("No articles match", "Nothing found for “${state.answered}”. Try fewer or different words.")
                }
                else -> {
                    item {
                        Text(
                            if (state.more) "The first ${results.size} articles" else countLabel(results.size, "", "article", "articles"),
                            Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = sans(14, 500, Palette.Strong, 1.3),
                        )
                        Hairline()
                    }
                    items(results) { article ->
                        ArticleRow(vm, article, feeds[article.feedId], now) { vm.openArticle(article.id, results.map { it.id }) }
                        Hairline()
                    }
                }
            }
        }
    }
}

private const val MAX_RESULTS = 300

/** The shared text field, focused for a new search, with a clear button once there is something to clear. */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // A new search opens ready to type. Coming back from an article leaves the keyboard down, so the results stay in view.
    LaunchedEffect(Unit) { if (value.isEmpty()) focus.requestFocus() }
    val clear: (@Composable () -> Unit)? = if (value.isEmpty()) null else {
        {
            IconAction(Icons.Close, "Clear search") {
                onChange("")
                focus.requestFocus()
                keyboard?.show()
            }
        }
    }
    Field(
        value, onChange, "Search articles", "Search articles", KeyboardOptions(imeAction = ImeAction.Search),
        modifier.focusRequester(focus), KeyboardActions(onSearch = { keyboard?.hide() }), clear,
    )
}
