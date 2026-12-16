package dev.trishtzy.rssreader

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.ParsedItem
import dev.trishtzy.rssreader.data.Store
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoreTest : ReaderTest() {
    private val store = Store(app, null)
    private val now = 1_800_000_000_000

    private fun item(guid: String, at: Long? = null, title: String = guid) =
        ParsedItem(guid, title, "https://example.com/$guid", "", "<p>$guid</p>", "About $guid", at)

    private fun feed(items: List<ParsedItem>) = ParsedFeed("Example", "https://example.com", items)
    private fun subscribe() = store.addFeed("https://example.com/feed.xml", "https://example.com", "Example", "Tech")!!

    @After fun close() {
        store.close()
        app.deleteDatabase(NAMED)
    }

    @Test fun refreshingKeepsReadAndSavedState() {
        val id = subscribe()
        store.saveArticles(id, feed(listOf(item("a", now - 2000), item("b", now - 1000))), null, null, now)
        val a = store.articles().first { it.title == "a" }
        store.setRead(listOf(a.id), true)
        store.setSaved(a.id, true)

        store.saveArticles(id, feed(listOf(item("a", now - 2000, "a, corrected"), item("b", now - 1000), item("c", now))), null, null, now)

        val after = store.articles()
        assertEquals(listOf("c", "b", "a, corrected"), after.map { it.title })
        assertEquals(a.copy(title = "a, corrected", read = true, saved = true), after.last())
        assertTrue(after.dropLast(1).none { it.read || it.saved })
    }

    @Test fun unsubscribingRemovesArticles() {
        val id = subscribe()
        val other = store.addFeed("https://example.com/other.xml", "", "Other", "Design")!!
        store.saveArticles(id, feed(listOf(item("a", now), item("b", now))), null, null, now)
        store.saveArticles(other, feed(listOf(item("kept", now))), null, null, now)
        store.setSaved(store.articles().first { it.title == "a" }.id, true)

        store.removeFeed(id)

        assertEquals(listOf("kept"), store.articles().map { it.title })
        assertEquals(listOf("Other"), store.feeds().map { it.title })
    }

    @Test fun pruningNeverDropsSavedArticles() {
        val id = subscribe()
        store.saveArticles(id, feed(List(150) { item("old$it", now - 100_000 + it) }), null, null, now)
        store.setSaved(store.articles().first { it.title == "old0" }.id, true)
        store.saveArticles(id, feed(List(150) { item("mid$it", now - 50_000 + it) }), null, null, now)
        assertEquals(300, store.articles().size)

        // A short feed keeps only the newest 200, so the oldest 110 are due to go.
        store.saveArticles(id, feed(List(10) { item("new$it", now - 1000 + it) }), null, null, now)

        val titles = store.articles().map { it.title }
        assertEquals(201, titles.size)
        assertEquals("old0", titles.last())
        assertFalse("old1" in titles)
        assertTrue(titles.containsAll(listOf("new9", "mid0", "old149", "old110")))
        assertFalse("old109" in titles)
    }

    @Test fun futureDatesAreClamped() {
        val id = subscribe()
        store.saveArticles(id, feed(listOf(item("future", now + 86_400_000), item("past", now - 5000))), null, null, now)
        assertEquals(listOf("future" to now, "past" to now - 5000), store.articles().map { it.title to it.publishedAt })
    }

    @Test fun dataSurvivesClosingAndReopeningANamedDatabase() {
        app.deleteDatabase(NAMED)
        val first = Store(app, NAMED)
        val id = first.addFeed("https://example.com/feed.xml", "https://example.com", "Example", "Reading")!!
        first.saveArticles(id, feed(listOf(item("a", now - 1000), item("b", now))), "etag-1", "yesterday", now)
        val a = first.articles().first { it.title == "a" }
        first.setRead(listOf(a.id), true)
        first.setSaved(a.id, true)
        val before = Triple(first.folders(), first.feeds(), first.articles())
        first.close()

        val second = Store(app, NAMED)
        try {
            assertEquals(before, Triple(second.folders(), second.feeds(), second.articles()))
            assertEquals(listOf("Tech", "Design", "Culture", "Reading"), second.folders())
            assertTrue(second.articles().first { it.title == "a" }.run { read && saved })
            assertEquals("<p>a</p>", second.html(a.id))
            assertEquals("etag-1", second.feedStates().single().etag)
        } finally {
            second.close()
        }
    }

    private companion object {
        const val NAMED = "store-test.db"
    }
}
