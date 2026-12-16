package dev.trishtzy.rssreader

import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchTest : ReaderTest() {
    /** The view model the running activity uses. */
    private val vm: AppViewModel
        get() {
            lateinit var vm: AppViewModel
            scenario!!.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
            return vm
        }
    private val field get() = compose.onNodeWithTag("search_field")

    private fun id(title: String) = repository.library.value.articles.first { it.title == title }.id

    private fun openSearch() {
        importFixtures()
        launch()
        waitForText("9 unread")
        compose.onNodeWithContentDescription("Search").performClick()
        waitForTag("search_field")
    }

    private fun search(query: String, expect: String) {
        field.performTextReplacement(query)
        // The count may still be the last query's, so wait for this one's answer first.
        compose.waitUntil(5000) { vm.ui.value.search?.answered == query }
        waitForText(expect)
    }

    @Test fun opensFocusedWithAHintAndNoClearButton() {
        openSearch()
        field.assertIsFocused().assertTextContains("Search articles")
        compose.onNodeWithText("Find any article by its title, text, author or feed, read or not.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Clear search").assertDoesNotExist()
        compose.onNodeWithTag("tab_today").assertDoesNotExist()
    }

    @Test fun findsByTitleExcerptAuthorAndFeedIgnoringCaseAndAccents() {
        openSearch()
        search("PLÁIN téxt", "1 article")
        compose.onNodeWithText("Why plain text keeps outliving every app").assertIsDisplayed()
        // An excerpt, an author and a feed name. Words may come in any order and from different fields.
        search("advisory lock", "1 article")
        compose.onNodeWithText("A small job queue that never drops a message").assertIsDisplayed()
        search("noor", "2 articles")
        compose.onNodeWithText("Designing for the second read").assertIsDisplayed()
        compose.onNodeWithText("Grids are a promise, not a cage").assertIsDisplayed()
        search("whisper notes park", "1 article")
        compose.onNodeWithText("When italics whisper").assertIsDisplayed()
    }

    @Test fun findsReadArticlesAndShowsThemAsRead() {
        importFixtures()
        runBlocking { repository.setRead(listOf(id("RSS never left")), true) }
        launch()
        waitForText("8 unread")
        compose.onNodeWithContentDescription("Search").performClick()
        search("never left", "1 article")
        compose.onNodeWithText("RSS never left").assertIsDisplayed()
        compose.onNodeWithContentDescription("Unread", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun titleMatchesComeBeforeNewerMatchesElsewhere() {
        openSearch()
        // "Slow software, fast trains" is newer, but only its feed, Signal Weekly, has the word.
        search("week", "2 articles")
        val title = compose.onNodeWithText("A week with a paper calendar").getUnclippedBoundsInRoot()
        val feed = compose.onNodeWithText("Slow software, fast trains").getUnclippedBoundsInRoot()
        assertTrue(title.bottom <= feed.top)

        // Next article follows the results, not the order on Today.
        compose.onNodeWithText("A week with a paper calendar").performClick()
        compose.waitUntil(5000) { vm.ui.value.overlay is Overlay.Reader }
        assertEquals(Overlay.Reader(id("A week with a paper calendar")), vm.ui.value.overlay)
        assertEquals(listOf(id("A week with a paper calendar"), id("Slow software, fast trains")), vm.ui.value.queue)
    }

    @Test fun sayingWhatDidNotMatchAndClearingGoesBackToTheHint() {
        openSearch()
        search("plain zebra", "No articles match")
        compose.onNodeWithText("Nothing found for “plain zebra”. Try fewer or different words.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Clear search").performClick()
        waitForText("Find any article")
        field.assertIsFocused().assertTextContains("Search articles")
        compose.onNodeWithContentDescription("Clear search").assertDoesNotExist()
    }

    @Test fun backFromAResultReturnsToTheSameQueryResultsAndScrollPosition() {
        openSearch()
        search("e", "9 articles")
        compose.onNodeWithTag("results").performScrollToNode(hasText("When italics whisper", substring = true))
        compose.onNodeWithText("When italics whisper").performClick()
        compose.waitUntil(5000) { vm.ui.value.overlay is Overlay.Reader }
        assertEquals(Overlay.Reader(id("When italics whisper")), vm.ui.value.overlay)

        Espresso.pressBack()
        waitForTag("search_field")
        // The keyboard stays down on the way back, so the results keep the whole screen.
        field.assertTextContains("e").assertIsNotFocused()
        compose.onNodeWithText("When italics whisper").assertIsDisplayed()
        compose.onNodeWithText("Why plain text keeps outliving every app").assertDoesNotExist()
        // The opened article is now read, and the list did not move when that arrived.
        compose.waitUntil(5000) { repository.library.value.articles.first { it.title == "When italics whisper" }.read }
        compose.waitForIdle()
        compose.onNodeWithText("When italics whisper").assertIsDisplayed()

        // The reader's own Back button does the same.
        compose.onNodeWithText("When italics whisper").performClick()
        waitForText("Mark unread")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForTag("search_field")
        field.assertTextContains("e")
        compose.onNodeWithText("When italics whisper").assertIsDisplayed()
        compose.onNodeWithText("Why plain text keeps outliving every app").assertDoesNotExist()
    }

    @Test fun markUnreadReturnsToTheSearchWithTheArticleUnreadAgain() {
        openSearch()
        search("never left", "1 article")
        compose.onNodeWithText("RSS never left").performClick()
        waitForText("Mark unread")
        compose.waitUntil(5000) { repository.library.value.articles.first { it.title == "RSS never left" }.read }
        compose.onNodeWithText("Mark unread").performClick()
        waitForTag("search_field")
        field.assertTextContains("never left")
        compose.onNodeWithText("1 article").assertIsDisplayed()
        compose.waitUntil(5000) { !repository.library.value.articles.first { it.title == "RSS never left" }.read }
        compose.waitUntil(5000) {
            compose.onAllNodes(hasContentDescription("Unread"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun nextArticleFollowsTheResultOrderAndBackStillReturnsToSearch() {
        openSearch()
        // The results are in the reverse of Today's order: the title match first, then the newer feed-name match.
        search("week", "2 articles")
        compose.onNodeWithText("A week with a paper calendar").performClick()
        waitForText("Next article")
        compose.onNodeWithText("Next article").performClick()
        waitForText("This feed only includes a link to the article.")
        compose.onNodeWithText("Slow software, fast trains").assertIsDisplayed()
        // The last result has nowhere to go.
        compose.onNodeWithText("Next article").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        waitForTag("search_field")
        field.assertTextContains("week")
        compose.onNodeWithText("2 articles").assertIsDisplayed()
        compose.waitUntil(5000) { repository.library.value.articles.none { !it.read && it.title in setOf("A week with a paper calendar", "Slow software, fast trains") } }
    }

    @Test fun closingSearchAndOpeningItAgainStartsEmpty() {
        openSearch()
        search("plain", "1 article")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithContentDescription("Back").performClick()
        waitForTag("tab_today")
        assertNull(vm.ui.value.overlay)
        compose.onNodeWithContentDescription("Search").performClick()
        waitForText("Find any article")
        field.assertTextContains("Search articles")

        search("plain", "1 article")
        Espresso.closeSoftKeyboard()
        Espresso.pressBack()
        waitForTag("tab_today")
        assertNull(vm.ui.value.search)
    }

    @Test fun anArticleOpenedFromTodayStillClosesToToday() {
        openSearch()
        vm.closeOverlay()
        waitForTag("tab_today")
        compose.onNodeWithText("Why plain text keeps outliving every app").performClick()
        compose.waitUntil(5000) { vm.ui.value.overlay is Overlay.Reader }
        Espresso.pressBack()
        waitForTag("tab_today")
        assertNull(vm.ui.value.overlay)
    }

    @Test fun theListEndsWhereTheKeyboardBegins() {
        openSearch()
        search("e", "9 articles")
        lateinit var decor: View
        scenario!!.onActivity { decor = it.window.decorView }
        fun keyboard() = ViewCompat.getRootWindowInsets(decor)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        compose.waitUntil(5000) { keyboard() > 0 }
        compose.waitForIdle()
        // The app draws edge to edge, so Compose's root is the whole window.
        val bottom = compose.onNodeWithTag("results").getUnclippedBoundsInRoot().bottom.value * decor.resources.displayMetrics.density
        assertTrue("List ends at $bottom, keyboard starts at ${decor.height - keyboard()}", bottom <= decor.height - keyboard() + 1)
        assertTrue(bottom > decor.height / 4)
    }

    @Test fun withoutArticlesThereIsNothingToSearch() {
        launch()
        waitForText("No feeds yet")
        compose.onNodeWithContentDescription("Search").assertIsNotEnabled()
    }
}
