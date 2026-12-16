package dev.trishtzy.rssreader

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest : ReaderTest() {
    @Test fun tabsSwitchAndBackReturnsToToday() {
        launch()
        for (tab in listOf("saved", "sources", "settings")) {
            openTab(tab)
            compose.onNodeWithTag("tab_$tab").assertIsSelected()
        }
        Espresso.pressBack()
        compose.onNodeWithTag("tab_today").assertIsSelected()
    }

    @Test fun fixtureImportReachesTheDatabase() {
        assertEquals(7, importFixtures())
        assertEquals(9, repository.library.value.articles.size)
        assertEquals("Why plain text keeps outliving every app", repository.library.value.articles.first().title)
    }
}
