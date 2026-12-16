package dev.trishtzy.rssreader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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

    Scaffold(
        // Test tags double as resource ids, so journeys can find elements too.
        Modifier.semantics { testTagsAsResourceId = true },
        containerColor = Palette.White,
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
        bottomBar = { if (ui.overlay == null) BottomBar(ui.tab, vm::selectTab) },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            if (library.loaded) when (val overlay = ui.overlay) {
                is Overlay.Reader -> ArticleScreen(vm, overlay.articleId)
                Overlay.AddFeed -> AddFeedScreen(vm)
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
        }
    }
}
