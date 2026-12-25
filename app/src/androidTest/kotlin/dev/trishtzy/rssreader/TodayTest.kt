package dev.trishtzy.rssreader

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.trishtzy.rssreader.data.FeedCandidate
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.ParsedItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodayTest : ReaderTest() {
    /** The view model the running activity uses. */
    private val vm: AppViewModel
        get() {
            lateinit var vm: AppViewModel
            scenario!!.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
            return vm
        }
        private val unread get() = articles().count { !it.read }

    private fun heading(text: String) = compose.onNode(hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    private fun scrollTo(text: String) = compose.onNodeWithTag("articles").performScrollToNode(hasText(text, substring = true))

    private fun launchWithFixtures() {
        importFixtures()
        launch()
        waitForText("9 unread")
    }

    @Test fun showsUnreadCountChipsRowsAndFooter() {
        launchWithFixtures()
        heading("Today").assertIsDisplayed()
        compose.onNodeWithTag("chip_All").assertTextEquals("All", "9").assertIsSelected()
        compose.onNodeWithTag("chip_Tech").assertTextEquals("Tech", "4").assertIsNotSelected()
        compose.onNodeWithTag("chip_Design").assertTextEquals("Design", "3")
        compose.onNodeWithTag("chip_Culture").assertTextEquals("Culture", "2")
        compose.onNodeWithText("Why plain text keeps outliving every app").assertIsDisplayed()
        // Signal Weekly sends only a link, so its row names the site the link leads to.
        scrollTo("Slow software, fast trains")
        compose.onNodeWithText("Slow software, fast trains")
            .assertTextEquals("SIGNALWEEKLY.EXAMPLE", "Slow software, fast trains", "Signal Weekly · 5h")
        scrollTo("You're all caught up")
        compose.onNodeWithText("You're all caught up").assertIsDisplayed()
    }

    private fun linkOnly() = articles().first { it.title == LINK_ONLY }

    @Test fun aLinkOnlyRowOpensItsLinkAndItsDiscussionInTheBrowser() {
        launchWithFixtures()
        scrollTo("Comments")
        interceptActivities()
        compose.onNodeWithText(LINK_ONLY).performClick()
        compose.waitUntil(5000) { started.isNotEmpty() }
        assertEquals(Intent.ACTION_VIEW, started.single().action)
        assertEquals("https://signalweekly.example/slow-software", started.single().dataString)
        // It counts as read, and the reader, which would have nothing to show, stays closed.
        compose.waitUntil(5000) { linkOnly().read }
        assertEquals(null, vm.ui.value.overlay)
        waitForText("8 unread")

        val comments = compose.onNodeWithText("Comments").assertIsDisplayed().fetchSemanticsNode()
        with(compose.density) { assertTrue(comments.touchBoundsInRoot.height >= 44.dp.toPx()) }
        compose.onNodeWithText("Comments").performClick()
        compose.waitUntil(5000) { started.size == 2 }
        assertEquals("https://signalweekly.example/item?id=4242", started.last().dataString)
        // Only link-only rows have these.
        assertEquals(1, compose.onAllNodes(hasContentDescription("More options")).fetchSemanticsNodes().size)
    }

    @Test fun aLinkOnlyRowSavesMarksUnreadAndShares() {
        launchWithFixtures()
        // The row's actions sit under its title, so bring those into view.
        scrollTo("Comments")
        compose.onNodeWithContentDescription("Save for later").performClick()
        compose.waitUntil(5000) { linkOnly().saved }
        compose.onNodeWithContentDescription("Remove from saved").assertIsDisplayed().performClick()
        compose.waitUntil(5000) { !linkOnly().saved }

        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Mark as read").performClick()
        compose.waitUntil(5000) { linkOnly().read }
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Mark as unread").performClick()
        compose.waitUntil(5000) { !linkOnly().read }

        interceptActivities()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Share").performClick()
        compose.waitUntil(5000) { started.isNotEmpty() }
        assertEquals(Intent.ACTION_CHOOSER, started.single().action)
    }

    @Test fun chipsFilterTheListAndOnlyListFoldersWithFeeds() {
        runBlocking { repository.addFolder("Empty") }
        launchWithFixtures()
        compose.onNodeWithTag("chip_Empty").assertDoesNotExist()
        compose.onNodeWithTag("chip_Design").performClick()
        waitForText("3 unread")
        compose.onNodeWithTag("chip_Design").assertIsSelected()
        compose.onNodeWithTag("chip_All").assertIsNotSelected()
        compose.onNodeWithText("Designing for the second read").assertIsDisplayed()
        compose.onNodeWithText("Why plain text keeps outliving every app").assertDoesNotExist()
        compose.onNodeWithTag("chip_All").performClick()
        waitForText("9 unread")
        compose.onNodeWithText("Why plain text keeps outliving every app").assertIsDisplayed()
    }

    @Test fun theChosenFolderIsStillChosenTheNextTimeTheAppOpens() {
        launchWithFixtures()
        compose.onNodeWithTag("chip_Design").performClick()
        waitForText("3 unread")

        scenario!!.close()
        launch()
        waitForText("3 unread")
        compose.onNodeWithTag("chip_Design").assertIsSelected()
        compose.onNodeWithText("Why plain text keeps outliving every app").assertDoesNotExist()

        // Choosing All is remembered too.
        compose.onNodeWithTag("chip_All").performClick()
        waitForText("9 unread")
        scenario!!.close()
        launch()
        waitForText("9 unread")
        compose.onNodeWithTag("chip_All").assertIsSelected()
    }

    @Test fun aRememberedFolderThatLostItsFeedsGivesWayToAll() {
        launchWithFixtures()
        compose.onNodeWithTag("chip_Design").performClick()
        waitForText("3 unread")
        scenario!!.close()
        runBlocking { repository.library.value.feeds.filter { it.folder == "Design" }.forEach { repository.removeFeed(it.id) } }

        launch()
        waitForText("6 unread")
        compose.onNodeWithTag("chip_All").assertIsSelected()
        compose.onNodeWithTag("chip_Design").assertDoesNotExist()
    }

    @Test fun markAllAsReadCoversOnlyTheFilterAndCanBeUndone() {
        launchWithFixtures()
        compose.onNodeWithTag("chip_Tech").performClick()
        waitForText("4 unread")
        compose.onNodeWithContentDescription("Mark all as read").performClick()
        waitForText("No unread articles")
        compose.onNodeWithText("4 articles marked as read").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark all as read").assertIsNotEnabled()
        compose.onNodeWithTag("chip_All").assertTextEquals("All", "5")
        assertEquals(5, unread)

        compose.onNodeWithText("Undo").performClick()
        waitForText("4 unread")
        assertEquals(9, unread)
    }

    @Test fun tappingARowOpensItWithTheListedArticlesAsTheQueue() {
        launchWithFixtures()
        compose.onNodeWithTag("chip_Design").performClick()
        waitForText("3 unread")
        compose.onNodeWithText("Grids are a promise, not a cage").performClick()
        compose.waitUntil(5000) { vm.ui.value.overlay != null }

        val design = listOf("Designing for the second read", "Grids are a promise, not a cage", "When italics whisper")
            .map { title -> articles().first { it.title == title }.id }
        assertEquals(Overlay.Reader(design[1]), vm.ui.value.overlay)
        assertEquals(design, vm.ui.value.queue)
        compose.waitUntil(5000) { articles().first { it.id == design[1] }.read }
    }

    @Test fun scrollPositionSurvivesOpeningAnArticle() {
        launchWithFixtures()
        // The very end is where a list laid out at the wrong height, even for one frame, visibly loses its place.
        scrollTo("You're all caught up")
        compose.onNodeWithText("You're all caught up").assertIsDisplayed()
        compose.onNodeWithText("When italics whisper").performClick()
        compose.waitUntil(5000) { vm.ui.value.overlay != null }
        Espresso.pressBack()
        waitForText("8 unread")
        compose.onNodeWithText("You're all caught up").assertIsDisplayed()
        compose.onNodeWithText("When italics whisper").assertIsDisplayed()
        compose.onNodeWithText("Why plain text keeps outliving every app").assertDoesNotExist()
    }

    @Test fun narrowedToOneFeedShowsItsNameUntilAllOrBack() {
        launchWithFixtures()
        val margin = repository.library.value.feeds.first { it.title == "The Margin" }
        vm.showFeed(margin.id)
        waitForText("2 unread")
        heading("The Margin").assertIsDisplayed()
        for (chip in listOf("All", "Tech", "Design", "Culture")) compose.onNodeWithTag("chip_$chip").assertIsNotSelected()
        compose.onNodeWithText("Why plain text keeps outliving every app").assertDoesNotExist()

        Espresso.pressBack()
        waitForText("9 unread")
        heading("Today").assertIsDisplayed()
        compose.onNodeWithTag("chip_All").assertIsSelected()

        vm.showFeed(margin.id)
        waitForText("2 unread")
        compose.onNodeWithTag("chip_All").performClick()
        waitForText("9 unread")
        heading("Today").assertIsDisplayed()
    }

    @Test fun pullToRefreshFetchesNewArticles() {
        launchWithFixtures()
        compose.waitForIdle()
        compose.waitUntil(10_000) { !vm.ui.value.refreshing }
        fixture("updated")
        compose.onNodeWithTag("articles").performTouchInput { swipeDown() }
        waitForText("A new post just arrived")
        waitForText("10 unread")
        // At the very top, the list follows what a refresh brings in.
        compose.onNodeWithText("A new post just arrived").assertIsDisplayed()
    }

    @Test fun aListScrolledDownHoldsItsPlaceWhenARefreshBringsArticlesInAbove() {
        launchWithFixtures()
        compose.waitUntil(10_000) { !vm.ui.value.refreshing }
        scrollTo("When italics whisper")
        compose.waitForIdle()
        fun top() = compose.onNodeWithText("When italics whisper").getUnclippedBoundsInRoot().top
        val before = top()

        fixture("updated")
        vm.refresh()
        compose.waitUntil(10_000) { articles().size == 10 && !vm.ui.value.refreshing }
        waitForText("10 unread")
        compose.waitForIdle()

        // Unkeyed rows would have moved down by one, under a finger about to tap.
        assertEquals(before, top())
        compose.onNodeWithText("A new post just arrived").assertDoesNotExist()
    }

    @Test fun withoutFeedsOffersToAddOne() {
        launch()
        waitForText("No feeds yet")
        compose.onNodeWithText("No unread articles").assertIsDisplayed()
        compose.onNodeWithTag("chip_All").assertDoesNotExist()
        compose.onNodeWithContentDescription("Mark all as read").assertIsNotEnabled()
        compose.onNodeWithText("Add a feed").performClick()
        compose.waitUntil(5000) { vm.ui.value.overlay == Overlay.AddFeed }
    }

    @Test fun aFilterWithNoArticlesSaysSo() {
        launchWithFixtures()
        vm.showFeed(repository.library.value.feeds.first { it.title == "Query Plan" }.id)
        waitForText("Nothing here yet")
        heading("Query Plan").assertIsDisplayed()
        compose.onNodeWithText("No unread articles").assertIsDisplayed()
        compose.onNodeWithText("You're all caught up").assertDoesNotExist()
    }

    @Test fun aLongSourceNameLeavesRoomForTheTimeAndUnreadDot() {
        val name = "The Extraordinarily Long-Winded Quarterly Review of Small and Quiet Software"
        val item = ParsedItem("one", "A short title", "https://example.com/one", "", "", "", System.currentTimeMillis() - 125 * 60_000)
        runBlocking { repository.subscribe(FeedCandidate("$BASE/feeds/query-plan.xml", ParsedFeed(name, "", listOf(item))), "Tech") }
        launch()
        waitForText("1 unread")

        val source = compose.onNode(hasText(name), useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val time = compose.onNode(hasText("2h"), useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val dot = compose.onNode(hasContentDescription("Unread"), useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val row = compose.onNodeWithText("A short title").getUnclippedBoundsInRoot()
        assertTrue(source.right < time.left)
        assertTrue(time.right < dot.left)
        assertTrue(dot.right <= row.right)
    }

    @Test fun aLongListReachesFurtherBackAsItIsScrolled() {
        // Three feeds with 170 articles each once refreshed, which is more than the list reads at first.
        runBlocking {
            for (number in 1..3) {
                val old = List(150) { ParsedItem("seed-$it", "Seeded $number-$it", "", "", "", "", System.currentTimeMillis() - (40L * 86_400_000) - it * 60_000L - number) }
                repository.subscribe(FeedCandidate("$BASE/bulk/$number.xml", ParsedFeed("Bulk $number", "", old)), "Tech")
            }
        }
        launch()
        waitForText("510 unread")
        compose.onNodeWithText("You're all caught up").assertDoesNotExist()

        // Each stretch of scrolling ends where the list did when it began, so it takes a few to reach the true end.
        compose.waitUntil(30_000) {
            runCatching { compose.onNodeWithTag("articles").performScrollToNode(hasText("You're all caught up")) }.isSuccess
        }
        compose.onNodeWithText("Seeded 1-149").assertIsDisplayed()
    }

    private companion object {
        const val LINK_ONLY = "Slow software, fast trains"
    }
}
