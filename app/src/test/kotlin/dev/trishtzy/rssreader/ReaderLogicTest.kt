package dev.trishtzy.rssreader

import dev.trishtzy.rssreader.data.ArticleBody
import dev.trishtzy.rssreader.data.Block
import dev.trishtzy.rssreader.data.Span
import dev.trishtzy.rssreader.ui.byline
import dev.trishtzy.rssreader.ui.isWebLink
import dev.trishtzy.rssreader.ui.readMinutes
import dev.trishtzy.rssreader.ui.readerBlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ReaderLogicTest {
    private fun parse(html: String) = ArticleBody.parse(html, "https://example.com/post")
    private fun paragraph(text: String) = Block.Paragraph(listOf(Span(text)))

    @Test fun readingTimeRoundsUpAndIsNeverZero() {
        assertEquals(listOf(1, 1, 1, 2, 6), listOf(0, 1, 220, 221, 1320).map(::readMinutes))
    }

    @Test fun bylineLeavesOutAMissingAuthor() {
        val date = 1_797_422_400_000 // 16 Dec 2026 12:00 UTC
        assertEquals("Mara Ellis · 16 Dec 2026", byline("Mara Ellis", date, ZoneOffset.UTC))
        assertEquals("16 Dec 2026", byline(" ", date, ZoneOffset.UTC))
    }

    @Test fun onlyWebLinksOpen() {
        assertTrue(isWebLink("https://example.com/a"))
        assertTrue(isWebLink("HTTP://example.com"))
        for (link in listOf("", "javascript:alert(1)", "intent://x#Intent;end", "file:///sdcard/a", "mailto:a@example.com")) {
            assertFalse(link, isWebLink(link))
        }
    }

    @Test fun dropsALeadingHeadingThatRepeatsTheTitle() {
        val parsed = parse("<h1> My post </h1><p>Body</p><h2>My Post</h2>")
        assertEquals(parsed.drop(1), readerBlocks(parsed, "My Post", "Body"))
        assertEquals(parsed, readerBlocks(parsed, "Another title", "Body"))
    }

    @Test fun linkOnlyBodiesFallBackToTheExcerpt() {
        val comments = parse("<a href='https://news.example.com/item?id=1'>Comments</a>")
        assertEquals(emptyList<Block>(), readerBlocks(comments, "A link", "Comments"))
        assertEquals(listOf(paragraph("Why it matters.")), readerBlocks(comments, "A link", " Why it matters. "))
        assertEquals(emptyList<Block>(), readerBlocks(emptyList(), "A link", ""))
        assertEquals(listOf(paragraph("Summary")), readerBlocks(emptyList(), "A link", "Summary"))
    }

    @Test fun keepsBodiesWithTextImagesOrCode() {
        for (html in listOf("<p>Read <a href='/x'>this</a></p>", "<img src='/i.png'>", "<pre>x = 1</pre>")) {
            val parsed = parse(html)
            assertEquals(parsed, readerBlocks(parsed, "Title", "Excerpt"))
        }
    }

    @Test fun nextFollowsTheQueueAndSkipsMissingArticles() {
        val queue = listOf(5L, 3L, 9L, 1L)
        assertEquals(3L, nextInQueue(queue, 5, setOf(5, 3, 9, 1)))
        assertEquals(1L, nextInQueue(queue, 3, setOf(5, 3, 1)))
        assertNull(nextInQueue(queue, 1, setOf(5, 3, 9, 1)))
        assertNull(nextInQueue(queue, 9, setOf(5, 3, 9)))
        assertNull(nextInQueue(queue, 7, setOf(5, 3, 9, 1)))
        assertNull(nextInQueue(emptyList(), 5, setOf(5)))
    }
}
