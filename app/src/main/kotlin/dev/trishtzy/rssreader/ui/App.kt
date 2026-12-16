package dev.trishtzy.rssreader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.Overlay

@Composable
fun App(vm: AppViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    // Keeps each tab's scroll position while an article or another tab is open.
    val tabs = rememberSaveableStateHolder()

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }
    BackHandler(vm.canGoBack(ui)) { vm.back() }

    // Not a Scaffold: its padding arrives a frame late, so a list returning from an overlay is first laid out
    // without the bottom bar and loses its place.
    Column(
        // Test tags double as resource ids, so journeys can find elements too.
        Modifier.fillMaxSize().background(Palette.White).windowInsetsPadding(WindowInsets.statusBars)
            .semantics { testTagsAsResourceId = true },
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (library.loaded) when (val overlay = ui.overlay) {
                is Overlay.Reader -> ArticleScreen(vm, overlay.articleId)
                Overlay.AddFeed -> AddFeedScreen(vm)
                Overlay.Search -> SearchScreen(vm)
                null -> tabs.SaveableStateProvider(ui.tab.name) {
                    Column(Modifier.fillMaxSize()) {
                        when (ui.tab) {
                            Tab.Today -> TodayScreen(vm)
                            Tab.Saved -> SavedScreen(vm)
                            Tab.Sources -> SourcesScreen(vm)
                            Tab.Settings -> SettingsScreen(vm)
                        }
                    }
                }
            }
            // Overlays have no bottom bar, so keep messages clear of the keyboard and system bar there.
            val clearance = if (ui.overlay == null) Modifier else Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).then(clearance)) { ReaderSnackbar(it) }
        }
        if (ui.overlay == null) BottomBar(ui.tab, vm::selectTab)
    }
}
