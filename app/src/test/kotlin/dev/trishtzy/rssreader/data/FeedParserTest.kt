package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class FeedParserTest {
    private fun parse(xml: String, url: String = "https://example.com/feed") = FeedParser.parse(xml.toByteArray(), url)

    @Test fun readsRssWithFullContent() {
        val feed = parse(
            """<?xml version="1.0"?><rss version="2.0"><channel><title>Notes &amp; more</title><link>https://example.com/</link>
            <item><title>First</title><link>/first</link><guid isPermaLink="false">id-1</guid><dc:creator>Mara</dc:creator>
            <pubDate>Wed, 16 Dec 2026 08:30:00 GMT</pubDate><description>Short &lt;b&gt;text&lt;/b&gt;</description>
            <content:encoded><![CDATA[<p>Full text</p>]]></content:encoded></item></channel></rss>""",
        )
        assertEquals("Notes & more", feed.title)
        assertEquals("https://example.com/", feed.siteUrl)
        val item = feed.items.single()
        assertEquals("id-1", item.guid)
        assertEquals("https://example.com/first", item.link)
        assertEquals("Mara", item.author)
        assertEquals("<p>Full text</p>", item.html)
        assertEquals("Short text", item.excerpt)
        assertEquals(Instant.parse("2026-12-16T08:30:00Z").toEpochMilli(), item.publishedAt)
    }

    @Test fun readsAtomIncludingXhtml() {
        val feed = parse(
            """<feed xmlns="http://www.w3.org/2005/Atom"><title>Atom</title><link rel="self" href="/atom"/><link href="https://a.example/"/>
            <author><name>Default</name></author>
            <entry><id>urn:1</id><title type="html">A &amp;lt;tag&amp;gt;</title><link rel="alternate" href="post"/>
            <updated>2026-12-16T10:00:00+02:00</updated><content type="xhtml"><div><p>Hi <em>you</em></p></div></content></entry></feed>""",
        )
        assertEquals("https://a.example/", feed.siteUrl)
        val item = feed.items.single()
        assertEquals("A <tag>", item.title)
        assertEquals("https://a.example/post", item.link)
        assertEquals("Default", item.author)
        assertEquals("Hi you", item.excerpt)
        assertEquals(Instant.parse("2026-12-16T08:00:00Z").toEpochMilli(), item.publishedAt)
    }

    @Test fun readsRss1ItemsBesideTheChannel() {
        val feed = parse(
            """<rdf:RDF><channel><title>Old</title><link>https://old.example</link></channel>
            <item><title>One</title><link>https://old.example/1</link><dc:date>2026-01-02</dc:date></item></rdf:RDF>""",
        )
        assertEquals("One", feed.items.single().title)
        assertEquals("https://old.example/1", feed.items.single().guid)
    }

    private fun rssItem(item: String) = parse(
        "<rss><channel><title>News</title><link>https://news.example/</link><item><title>A story</title>" +
            "<link>https://story.example/a</link>$item</item></channel></rss>",
    ).items.single()

    @Test fun anExcerptOfNothingButLinkTextIsEmpty() {
        val comments = "<a href=\"https://news.example/item?id=1\">Comments</a>"
        val linkOnly = rssItem("<description><![CDATA[$comments]]></description>")
        assertEquals("", linkOnly.excerpt)
        assertEquals(comments, linkOnly.html)
        assertEquals("", rssItem("<description><![CDATA[<p><a href='/1'>Article</a> | <a href='/2'>Comments</a></p>]]></description>").excerpt)
        // Real words around a link stay exactly as they were.
        assertEquals("Read the Comments first.", rssItem("<description><![CDATA[Read the $comments first.]]></description>").excerpt)
        assertEquals("Comments", rssItem("<description>Comments</description>").excerpt)
        assertEquals("", rssItem("<description><![CDATA[<a href='/a'><img src='/a.png'></a>]]></description>").excerpt)
    }

    @Test fun marksAnItemWithNothingToReadAsLinkOnly() {
        val discussion = "https://news.example/item?id=1"
        val hackerNews = rssItem("<comments>$discussion</comments><description><![CDATA[<a href=\"$discussion\">Comments</a>]]></description>")
        assertTrue(hackerNews.linkOnly)
        assertEquals(discussion, hackerNews.commentsUrl)
        assertTrue(rssItem("").linkOnly)
        assertEquals(null, rssItem("").commentsUrl)
        // Most blogs name a comments page for every post. Having one does not make a post link-only.
        val blog = rssItem("<comments>https://story.example/a#comments</comments><description>Words to read.</description>")
        assertFalse(blog.linkOnly)
        assertEquals("https://story.example/a#comments", blog.commentsUrl)
        assertFalse(rssItem("<description><![CDATA[<a href='/a'><img src='/a.png'></a>]]></description>").linkOnly)
        // A discussion at the article's own address is not offered a second time.
        assertEquals(null, rssItem("<comments>http://story.example/a/</comments>").commentsUrl)
    }

    @Test fun addsTheCommentsElementAsALinkOnce() {
        val link = "<p><a href=\"https://news.example/item?id=1\">Comments</a></p>"
        val bare = rssItem("<comments>https://news.example/item?id=1</comments>")
        assertEquals(link, bare.html)
        assertEquals("", bare.excerpt)
        val article = rssItem("<comments>/item?id=1</comments><slash:comments>12</slash:comments><description>Some words.</description>")
        assertEquals("Some words.$link", article.html)
        assertEquals("Some words.", article.excerpt)
        // Hacker News gives the same address in both places.
        val twice = "<a href=\"http://news.example/item?id=1\">Comments</a>"
        assertEquals(twice, rssItem("<comments>https://news.example/item?id=1</comments><description><![CDATA[$twice]]></description>").html)
        assertEquals("", rssItem("<comments>mailto:a@news.example</comments>").html)
        // A self post's discussion is the article itself.
        assertEquals("Ask away.", rssItem("<comments>http://story.example/a/</comments><description>Ask away.</description>").html)
        val full = rssItem("<comments>https://news.example/item?id=1</comments><content:encoded><![CDATA[<p>Short post.</p>]]></content:encoded>")
        assertEquals("<p>Short post.</p>$link", full.html)
        assertEquals("Short post.", full.excerpt)
    }

    @Test fun comparesAddresses() {
        assertTrue(sameAddress("http://a.example/x/", " https://a.example/x"))
        assertFalse(sameAddress("https://a.example/x?id=1", "https://a.example/x?id=2"))
    }

    @Test fun rejectsWebPages() {
        assertThrows(NotAFeedException::class.java) { parse("<!doctype html><html><body>Hello</body></html>") }
        assertThrows(NotAFeedException::class.java) { parse("") }
    }

    @Test fun readsCommonDateFormats() {
        val expected = Instant.parse("2026-12-16T08:30:00Z").toEpochMilli()
        listOf(
            "Wed, 16 Dec 2026 08:30:00 +0000", "16 Dec 2026 08:30 GMT", "Mon, 16 Dec 2026 03:30:00 EST",
            "2026-12-16T08:30:00Z", "2026-12-16 08:30:00",
        ).forEach { assertEquals(it, expected, parseDate(it)) }
        assertEquals(null, parseDate("soon"))
    }
}
