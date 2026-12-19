package dev.trishtzy.rssreader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.net.URL

@RunWith(AndroidJUnit4::class)
class AddFeedTest : ReaderTest() {
    private val library get() = repository.library.value

    private fun openAddFeed() {
        launch()
        openTab("sources")
        compose.onNodeWithContentDescription("Add a feed").performClick()
        waitForText("Website or feed URL")
    }

    private fun type(text: String) = compose.onNodeWithContentDescription("Website or feed URL").performTextInput(text)

    @Test fun findsEveryFeedAndSubscribesToTheChosenOne() {
        openAddFeed()
        compose.onNodeWithText("Subscribe to Tech").assertIsNotEnabled()
        type("$BASE/lowtechnotes")
        waitForText("Found 2 feeds")
        compose.onNodeWithText("Low Tech Notes").assertIsSelected()
        compose.onNodeWithText("About 3 posts a week").assertIsDisplayed()
        compose.onNodeWithText("Low Tech Notes — Links").assertIsNotSelected().performClick().assertIsSelected()
        compose.onNodeWithText("Tech").assertIsSelected()
        compose.onNodeWithText("Design").performClick().assertIsSelected()
        compose.onNodeWithText("Subscribe to Design").assertIsEnabled().performClick()

        waitForText("Subscribed to Low Tech Notes — Links")
        waitForText("1 feed in 1 folder")
        compose.onNodeWithText("DESIGN").assertIsDisplayed()
        assertEquals("$BASE/feeds/low-tech-links.xml" to "Design", library.feeds.single().let { it.url to it.folder })
        assertEquals(2, articles().size)
    }

    @Test fun saysWhenAnAddressHasNoFeed() {
        openAddFeed()
        type("$BASE/nofeed")
        waitForText("No feed found at this address")
        compose.onNodeWithText("Subscribe to Tech").assertIsNotEnabled()
    }

    @Test fun explainsAConnectionErrorAndTriesAgain() {
        openAddFeed()
        fixture("offline")
        type("$BASE/lowtechnotes")
        waitForText("Couldn't reach that site. Check your connection.")
        compose.onNodeWithText("Subscribe to Tech").assertIsNotEnabled()
        fixture("normal")
        compose.onNodeWithText("Try again").performClick()
        waitForText("Found 2 feeds")
        compose.onNodeWithText("Try again").assertDoesNotExist()
    }

    @Test fun onlyShowsResultsForTheCurrentText() {
        openAddFeed()
        type("$BASE/lowtechnotes")
        waitForText("Found 2 feeds")
        compose.onNodeWithContentDescription("Website or feed URL").performTextReplacement("$BASE/feeds/the-margin.xml")
        compose.onNodeWithText("Found 2 feeds").assertDoesNotExist()
        waitForText("Found 1 feed")
        compose.onNodeWithText("The Margin").assertIsSelected()
        compose.onNodeWithText("Low Tech Notes").assertDoesNotExist()
    }

    @Test fun staysOpenWhenAlreadySubscribed() {
        importFixtures()
        openAddFeed()
        type("$BASE/feeds/the-margin.xml")
        waitForText("Found 1 feed")
        compose.onNodeWithText("Subscribe to Tech").performClick()
        waitForText("You're already subscribed to The Margin")
        compose.onNodeWithText("Add a feed").assertIsDisplayed()
        assertEquals(7, library.feeds.size)
    }

    @Test fun newFolderTrimsRefusesBlanksAndReusesExistingNames() {
        openAddFeed()
        compose.onNodeWithText("New folder").performClick()
        compose.onNodeWithText("Add").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Folder name").performTextInput("   ")
        compose.onNodeWithText("Add").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Folder name").performTextReplacement(" design ")
        compose.onNodeWithText("Add").performClick()
        compose.onNodeWithText("Design").assertIsSelected()
        compose.onNodeWithText("Subscribe to Design").assertIsDisplayed()

        compose.onNodeWithText("New folder").performClick()
        compose.onNodeWithContentDescription("Folder name").performTextInput("  Science ")
        compose.onNodeWithText("Add").performClick()
        compose.onNodeWithText("Science").assertIsSelected()
        assertFalse("A folder is only kept once a feed goes into it", "Science" in library.folders)

        type("$BASE/feeds/query-plan.xml")
        waitForText("Found 1 feed")
        compose.onNodeWithText("No posts yet").assertIsDisplayed()
        compose.onNodeWithText("Subscribe to Science").performClick()
        waitForText("SCIENCE")
        assertEquals("Science", library.feeds.single().folder)
    }

    @Test fun typedTextSurvivesRotation() {
        openAddFeed()
        type("$BASE/lowtechnotes")
        waitForText("Found 2 feeds")
        compose.onNodeWithText("Low Tech Notes — Links").performClick()
        scenario!!.recreate()
        waitForText("$BASE/lowtechnotes")
        compose.onNodeWithText("Low Tech Notes — Links").assertIsSelected()
    }

    @Test fun reopeningStartsClean() {
        openAddFeed()
        type("$BASE/lowtechnotes")
        waitForText("Found 2 feeds")
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithContentDescription("Add a feed").performClick()
        waitForText("example.com")
        compose.onNodeWithText("Found 2 feeds").assertDoesNotExist()
    }

    @Test fun importingFeedsReturnsToSources() {
        openAddFeed()
        compose.onNodeWithText("Import from an OPML file").assertIsDisplayed()
        lateinit var vm: AppViewModel
        scenario!!.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        runBlocking { vm.importOpml("Just some notes".toByteArray()) }
        waitForText("This isn't an OPML file")
        compose.onNodeWithText("Website or feed URL").assertIsDisplayed()

        runBlocking { vm.importOpml(URL("$BASE/feeds.opml").readBytes()) }
        waitForText("7 feeds in 3 folders")
        waitForText("7 feeds added")
    }
}
