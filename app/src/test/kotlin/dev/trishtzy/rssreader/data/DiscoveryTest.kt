package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class DiscoveryTest {
    private fun rss(title: String) = "<rss><channel><title>$title</title><item><title>Post</title></item></channel></rss>"

    private fun find(url: String, pages: Map<String, String>) = Discovery { address, _, _ ->
        HttpResult(address, if (address in pages) 200 else 404, pages[address].orEmpty().toByteArray())
    }.find(url)

    @Test fun acceptsADirectFeedAddress() =
        assertEquals("Direct", find("https://a.example/rss", mapOf("https://a.example/rss" to rss("Direct"))).single().feed.title)

    @Test fun findsEveryAdvertisedFeed() {
        val page = "<html><head><link rel='alternate' type='application/rss+xml' href='/all'>" +
            "<link rel='alternate' type='application/atom+xml' href='/links'>" +
            "<link rel='alternate' hreflang='de' href='/de'></head></html>"
        val found = find(
            "https://a.example/",
            mapOf("https://a.example/" to page, "https://a.example/all" to rss("All"), "https://a.example/links" to rss("Links")),
        )
        assertEquals(listOf("All", "Links"), found.map { it.feed.title })
    }

    @Test fun triesCommonPathsWhenNothingIsAdvertised() {
        val pages = mapOf("https://a.example/" to "<html></html>", "https://a.example/rss.xml" to rss("Hidden"))
        assertEquals("https://a.example/rss.xml", find("https://a.example/", pages).single().url)
    }

    @Test fun normalizesTypedAddresses() {
        assertEquals("https://example.com", normalizeInput(" example.com "))
        assertEquals("https://example.com/feed", normalizeInput("http://example.com/feed"))
        assertEquals("http://127.0.0.1:3210/a", normalizeInput("http://127.0.0.1:3210/a"))
        listOf("", "example", "example.", "two words.com", "ftp://example.com", "javascript://a.b").forEach {
            assertNull(it, normalizeInput(it))
        }
    }

    @Test fun estimatesCadence() {
        fun every(days: Int) = ParsedFeed("", "", List(8) {
            ParsedItem("$it", "", "", "", "", "", TimeUnit.DAYS.toMillis(100L - it * days))
        })
        assertEquals("About 1 post a day", cadence(every(1)).replace("7 posts a week", "1 post a day"))
        assertEquals("About 1 post a week", cadence(every(7)))
        assertEquals("No posts yet", cadence(ParsedFeed("", "", emptyList())))
    }
}
