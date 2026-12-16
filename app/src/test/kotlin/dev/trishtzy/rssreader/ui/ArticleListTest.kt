package dev.trishtzy.rssreader.ui

import dev.trishtzy.rssreader.data.Article
import dev.trishtzy.rssreader.data.Feed
import dev.trishtzy.rssreader.data.Library
import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleListTest {
    private fun feed(id: Long, folder: String) = Feed(id, "https://example.com/$id.xml", "", "Feed $id", folder, id.toInt())
    private fun article(id: Long, feedId: Long, read: Boolean = false) = Article(id, feedId, "Article $id", "", "", "", -id, read, false)

    private val library = Library(
        folders = listOf("Tech", "Design", "Culture", "Empty"),
        feeds = listOf(feed(1, "Tech"), feed(2, "Design"), feed(3, "Tech"), feed(4, "Culture")),
        articles = listOf(article(1, 1), article(2, 2, read = true), article(3, 3), article(4, 1, read = true), article(5, 2)),
    )

    @Test fun showsEverythingWithoutAFilter() = assertEquals(library.articles, library.showing(null, null))

    @Test fun showsOneFolderInListOrder() = assertEquals(listOf(1L, 3L, 4L), library.showing("Tech", null).map { it.id })

    @Test fun showsOneFeed() = assertEquals(listOf(2L, 5L), library.showing(null, 2).map { it.id })

    @Test fun chipsAreFoldersWithFeedsAndTheirUnreadCounts() =
        assertEquals(listOf("Tech" to 2, "Design" to 1, "Culture" to 0), library.folderChips())

    @Test fun countLabels() {
        assertEquals("No unread articles", countLabel(0, "No unread articles", "unread"))
        assertEquals("1 unread", countLabel(1, "No unread articles", "unread"))
        assertEquals("1 article", countLabel(1, "No saved articles", "article", "articles"))
        assertEquals("12 articles", countLabel(12, "No saved articles", "article", "articles"))
    }
}
