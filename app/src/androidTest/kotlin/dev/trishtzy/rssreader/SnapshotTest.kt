package dev.trishtzy.rssreader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.trishtzy.rssreader.data.Archive
import dev.trishtzy.rssreader.data.ArchiveKeys
import dev.trishtzy.rssreader.data.Capture
import dev.trishtzy.rssreader.data.FeedCandidate
import dev.trishtzy.rssreader.data.Http
import dev.trishtzy.rssreader.data.HttpResult
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.ParsedItem
import dev.trishtzy.rssreader.data.Published
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.SavedImages
import dev.trishtzy.rssreader.data.Selection
import dev.trishtzy.rssreader.data.Snapshot
import dev.trishtzy.rssreader.data.Store
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.util.Collections

/** Saving an article copies it onto the device, and publishes it only when asked. The web and archive.org are faked. */
@RunWith(AndroidJUnit4::class)
class SnapshotTest : ReaderTest() {
    private val prose = "The canal was dug by hand over eleven winters, and the ledgers that record it, kept in three languages, still survive in the town archive."
    private val link = "https://old.example/canal"
    private val picture = "https://old.example/lock.png"
    private var page: String? = "<html><body><nav>Menu</nav><article><p>Page one. $prose</p><p>Page two. $prose</p>" +
        "<img src='/lock.png' alt='A lock'><p>Page three. $prose</p></article></body></html>"
    private val asked: MutableList<String> = Collections.synchronizedList(mutableListOf())
    private val archived: MutableList<String> = Collections.synchronizedList(mutableListOf())
    private var capture: () -> Capture = { Capture.Done("https://web.archive.org/web/20261219010203/$link") }
    private var existing: String? = null
    private val folder = File(app.cacheDir, "snapshot-test")
    private val images = SavedImages(folder)
    private val keys = ArchiveKeys("access", "secret")
    private val library get() = repository.library.value
    private val article get() = articles(Selection.Everything).single()

    @Before fun fakes() {
        folder.deleteRecursively()
        val http = Http { url, _, _ ->
            asked += url
            when (url) {
                link -> page?.let { HttpResult(url, 200, it.toByteArray()) } ?: throw IOException("offline")
                picture -> HttpResult(url, 200, byteArrayOf(1, 2, 3))
                else -> HttpResult(url, 404, ByteArray(0))
            }
        }
        val archive = object : Archive {
            override fun start(url: String, keys: ArchiveKeys): String = "job".also { archived += "start $url ${keys.access}" }
            override fun status(job: String, keys: ArchiveKeys): Capture = capture()
            override fun closest(url: String): String? = existing.also { archived += "closest $url" }
        }
        repository = Repository(Store(app, null), http, images, archive, pollEvery = 10)
        app.repository = repository
    }

    @After fun tidy() {
        folder.deleteRecursively()
    }

    private fun subscribe(feedHtml: String = "<p>Only a summary.</p>") = runBlocking {
        val item = ParsedItem("canal", "The canal", link, "", feedHtml, "Only a summary.", null)
        repository.subscribe(FeedCandidate("https://old.example/feed", ParsedFeed("Old Blog", "https://old.example", listOf(item))), "Tech")
    }

    private fun save(publishWith: ArchiveKeys? = null): Snapshot = runBlocking {
        repository.setSaved(article.id, true)
        repository.snapshot(article.id, publishWith)
    }

    @Test fun savingCopiesTheFullArticleAndItsPictures() {
        subscribe()
        assertEquals(Snapshot(fullCopy = true), save())

        assertTrue(article.fullCopy)
        val html = runBlocking { repository.html(article.id) }
        assertTrue(listOf("Page one.", "Page two.", "Page three.").all { it in html })
        assertFalse("Menu" in html)
        assertEquals(listOf<Byte>(1, 2, 3), File(java.net.URI(repository.savedImage(article.id, picture)!!)).readBytes().toList())
        assertEquals("Nothing goes to archive.org unless asked", emptyList<String>(), archived.toList())

        // The copy no longer needs the site, the feed, or a subscription.
        page = null
        runBlocking { repository.refresh(); repository.removeFeed(library.feeds.single().id) }
        assertTrue("Page two." in runBlocking { repository.html(article.id) })
        assertTrue(article.fullCopy)
    }

    @Test fun theFeedsTextStaysWhenThePageHasNoMore() {
        subscribe("<p>Feed one. $prose</p><p>Feed two. $prose</p><p>Feed three. $prose</p><p>Feed four. $prose</p>")
        assertEquals(Snapshot(fullCopy = false), save())
        assertFalse(article.fullCopy)
        assertTrue("Feed four." in runBlocking { repository.html(article.id) })
    }

    @Test fun savingStillWorksWhenThePageCannotBeFetched() {
        subscribe()
        page = null
        assertEquals(Snapshot(fullCopy = false), save())
        assertTrue(article.saved)
        assertEquals("<p>Only a summary.</p>", runBlocking { repository.html(article.id) })
    }

    @Test fun unsavingDropsTheCopies() {
        subscribe()
        save(keys)
        assertTrue(article.fullCopy)
        runBlocking { repository.setSaved(article.id, false) }
        assertFalse(article.fullCopy)
        assertNull(article.archiveUrl)
        assertNull(repository.savedImage(article.id, picture))
        assertEquals("<p>Only a summary.</p>", runBlocking { repository.html(article.id) })
    }

    @Test fun publishesWhenAskedAndKeepsTheSnapshotAddress() {
        subscribe()
        var polls = 0
        capture = { if (++polls < 3) Capture.Pending else Capture.Done("https://web.archive.org/web/20261219010203/$link") }
        assertEquals(Snapshot(fullCopy = true, archive = Published.New), save(keys))
        assertEquals("https://web.archive.org/web/20261219010203/$link", article.archiveUrl)
        assertEquals(listOf("start $link access"), archived.toList())
        assertEquals(3, polls)
    }

    @Test fun fallsBackToAnExistingSnapshotThenToNone() {
        subscribe()
        capture = { Capture.Failed("The target server is blocking us.") }
        existing = "https://web.archive.org/web/2020/$link"
        assertEquals(Published.Existing, save(keys).archive)
        assertEquals(existing, article.archiveUrl)

        runBlocking { repository.setSaved(article.id, false) }
        existing = null
        assertEquals(Published.Failed, save(keys).archive)
        assertNull(article.archiveUrl)
        assertTrue(article.saved)
    }

    private fun vm(): AppViewModel {
        lateinit var vm: AppViewModel
        scenario!!.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        return vm
    }

    @Test fun aSavedLinkWithACopyOfItsPageOpensInTheReader() {
        runBlocking {
            val item = ParsedItem("canal", "The canal", link, "", "", "", null, linkOnly = true)
            repository.subscribe(FeedCandidate("https://old.example/feed", ParsedFeed("Old Blog", "https://old.example", listOf(item))), "Tech")
        }
        launch()
        waitForText("OLD.EXAMPLE")
        compose.onNodeWithContentDescription("Save for later").performClick()
        compose.waitUntil(10_000) { article.fullCopy }
        // Now there is something to read, so the title no longer leaves the app.
        compose.onNodeWithText("The canal").performClick()
        waitForText("Full article saved on this device")
        waitForText("Page one.")
    }

    @Test fun theReaderShowsTheCopyAndTheArchiveLink() {
        subscribe()
        launch()
        vm().preferences.setArchive(Archiving(publish = true, access = "access", secret = "secret"))
        scenario!!.onActivity { vm().openArticle(article.id, listOf(article.id)) }
        waitForText("Only a summary.")

        compose.onNodeWithContentDescription("Save for later").performClick()
        waitForText("Published to archive.org")
        waitForText("Full article saved on this device")
        waitForText("Page one.")
        compose.onNodeWithTag("article_scroll").performScrollToNode(hasText("View on archive.org"))
        compose.onNodeWithText("View on archive.org").assertIsDisplayed()
        assertEquals(listOf("start $link access"), archived.toList())

        compose.onNodeWithContentDescription("Remove from saved").performClick()
        waitForText("Only a summary.")
        compose.onNodeWithText("View on archive.org").assertDoesNotExist()
        compose.onNodeWithText("Full article saved on this device").assertDoesNotExist()
    }

    @Test fun publishingIsOffUntilSwitchedOnWithBothKeys() {
        subscribe()
        launch()
        openTab("settings")
        val settings = compose.onNode(hasScrollAction())
        settings.performScrollToNode(hasText("Publish to archive.org"))
        compose.onNodeWithText("Publish to archive.org").assertIsOff()
        compose.onNodeWithContentDescription("archive.org access key").assertDoesNotExist()
        assertNull(vm().preferences.archive.value.keys)

        compose.onNodeWithText("Publish to archive.org").performClick().assertIsOn()
        settings.performScrollToNode(hasText("Nothing is published until both keys are filled in."))
        settings.performScrollToNode(hasContentDescription("archive.org access key"))
        compose.onNodeWithContentDescription("archive.org access key").performTextInput("access")
        assertNull(vm().preferences.archive.value.keys)
        settings.performScrollToNode(hasContentDescription("archive.org secret key"))
        compose.onNodeWithContentDescription("archive.org secret key").performTextInput("secret")
        settings.performScrollToNode(hasText("Articles you save from now on are published."))
        assertEquals(ArchiveKeys("access", "secret"), vm().preferences.archive.value.keys)

        // The choice and the keys are still there the next time the app opens.
        scenario!!.close()
        launch()
        assertEquals(ArchiveKeys("access", "secret"), vm().preferences.archive.value.keys)
    }
}
