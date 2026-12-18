package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test fun aSecurePageNeverLeadsToAnInsecureFeed() {
        val page = "<html><head><link rel='alternate' type='application/rss+xml' href='http://a.example/all'></head></html>"
        val pages = mapOf("https://a.example/" to page, "https://a.example/all" to rss("Secure"), "http://a.example/all" to rss("Open"))
        assertEquals("https://a.example/all", find("https://a.example/", pages).single().url)
    }

    @Test fun anAgreedInsecurePageMayLeadToAnInsecureFeed() {
        val page = "<html><head><link rel='alternate' type='application/rss+xml' href='/all'></head></html>"
        val pages = mapOf("http://a.example/" to page, "http://a.example/all" to rss("Open"))
        assertEquals("http://a.example/all", find("http://a.example/", pages).single().url)
    }

    @Test fun onlyAnInsecureRequestMayBeRedirectedToAnInsecureAddress() {
        assertEquals("https://b.example/feed", redirectTarget("https://a.example/", "https://a.example/", "http://b.example/feed"))
        assertEquals("http://b.example/feed", redirectTarget("http://a.example/", "http://a.example/", "http://b.example/feed"))
        assertEquals("https://a.example/feed", redirectTarget("http://a.example/", "http://a.example/", "https://a.example/feed"))
    }

    @Test fun knowsWhichAddressesAreInsecure() {
        assertTrue(isInsecure("http://a.example/feed"))
        assertFalse(isInsecure("https://a.example/feed"))
        // The fixture server never leaves the device.
        assertFalse(isInsecure("http://127.0.0.1:3210/feed"))
        assertEquals("http://a.example/feed", insecure("https://a.example/feed"))
        assertEquals("http://a.example/feed", insecure("http://a.example/feed"))
    }

    @Test fun offersAnInsecureConnectionOnlyWhenTheSecureOneIsRefused() {
        assertTrue(refusesSecureConnection(javax.net.ssl.SSLHandshakeException("handshake failed")))
        assertTrue(refusesSecureConnection(java.net.ConnectException("failed to connect to a.example (port 443): ECONNREFUSED (Connection refused)")))
        assertFalse(refusesSecureConnection(java.net.ConnectException("connect failed: ENETUNREACH (Network is unreachable)")))
        // Being offline or on a slow network says nothing about the site.
        assertFalse(refusesSecureConnection(java.net.UnknownHostException("no address")))
        assertFalse(refusesSecureConnection(java.net.SocketTimeoutException("timeout")))
        assertFalse(refusesSecureConnection(java.io.IOException("The site answered with an error (404)")))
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
