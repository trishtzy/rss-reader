package dev.trishtzy.rssreader.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.data.Selection

@Composable
fun SavedScreen(vm: AppViewModel) {
    val library by vm.library.collectAsStateWithLifecycle()
    ScreenHeader("Saved", countLabel(library.saved, "No saved articles", "article", "articles"), bottom = 16)
    Hairline()
    ArticleList(vm, rememberListing(vm, Selection.Saved)) {
        EmptyState("Nothing saved yet", "Open an article and tap Save for later to keep it here.")
    }
}
