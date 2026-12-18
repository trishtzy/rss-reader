package dev.trishtzy.rssreader.data

import dev.trishtzy.rssreader.Archiving
import dev.trishtzy.rssreader.savedMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class SnapshotPartsTest {
    private val prose = "The canal was dug by hand over eleven winters, and the ledgers that record it, kept in three languages, still survive in the town archive."

    private fun page(body: String) = """
        <html><head><title>Site</title><script>track()</script></head><body>
        <nav><p>$prose</p><a href="/">Home</a></nav>
        <div class="sidebar"><p>$prose Sidebar words that must not be kept, however long they run on.</p></div>
        $body
        <div id="comments"><p>$prose A reader's comment, which is not the article either.</p></div>
        <footer><p>$prose</p></footer>
        </body></html>"""

    @Test fun findsTheArticleAndLeavesTheRestOfThePageOut() {
        val html = page(
            """<main><article><h1>The canal</h1><p>First. $prose</p><p>Second. $prose</p>
               <img src="/images/lock.png" alt="A lock"><p>Third, with <a href="/ledgers">the ledgers</a>. $prose</p></article></main>""",
        )
        val found = Readable.extract(html, "https://a.example/posts/canal")!!
        assertTrue(listOf("First.", "Second.", "Third,", "The canal").all { it in found })
        assertFalse(listOf("Sidebar words", "reader's comment", "track()", "Home").any { it in found })
        // Addresses still work without the page.
        assertTrue("https://a.example/images/lock.png" in found)
        assertTrue("https://a.example/ledgers" in found)
    }

    @Test fun findsAnArticleThatIsOnlyARunOfParagraphs() {
        val html = page("<div class='post'><div><p>One. $prose</p><p>Two. $prose</p><p>Three. $prose</p></div></div>")
        val found = Readable.extract(html, "https://a.example/")!!
        assertTrue(listOf("One.", "Two.", "Three.").all { it in found })
        assertFalse("Sidebar words" in found)
    }

    @Test fun keepsAnArticleWhoseWrapperIsNamedLikeClutter() {
        // As on BBC News: the wrapper is called a sidebar container, and every paragraph has a wrapper of its own.
        val html = page(
            """<div class="ContainerWithSidebarWrapper"><main><article>
               <div class="RichText"><p>One. $prose</p></div><div class="RichText"><p>Two. $prose</p></div>
               <div class="RichText"><p>Three. $prose</p></div></article></main>
               <div class="RelatedTopics"><p>Related words that are not the article, however long they run on and on.</p></div></div>""",
        )
        val found = Readable.extract(html, "https://a.example/")!!
        assertTrue(listOf("One.", "Two.", "Three.").all { it in found })
        assertFalse("Related words" in found)
    }

    @Test fun aPageWithoutProseHasNoArticle() {
        assertNull(Readable.extract("<html><body><div><p>Sign in to continue.</p></div></body></html>", "https://a.example/"))
        assertNull(Readable.extract("", "https://a.example/"))
    }

    @Test fun readsAFinishedCapture() {
        val done = """{"status":"success","job_id":"spn2-abc","original_url":"https:\/\/a.example\/post","timestamp":"20261219010203","duration_sec":6.1}"""
        assertEquals(Capture.Done("https://web.archive.org/web/20261219010203/https://a.example/post"), captureStatus(done))
        assertEquals(Capture.Pending, captureStatus("""{"status":"pending","job_id":"spn2-abc","resources":[]}"""))
        assertEquals(
            Capture.Failed("The target server is blocking us."),
            captureStatus("""{"status":"error","status_ext":"error:blocked","message":"The target server is blocking us."}"""),
        )
        assertTrue(captureStatus("not json") is Capture.Failed)
    }

    @Test fun readsTheNewestExistingSnapshot() {
        // As archive.org answered on 18 December 2026.
        val found = """{"url": "http://www.aaronsw.com/weblog/tdk", "archived_snapshots": {"closest": {"status": "200", "available": true, "url": "http://web.archive.org/web/20261121200445/http://www.aaronsw.com/weblog/tdk", "timestamp": "20261121200445"}}}"""
        assertEquals("https://web.archive.org/web/20261121200445/http://www.aaronsw.com/weblog/tdk", closestSnapshot(found))
        assertNull(closestSnapshot("""{"url": "https://a.example/none", "archived_snapshots": {}}"""))
        assertNull(closestSnapshot(""))
    }

    @Test fun readsStringsOutOfJson() {
        assertEquals("You need to be logged in to use Save Page Now.", jsonString("""{"message":"You need to be logged in to use Save Page Now."}""", "message"))
        assertEquals("a \"quoted\" café", jsonString("""{"x": 1, "message" : "a \"quoted\" café"}""", "message"))
        assertNull(jsonString("""{"message": 5}""", "message"))
    }

    @Test fun keepsPicturesPerArticleUntilTheyAreDeleted() {
        val root = Files.createTempDirectory("saved-images").toFile()
        try {
            val images = SavedImages(root)
            assertNull(images.find(1, "https://a.example/a.png"))
            images.write(1, "https://a.example/a.png", byteArrayOf(1, 2, 3))
            images.write(2, "https://a.example/a.png", byteArrayOf(4))
            assertEquals(listOf<Byte>(1, 2, 3), images.find(1, "https://a.example/a.png")!!.readBytes().toList())
            assertNull(images.find(1, "https://a.example/b.png"))
            images.delete(1)
            assertNull(images.find(1, "https://a.example/a.png"))
            assertEquals(listOf<Byte>(4), images.find(2, "https://a.example/a.png")!!.readBytes().toList())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test fun publishesOnlyWhenSwitchedOnWithBothKeys() {
        assertNull(Archiving().keys)
        assertNull(Archiving(publish = false, access = "a", secret = "s").keys)
        assertNull(Archiving(publish = true, access = "a", secret = " ").keys)
        assertEquals(ArchiveKeys("a", "s"), Archiving(publish = true, access = " a ", secret = "s\n").keys)
    }

    @Test fun reportsPublishingAndStaysQuietOtherwise() {
        assertNull(savedMessage(Snapshot(fullCopy = true)))
        assertNull(savedMessage(Snapshot()))
        assertEquals("Published to archive.org", savedMessage(Snapshot(archive = Published.New)))
        assertEquals("Couldn't publish, so linked to an older archive.org copy", savedMessage(Snapshot(archive = Published.Existing)))
        assertEquals("Couldn't publish to archive.org", savedMessage(Snapshot(archive = Published.Failed)))
    }
}
