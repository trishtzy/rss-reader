package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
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
