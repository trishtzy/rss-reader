package dev.trishtzy.rssreader.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel

@Composable
fun SavedScreen(vm: AppViewModel) {
    val library by vm.library.collectAsStateWithLifecycle()
    val saved = remember(library.articles, library.keptArticles) { library.everyArticle.filter { it.saved } }
    ScreenHeader("Saved", countLabel(saved.size, "No saved articles", "article", "articles"), bottom = 16)
    Hairline()
    ArticleList(vm, saved) {
        EmptyState("Nothing saved yet", "Open an article and tap Save for later to keep it here.")
    }
}
