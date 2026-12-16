package dev.trishtzy.rssreader

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.trishtzy.rssreader.data.Opml
import dev.trishtzy.rssreader.ui.licences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.URL

@RunWith(AndroidJUnit4::class)
class SettingsTest : ReaderTest() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private var monitor: Instrumentation.ActivityMonitor? = null
    private val pickers = mutableListOf<Intent>()

    @After fun removeMonitor() {
        monitor?.let(instrumentation::removeMonitor)
    }

    private fun openSettings(feeds: Boolean = true) {
        if (feeds) importFixtures()
        launch()
        openTab("settings")
        waitForText("Text size")
    }

    /** Answers the system file picker opened with [action] as if [file] had been chosen there. */
    private fun pick(action: String, file: File) {
        monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action != action) return null
                pickers += intent
                return Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
            }
        }.also(instrumentation::addMonitor)
    }

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(10_000, condition)
    private fun gone(text: String) = compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isEmpty()

    private fun fontSize(text: String): TextUnit = mutableListOf<TextLayoutResult>().also { results ->
        compose.onNodeWithText(text, substring = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!(results)
    }.first().layoutInput.style.fontSize

    private fun state(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

    @Test fun textSizeIsOneChoiceAndTheSampleFollowsAtOnce() {
        openSettings()
        compose.onNodeWithText("Default").assertIsSelected()
        assertEquals(19.sp, fontSize(SAMPLE))
        for ((label, size) in listOf("Small" to 17.sp, "Large" to 22.sp, "Default" to 19.sp)) {
            compose.onNodeWithText(label).performClick()
            waitUntil { fontSize(SAMPLE) == size }
            listOf("Small", "Default", "Large").forEach {
                if (it == label) compose.onNodeWithText(it).assertIsSelected() else compose.onNodeWithText(it).assertIsNotSelected()
            }
        }
    }

    @Test fun theSizeIsTheReadersOwnAndSurvivesARestart() {
        openSettings()
        compose.onNodeWithText("Large").performClick()
        openTab("today")
        compose.onNodeWithText(ARTICLE).performClick()
        waitForText("Every few years")
        assertEquals(22.sp, fontSize("Every few years"))
        compose.onNodeWithContentDescription("Text size").performClick()
        compose.onNodeWithText("Large").assertIsSelected()
        // Changing it in the reader changes it in Settings too.
        compose.onNodeWithText("Small").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        openTab("settings")
        compose.onNodeWithText("Small").assertIsSelected()
        compose.onNodeWithText("Large").performClick()

        scenario!!.close()
        launch()
        openTab("settings")
        compose.onNodeWithText("Large").assertIsSelected()
        assertEquals(22.sp, fontSize(SAMPLE))
        openTab("today")
        compose.onNodeWithText(ARTICLE).performClick()
        waitForText("Every few years")
        assertEquals(22.sp, fontSize("Every few years"))
    }

    @Test fun importReadsThePickedFileAndExportWaitsForAFeed() {
        openSettings(feeds = false)
        compose.onNodeWithText("Export to OPML").assertDoesNotExist()
        pick(Intent.ACTION_OPEN_DOCUMENT, File(app.cacheDir, "picked.opml").apply { writeBytes(URL("$BASE/feeds.opml").readBytes()) })
        compose.onNodeWithText("Import from OPML").performClick()
        waitForText("7 feeds added")
        assertEquals("*/*", pickers.single().type)
        assertEquals(7, repository.library.value.feeds.size)
        compose.onNodeWithText("Export to OPML").assertIsDisplayed()
    }

    @Test fun exportWritesEveryFeedToThePickedFile() {
        openSettings()
        val file = File(app.cacheDir, "settings-export.opml").apply { delete() }
        pick(Intent.ACTION_CREATE_DOCUMENT, file)
        compose.onNodeWithText("Export to OPML").performClick()
        waitForText("Feeds exported")
        assertEquals("feeds.opml", pickers.single().getStringExtra(Intent.EXTRA_TITLE))
        assertEquals("application/octet-stream", pickers.single().type)
        assertEquals(repository.library.value.feeds.map { it.url }, Opml.parse(file.readBytes()).map { it.url })
    }

    @Test fun aboutShowsTheVersion() {
        openSettings()
        compose.onNodeWithText("Version").performScrollTo().assert(hasText(BuildConfig.VERSION_NAME))
    }

    @Test fun licencesListWhatShipsAndShowTheFullText() {
        openSettings()
        compose.onNodeWithText("Open source licences").performScrollTo().performClick()
        waitForText("SIL OPEN FONT LICENSE 1.1")
        licences.forEach {
            compose.onNodeWithTag("licences").performScrollToNode(hasText(it.name))
            compose.onNodeWithText(it.name).assertHasClickAction().assert(state("Collapsed"))
        }

        compose.onNodeWithTag("licences").performScrollToNode(hasText("Inter"))
        compose.onNodeWithText("Inter").performClick().assert(state("Expanded"))
        waitForText("The Inter Project Authors")
        compose.onNodeWithTag("licences").performScrollToNode(hasText("PERMISSION & CONDITIONS", substring = true))
        // Opening another closes the first.
        compose.onNodeWithTag("licences").performScrollToNode(hasText("jsoup"))
        compose.onNodeWithText("jsoup").performClick()
        waitForText("Jonathan Hedley")
        assertTrue(gone("The Inter Project Authors"))
        compose.onNodeWithTag("licences").performScrollToNode(hasText("OkHttp"))
        compose.onNodeWithText("OkHttp").performClick()
        compose.onNodeWithTag("licences").performScrollToNode(hasText("TERMS AND CONDITIONS FOR USE", substring = true))
        compose.onNodeWithTag("licences").performScrollToNode(hasText("OkHttp"))
        compose.onNodeWithText("OkHttp").performClick().assert(state("Collapsed"))
        assertTrue(gone("TERMS AND CONDITIONS FOR USE"))
    }

    @Test fun backFromLicencesReturnsToSettings() {
        openSettings()
        compose.onNodeWithText("Open source licences").performScrollTo().performClick()
        waitForText("MIT LICENSE")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Text size")

        compose.onNodeWithText("Open source licences").performScrollTo().performClick()
        waitForText("MIT LICENSE")
        Espresso.pressBack()
        waitForText("Text size")
        compose.onNodeWithTag("tab_settings").assertIsSelected()
        // From Settings itself, back still leads to Today.
        Espresso.pressBack()
        compose.onNodeWithTag("tab_today").assertIsSelected()
    }

    private companion object {
        const val SAMPLE = "Articles are set in this size"
        const val ARTICLE = "Why plain text keeps outliving every app"
    }
}
