package dev.trishtzy.rssreader.ui

import dev.trishtzy.rssreader.data.Feed
import dev.trishtzy.rssreader.data.Library
import dev.trishtzy.rssreader.data.Selection
import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleListTest {
    private fun feed(id: Long, folder: String) = Feed(id, "https://example.com/$id.xml", "", "Feed $id", folder, id.toInt())

    private val library = Library(
        folders = listOf("Tech", "Design", "Culture", "Empty"),
        feeds = listOf(feed(1, "Tech"), feed(2, "Design"), feed(3, "Tech"), feed(4, "Culture")),
        unread = mapOf(1L to 1, 2L to 1, 3L to 1),
    )

    @Test fun countsUnreadForEachSelection() {
        assertEquals(3, library.unread(Selection.All))
        assertEquals(2, library.unread(Selection.Folder("Tech")))
        assertEquals(1, library.unread(Selection.OneFeed(2)))
        assertEquals(0, library.unread(Selection.OneFeed(4)))
    }

    @Test fun chipsAreFoldersWithFeedsAndTheirUnreadCounts() =
        assertEquals(listOf("Tech" to 2, "Design" to 1, "Culture" to 0), library.folderChips())

    @Test fun countLabels() {
        assertEquals("No unread articles", countLabel(0, "No unread articles", "unread"))
        assertEquals("1 unread", countLabel(1, "No unread articles", "unread"))
        assertEquals("1 article", countLabel(1, "No saved articles", "article", "articles"))
        assertEquals("12 articles", countLabel(12, "No saved articles", "article", "articles"))
    }
}
