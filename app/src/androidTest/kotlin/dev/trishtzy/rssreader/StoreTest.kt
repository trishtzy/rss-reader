package dev.trishtzy.rssreader

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.ParsedItem
import dev.trishtzy.rssreader.data.Selection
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

    /** The saved articles kept from feeds since unsubscribed. */
    private fun Store.kept() = feeds(removed = true).map { it.id }.let { removed -> articles(Selection.Saved).filter { it.feedId in removed } }

    @After fun close() {
        store.close()
        app.deleteDatabase(NAMED)
    }

    @Test fun keepsWhetherAnArticleIsOnlyALinkAndWhereItIsDiscussed() {
        val id = subscribe()
        val link = item("link", now).copy(linkOnly = true, commentsUrl = "https://example.com/discuss/link")
        store.saveArticles(id, feed(listOf(link, item("words", now - 1))), null, null, now)
        assertEquals(listOf(true to "https://example.com/discuss/link", false to null), store.articles().map { it.linkOnly to it.commentsUrl })
        // The feed may later send words for it.
        store.saveArticles(id, feed(listOf(item("link", now))), null, null, now)
        assertEquals(false to null, store.articles().first().let { it.linkOnly to it.commentsUrl })
    }

    @Test fun renamingAFolderKeepsItsPlaceAndItsFeeds() {
        val id = subscribe()
        store.addFeed("https://example.com/other.xml", "https://example.com", "Other", "Design")
        store.saveArticles(id, feed(listOf(item("a", now))), null, null, now)
        store.setSaved(store.articles().single().id, true)

        assertTrue(store.renameFolder("Tech", "Reading"))

        assertEquals(listOf("Reading", "Design", "Culture"), store.folders())
        assertEquals(listOf("Reading", "Design"), store.feeds().map { it.folder })
        assertEquals(listOf("a"), store.articles(Selection.Folder("Reading")).map { it.title })

        // A name that is taken, or a folder that isn't there, changes nothing.
        assertFalse(store.renameFolder("Reading", "Design"))
        assertFalse(store.renameFolder("Tech", "Anything"))
        assertEquals(listOf("Reading", "Design", "Culture"), store.folders())
        assertTrue(store.renameFolder("Reading", "reading"))

        // A feed since unsubscribed, kept for its saved article, moves with its folder.
        store.removeFeed(id)
        assertTrue(store.renameFolder("reading", "Later"))
        assertEquals("Later", store.feeds(removed = true).single().folder)
    }

    @Test fun refreshingKeepsReadAndSavedState() {
        val id = subscribe()
        store.saveArticles(id, feed(listOf(item("a", now - 2000), item("b", now - 1000))), null, null, now)
        val a = store.articles().first { it.title == "a" }
        store.setRead(listOf(a.id), true)
        store.setSaved(a.id, true)

        store.setSaved(a.id, false)

        store.saveArticles(id, feed(listOf(item("a", now - 2000, "a, corrected"), item("b", now - 1000), item("c", now))), null, null, now)

        val after = store.articles()
        assertEquals(listOf("c", "b", "a, corrected"), after.map { it.title })
        assertEquals(a.copy(title = "a, corrected", read = true), after.last())
        assertTrue(after.dropLast(1).none { it.read || it.saved })
    }

    @Test fun aSavedArticleKeepsTheTextItHadWhenSaved() {
        val id = subscribe()
        store.saveArticles(id, feed(listOf(item("a", now - 2000), item("b", now - 1000))), null, null, now)
        val a = store.articles().first { it.title == "a" }
        store.setSaved(a.id, true)

        val rewritten = item("a", now - 2000, "a, rewritten").copy(html = "<p>Retracted</p>")
        store.saveArticles(id, feed(listOf(rewritten, item("b", now - 1000, "b, corrected"))), null, null, now)

        assertEquals(listOf("b, corrected", "a"), store.articles().map { it.title })
        assertEquals(a.copy(saved = true), store.articles().last())
        assertEquals("<p>a</p>", store.html(a.id))
    }

    @Test fun unsubscribingRemovesArticlesExceptSavedOnes() {
        val id = subscribe()
        val other = store.addFeed("https://example.com/other.xml", "", "Other", "Design")!!
        store.saveArticles(id, feed(listOf(item("a", now), item("b", now))), null, null, now)
        store.saveArticles(other, feed(listOf(item("kept", now))), null, null, now)
        store.setSaved(store.articles().first { it.title == "a" }.id, true)

        store.removeFeed(id)
        store.removeFeed(other)

        // Only the saved article is left, with the feed it came from, and neither counts as subscribed.
        assertEquals(emptyList<String>(), store.articles().map { it.title })
        assertEquals(emptyList<String>(), store.feeds().map { it.title })
        assertEquals(emptyList<Long>(), store.feedStates().map { it.id })
        assertEquals(listOf("a"), store.kept().map { it.title })
        assertEquals(listOf("Example"), store.feeds(removed = true).map { it.title })
        assertEquals("<p>a</p>", store.html(store.kept().single().id))
    }

    @Test fun unsavingAnArticleFromAnUnsubscribedFeedDeletesIt() {
        val id = subscribe()
        store.saveArticles(id, feed(listOf(item("a", now), item("b", now - 1))), null, null, now)
        val (a, b) = store.articles()
        store.setSaved(a.id, true)
        store.setSaved(b.id, true)
        store.removeFeed(id)

        store.setSaved(a.id, false)
        assertEquals(listOf("b"), store.kept().map { it.title })
        assertEquals(1, store.feeds(removed = true).size)
        store.setSaved(b.id, false)
        assertEquals(0, store.kept().size)
        assertEquals(0, store.feeds(removed = true).size)
    }

    @Test fun subscribingAgainBringsTheFeedBackWithItsSavedArticles() {
        val id = subscribe()
        store.saveArticles(id, feed(listOf(item("a", now), item("b", now - 1))), null, null, now)
        val a = store.articles().first()
        store.setSaved(a.id, true)
        store.removeFeed(id)

        assertEquals(id, store.addFeed("https://example.com/feed.xml", "https://example.com", "Example", "Design"))
        store.saveArticles(id, feed(listOf(item("a", now, "a, rewritten"), item("b", now - 1))), null, null, now)

        assertEquals("Design", store.feeds().single().folder)
        assertEquals(listOf("a", "b"), store.articles().map { it.title })
        assertTrue(store.articles().first().saved)
        assertEquals(0, store.feeds(removed = true).size)
    }

    @Test fun aDatabaseFromTheFirstReleaseIsUpgraded() {
        app.deleteDatabase(NAMED)
        // The tables as version 0.1 created them.
        app.openOrCreateDatabase(NAMED, 0, null).use { db ->
            db.execSQL("CREATE TABLE folders (name TEXT PRIMARY KEY, position INTEGER NOT NULL)")
            db.execSQL(
                """CREATE TABLE feeds (
                    id INTEGER PRIMARY KEY, url TEXT NOT NULL UNIQUE, site_url TEXT NOT NULL, title TEXT NOT NULL,
                    folder TEXT NOT NULL REFERENCES folders(name), tint INTEGER NOT NULL,
                    etag TEXT, last_modified TEXT, failed INTEGER NOT NULL DEFAULT 0)""",
            )
            db.execSQL(
                """CREATE TABLE articles (
                    id INTEGER PRIMARY KEY, feed_id INTEGER NOT NULL REFERENCES feeds(id) ON DELETE CASCADE,
                    guid TEXT NOT NULL, title TEXT NOT NULL, link TEXT NOT NULL, author TEXT NOT NULL,
                    excerpt TEXT NOT NULL, html TEXT NOT NULL, published_at INTEGER NOT NULL,
                    read INTEGER NOT NULL DEFAULT 0, saved INTEGER NOT NULL DEFAULT 0,
                    UNIQUE (feed_id, guid))""",
            )
            db.execSQL("INSERT INTO folders VALUES ('Tech', 1)")
            db.execSQL("INSERT INTO feeds (id, url, site_url, title, folder, tint) VALUES (1, 'https://example.com/feed.xml', '', 'Example', 'Tech', 0)")
            db.execSQL("UPDATE feeds SET etag = 'tag', last_modified = 'Wed, 16 Dec 2026 08:30:00 GMT'")
            db.execSQL("INSERT INTO articles (feed_id, guid, title, link, author, excerpt, html, published_at) VALUES (1, 'b', 'b', 'https://example.com/b', '', '', '', 4)")
            db.execSQL("INSERT INTO articles (feed_id, guid, title, link, author, excerpt, html, published_at, saved) VALUES (1, 'a', 'a', '', '', '', '<p>a</p>', 5, 1)")
            db.version = 1
        }
        val upgraded = Store(app, NAMED)
        try {
            assertEquals(listOf("Example"), upgraded.feeds().map { it.title })
            assertEquals(listOf("a", "b"), upgraded.articles().map { it.title })
            // Nothing is known yet about which articles are only links, so the feed is asked for everything again.
            assertEquals(listOf(false to null, false to null), upgraded.articles().map { it.linkOnly to it.commentsUrl })
            assertEquals(listOf(null to null), upgraded.feedStates().map { it.etag to it.lastModified })
            val link = ParsedItem("b", "b", "https://example.com/b", "", "", "", 4, linkOnly = true, commentsUrl = "https://example.com/discuss/b")
            assertTrue(upgraded.saveArticles(1, feed(listOf(link)), null, null, now))
            assertEquals(true to "https://example.com/discuss/b", upgraded.articles().last().let { it.linkOnly to it.commentsUrl })
            upgraded.setRead(listOf(upgraded.articles().last().id), true)
            val indexes = upgraded.readableDatabase.rawQuery("SELECT name FROM sqlite_master WHERE type = 'index'", null)
                .use { found -> buildList { while (found.moveToNext()) add(found.getString(0)) } }
            assertTrue(indexes.containsAll(listOf("articles_by_feed", "articles_unread", "articles_saved")))
            assertEquals(mapOf(1L to 1), upgraded.unread())
            upgraded.setFullCopy(upgraded.articles().first().id, "<p>The whole page</p>")
            upgraded.setArchiveUrl(upgraded.articles().first().id, "https://web.archive.org/web/2026/a")
            upgraded.removeFeed(1)
            val kept = upgraded.kept().single()
            assertEquals(listOf("a", "https://web.archive.org/web/2026/a"), listOf(kept.title, kept.archiveUrl))
            assertTrue(kept.fullCopy)
            assertEquals("<p>The whole page</p>", upgraded.html(kept.id))
        } finally {
            upgraded.close()
        }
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

    @Test fun listsAreReadByFolderFeedAndSavedAPageAtATime() {
        val tech = subscribe()
        val design = store.addFeed("https://example.com/design.xml", "", "Design notes", "Design")!!
        store.saveArticles(tech, feed(List(5) { item("t$it", now - it * 10) }), null, null, now)
        store.saveArticles(design, feed(List(3) { item("d$it", now - it * 10 - 5) }), null, null, now)
        store.setSaved(store.articles().first { it.title == "d2" }.id, true)
        store.setRead(store.articles(Selection.OneFeed(tech)).map { it.id }, true)

        assertEquals(listOf("t0", "d0", "t1"), store.articles(Selection.All, 3).map { it.title })
        assertEquals(listOf("d0", "d1", "d2"), store.articles(Selection.Folder("Design")).map { it.title })
        assertEquals(listOf("t0", "t1"), store.articles(Selection.OneFeed(tech), 2).map { it.title })
        assertEquals(listOf("d2"), store.articles(Selection.Saved).map { it.title })
        assertEquals(mapOf(design to 3), store.unread())
        assertEquals(3, store.unreadIds(Selection.All).size)
        assertEquals(0, store.unreadIds(Selection.Folder("Tech")).size)
        assertEquals(1, store.savedCount())
        assertEquals("d1", store.article(store.articles().first { it.title == "d1" }.id)?.title)

        // Next article can carry on past the rows a list has read: t1 follows d0 in everything, d1 in its folder.
        fun id(title: String) = store.articles().first { it.title == title }.id
        assertEquals(id("t1"), store.after(Selection.All, id("d0")))
        assertEquals(id("d1"), store.after(Selection.Folder("Design"), id("d0")))
        assertEquals(null, store.after(Selection.Folder("Design"), id("d2")))
        assertEquals(null, store.after(Selection.Saved, id("d2")))

        // Unsubscribed, the saved article is still listed as saved, and counted as stored, but nowhere else.
        store.removeFeed(design)
        assertEquals(listOf("d2"), store.articles(Selection.Saved).map { it.title })
        assertEquals(5, store.articles(Selection.All).size)
        assertEquals(6, store.articles(Selection.Everything).size)
        assertEquals(emptyMap<Long, Int>(), store.unread())
    }

    @Test fun scanningHandsOverEveryArticleNewestFirstUntilStopped() {
        val id = subscribe()
        // More than one page, with many sharing a date, which is where reading in pages could skip or repeat.
        store.saveArticles(id, feed(List(4500) { item("a$it", now - it / 100) }), null, null, now)
        val seen = ArrayList<Long>()
        store.scan { seen.add(it.id) }
        assertEquals(store.articles().map { it.id }, seen)

        var count = 0
        store.scan { ++count < 10 }
        assertEquals(10, count)
    }

    @Test fun manyArticlesAreMarkedAndFoundAtOnce() {
        val id = subscribe()
        store.saveArticles(id, feed(List(1200) { item("a$it", now - it) }), null, null, now)
        val ids = store.articles().map { it.id }
        store.setRead(ids, true)
        assertEquals(emptyMap<Long, Int>(), store.unread())
        assertEquals(ids.toSet(), store.existing(ids + listOf(-5L)))
    }

    @Test fun anAnswerForAFeedUnsubscribedMeanwhileIsDropped() {
        val id = subscribe()
        store.saveArticles(id, feed(listOf(item("a", now))), null, null, now)
        store.setSaved(store.articles().single().id, true)
        store.removeFeed(id)

        assertFalse(store.saveArticles(id, feed(listOf(item("a", now), item("late", now))), null, null, now))
        assertEquals(listOf("a"), store.articles(Selection.Everything).map { it.title })
        // Nor for a feed that is gone altogether.
        assertFalse(store.saveArticles(999, feed(listOf(item("late", now))), null, null, now))
    }
}
