package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleBodyTest {
    private fun parse(html: String) = ArticleBody.parse(html, "https://example.com/post")

    @Test fun keepsInlineStylesAndResolvesLinks() {
        assertEquals(
            listOf(Block.Paragraph(listOf(
                Span("A "), Span("bold", bold = true), Span(" and "), Span("link", link = "https://example.com/x"), Span("."),
            ))),
            parse("<p>A <b>bold</b>\n and <a href='/x'>link</a>.</p>"),
        )
    }

    @Test fun separatesBlocks() {
        val blocks = parse(
            "loose text<h2>Title</h2><blockquote><p>Quoted</p></blockquote><ul><li>One</li><li>Two</li></ul>" +
                "<ol start='3'><li>Three</li></ol><pre><code>a\n  b</code></pre><hr><img src='/i.png' alt='Pic'>",
        )
        assertEquals(Block.Paragraph(listOf(Span("loose text"))), blocks[0])
        assertEquals(Block.Heading(listOf(Span("Title"))), blocks[1])
        assertEquals(Block.Quote(listOf(Span("Quoted"))), blocks[2])
        assertEquals(Block.ListItem("•", 1, listOf(Span("One"))), blocks[3])
        assertEquals(Block.ListItem("3.", 1, listOf(Span("Three"))), blocks[5])
        assertEquals(Block.Code("a\n  b"), blocks[6])
        assertEquals(Block.Rule, blocks[7])
        assertEquals(Block.Image("https://example.com/i.png", "Pic"), blocks[8])
    }

    @Test fun dropsScriptsTrackersAndUnsafeLinks() {
        assertTrue(parse("<script>x()</script><iframe src='https://a'></iframe><img src='/t.gif' width='1'>").isEmpty())
        assertEquals(listOf(Block.Paragraph(listOf(Span("tap")))), parse("<a href='javascript:x()'>tap</a>"))
    }

    @Test fun countsWords() = assertEquals(4, ArticleBody.words(parse("<p>one two</p><p>three <i>four</i></p>")))
}
