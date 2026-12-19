package dev.trishtzy.rssreader.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.data.Selection
import kotlinx.coroutines.launch

@Composable
fun TodayScreen(vm: AppViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    // A feed that has since been removed counts as no filter.
    val feed = library.feeds.find { it.id == ui.feedId }
    val selection = vm.selection(ui, library)
    val listing = rememberListing(vm, selection)
    val unread = library.unread(selection)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // A new filter starts at the top. Coming back from an article is not a new filter.
    val list = rememberLazyListState()
    val filter = "${ui.folder}/${feed?.id}"
    var shown by rememberSaveable { mutableStateOf(filter) }
    LaunchedEffect(filter) {
        if (shown != filter) {
            shown = filter
            list.scrollToItem(0)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column {
            val bottom = if (library.feeds.isEmpty()) 16 else 4
            ScreenHeader(feed?.title ?: "Today", countLabel(unread, "No unread articles", "unread"), bottom) {
                IconAction(Icons.Search, "Search", enabled = library.hasArticles, onClick = vm::showSearch)
                IconAction(Icons.MarkAllRead, "Mark all as read", enabled = unread > 0) {
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val marked = vm.repository.markAllRead(selection)
                        val message = countLabel(marked.size, "", "article marked as read", "articles marked as read")
                        if (marked.isEmpty()) return@launch
                        val result = snackbar.showSnackbar(message, "Undo", duration = SnackbarDuration.Long)
                        if (result == SnackbarResult.ActionPerformed) vm.setRead(marked, false)
                    }
                }
            }
            if (library.feeds.isNotEmpty()) Row(
                // The padding is inside the scroller, so the 36dp chips can still be touched 6dp above and below.
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val all = library.unread(Selection.All)
                FolderChip("All", ui.folder == null && feed == null, Modifier.testTag("chip_All"), all) { vm.showFolder(null) }
                library.folderChips().forEach { (folder, count) ->
                    FolderChip(folder, folder == ui.folder, Modifier.testTag("chip_$folder"), count) { vm.showFolder(folder) }
                }
            }
            RefreshLine(vm)
            ArticleList(vm, listing, footer = "You're all caught up", state = list) {
                if (library.feeds.isEmpty()) EmptyState(
                    "No feeds yet", "Add a site or blog you like to read, and its articles will show up here.",
                ) { PillButton("Add a feed", onClick = vm::showAddFeed) }
                else EmptyState(
                    "Nothing here yet",
                    "New articles from ${feed?.title ?: ui.folder ?: "your feeds"} will show up here. Pull down to check for more.",
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter)) { ReaderSnackbar(it) }
    }
}
