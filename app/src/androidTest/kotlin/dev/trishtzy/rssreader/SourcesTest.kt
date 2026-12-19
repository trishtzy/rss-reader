package dev.trishtzy.rssreader

import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.trishtzy.rssreader.data.Opml
import dev.trishtzy.rssreader.ui.Tab
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.URL
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class SourcesTest : ReaderTest() {
    private val library get() = repository.library.value
    private fun feed(title: String) = library.feeds.first { it.title == title }

    private fun vm(): AppViewModel {
        lateinit var vm: AppViewModel
        scenario!!.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        return vm
    }

    private fun openSources(feeds: Boolean = true) {
        if (feeds) importFixtures()
        launch()
        openTab("sources")
        waitForText(if (feeds) "7 feeds in 3 folders" else "No feeds yet")
    }

    private fun waitForDescription(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodes(hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun longPress(title: String) = compose.onNodeWithText(title).performTouchInput { longClick() }

    @Test fun emptyStateOffersAddAFeed() {
        openSources(feeds = false)
        compose.onNodeWithText("Follow your first site").assertIsDisplayed()
        compose.onNodeWithText("Add a feed").performClick()
        waitForText("Website or feed URL")
    }

    @Test fun withoutFeedsTheMenuOnlyImports() {
        openSources(feeds = false)
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Import from OPML").assertIsDisplayed()
        compose.onNodeWithText("Refresh all").assertDoesNotExist()
        compose.onNodeWithText("Export to OPML").assertDoesNotExist()
    }

    @Test fun listsFeedsByFolderWithUnreadCounts() {
        openSources()
        compose.onNodeWithText("All articles").assertIsDisplayed()
        compose.onNodeWithContentDescription("9 unread").assertIsDisplayed()
        listOf("TECH", "DESIGN", "CULTURE", "lowtechnotes.blog", "Signal Weekly").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        compose.onNodeWithText("Low Tech Notes").assert(hasContentDescription("3 unread"))
        compose.onNodeWithText("Query Plan").assert(hasContentDescription("0 unread"))

        runBlocking {
            repository.addFolder("Empty")
            repository.setRead(articles().filter { it.feedId == feed("Low Tech Notes").id }.take(1).map { it.id }, true)
        }
        waitForDescription("8 unread")
        compose.onNodeWithText("Low Tech Notes").assert(hasContentDescription("2 unread"))
        compose.onNodeWithText("EMPTY").assertDoesNotExist()
        compose.onNodeWithText("7 feeds in 3 folders").assertIsDisplayed()
    }

    @Test fun rowsNarrowToday() {
        openSources()
        compose.onNodeWithText("The Margin").performClick()
        compose.onNodeWithTag("tab_today").assertIsSelected()
        assertEquals(feed("The Margin").id, vm().ui.value.feedId)

        openTab("sources")
        compose.onNodeWithText("All articles").performClick()
        compose.onNodeWithTag("tab_today").assertIsSelected()
        assertNull(vm().ui.value.feedId)
        assertNull(vm().ui.value.folder)
    }

    @Test fun aFeedThatFailedToRefreshSaysSo() {
        fixture("broken")
        openSources()
        waitForText("Couldn't refresh")
        compose.onNodeWithText("kerneldiary.dev").assertDoesNotExist()
        compose.onNodeWithText("lowtechnotes.blog").assertIsDisplayed()
    }

    @Test fun longPressMovesAFeedToAnotherFolder() {
        openSources()
        compose.onNodeWithText("Kernel Diary").assert(
            SemanticsMatcher("long press is labelled") { it.config.getOrNull(SemanticsActions.OnLongClick)?.label == "Feed options" },
        )
        longPress("Kernel Diary")
        compose.onNodeWithText("Move to folder").performClick()
        compose.onNodeWithText("Tech").assertIsSelected()
        compose.onNodeWithText("Design").performClick()
        compose.waitUntil(10_000) { feed("Kernel Diary").folder == "Design" }
        compose.onNodeWithText("Move to folder").assertDoesNotExist()
    }

    @Test fun aFolderCanBeRenamed() {
        openSources()
        // Today is showing the folder, and should go on showing it under its new name.
        compose.runOnUiThread { vm().showFolder("Tech", tab = Tab.Sources) }
        compose.onNodeWithText("TECH").assert(
            SemanticsMatcher("long press is labelled") { it.config.getOrNull(SemanticsActions.OnLongClick)?.label == "Folder options" },
        )
        compose.onNodeWithText("TECH").performTouchInput { longClick() }
        compose.onNodeWithText("Rename folder").performClick()
        compose.onNodeWithContentDescription("Folder name").assertTextEquals("Tech")

        compose.onNodeWithText("Rename").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Folder name").performTextReplacement("design")
        compose.onNodeWithText("There's already a folder called Design.").assertIsDisplayed()
        compose.onNodeWithText("Rename").assertIsNotEnabled()

        compose.onNodeWithContentDescription("Folder name").performTextReplacement(" Reading ")
        compose.onNodeWithText("Rename").performClick()
        waitForText("READING")
        compose.onNodeWithText("TECH").assertDoesNotExist()
        compose.onNodeWithText("7 feeds in 3 folders").assertIsDisplayed()
        assertEquals(listOf("Reading", "Design", "Culture"), library.folders)
        assertEquals("Reading", feed("Kernel Diary").folder)
        compose.waitUntil(10_000) { vm().ui.value.folder == "Reading" }
        assertEquals("Reading", vm().preferences.todayFolder)

        openTab("today")
        compose.onNodeWithTag("chip_Reading").assertIsSelected()
    }

    @Test fun unsubscribingAsksFirstAndKeepsSavedArticles() {
        openSources()
        val id = feed("Field Guide").id
        val saved = articles().first { it.feedId == id }
        runBlocking { repository.setSaved(saved.id, true) }

        longPress("Field Guide")
        compose.onNodeWithText("Unsubscribe").performClick()
        compose.onNodeWithText("Unsubscribe from Field Guide?").assertIsDisplayed()
        compose.onNodeWithText("Articles you saved are kept", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Unsubscribe from Field Guide?").assertDoesNotExist()
        assertEquals(7, library.feeds.size)

        longPress("Field Guide")
        compose.onNodeWithText("Unsubscribe").performClick()
        compose.onNodeWithText("Unsubscribe").performClick()
        waitForText("6 feeds in 3 folders")
        waitForText("Unsubscribed from Field Guide")
        compose.onNodeWithText("Field Guide").assertDoesNotExist()
        assertFalse(articles().any { it.feedId == id })
        assertFalse(library.feeds.any { it.id == id })

        // The saved article is still there to read, and says where it came from.
        openTab("saved")
        waitForText(saved.title)
        compose.onNodeWithText("1 article").assertIsDisplayed()
        compose.onNodeWithText("Field Guide").assertIsDisplayed()
        compose.onNodeWithText(saved.title).performClick()
        waitForDescription("Remove from saved")
    }

    @Test fun refreshAllFetchesNewArticles() {
        openSources()
        // Opening the app refreshes too, and a second refresh is ignored while that one runs.
        compose.waitUntil(10_000) { !vm().ui.value.refreshing }
        fixture("updated")
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Refresh all").performClick()
        waitForDescription("10 unread")
        waitForText("All feeds refreshed")
        compose.onNodeWithText("Low Tech Notes").assert(hasContentDescription("4 unread"))
    }

    @Test fun aRefreshThatReachesNothingBlamesTheConnection() {
        openSources()
        compose.waitUntil(10_000) { !vm().ui.value.refreshing }
        fixture("offline")
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Refresh all").performClick()
        waitForText("Couldn't refresh. Check your connection.")
    }

    @Test fun aRefreshThatSitesAnswerBadlyDoesNotBlameTheConnection() {
        openSources()
        compose.waitUntil(10_000) { !vm().ui.value.refreshing }
        fixture("broken")
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Refresh all").performClick()
        waitForText("1 feed couldn't be refreshed")
    }

    @Test fun importReportsWhatHappened() {
        openSources(feeds = false)
        val vm = vm()
        fun import(bytes: ByteArray?): String? = runBlocking { vm.importOpml(bytes) }.let { vm.ui.value.message }
        val opml = URL("$BASE/feeds.opml").readBytes()

        assertEquals("7 feeds added", import(opml))
        waitForText("7 feeds added")
        waitForText("7 feeds in 3 folders")
        assertEquals("All 7 feeds are already in your sources", import(opml))
        assertEquals("There are no feeds in this file", import("<opml><body/></opml>".toByteArray()))
        assertEquals("This isn't an OPML file", import("Just some notes".toByteArray()))
        assertEquals("This isn't an OPML file", import(URL("$BASE/feeds/the-margin.xml").readBytes()))
        assertEquals("Couldn't read that file", import(null))
        // Whatever is in the file, the app answers with a message rather than crashing.
        val nested = "<opml><body>" + "<outline text='a'>".repeat(100_000)
        listOf(ByteArray(0), Random(1).nextBytes(64 * 1024), "<opml><body><outline".toByteArray(), nested.toByteArray())
            .forEach { assertNotNull(import(it)) }
        assertEquals(7, library.feeds.size)
    }

    @Test fun importReadsThePickedFile() {
        openSources(feeds = false)
        val file = File(app.cacheDir, "picked.opml").apply { writeBytes(URL("$BASE/feeds.opml").readBytes()) }
        vm().importOpml(Uri.fromFile(file))
        waitForText("7 feeds added")
        vm().importOpml(Uri.fromFile(File(app.cacheDir, "missing.opml")))
        waitForText("Couldn't read that file")
    }

    @Test fun exportWritesEveryFeed() {
        openSources()
        val file = File(app.cacheDir, "exported.opml").apply { delete() }
        vm().exportOpml(Uri.fromFile(file))
        waitForText("Feeds exported")
        val exported = Opml.parse(file.readBytes())
        assertEquals(library.feeds.map { it.url }, exported.map { it.url })
        assertTrue(exported.any { it.title == "The Margin" && it.folder == "Design" })
    }
}
