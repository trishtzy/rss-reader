package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OpmlTest {
    @Test fun roundTripsFoldersAndSpecialCharacters() {
        val feeds = listOf(
            Feed(1, "https://a.example/rss?x=1&y=2", "https://a.example", "A \"quoted\" & <odd>", "Tech", 0),
            Feed(2, "https://b.example/rss", "https://b.example", "B", "Design", 1),
        )
        assertEquals(
            feeds.map { OpmlFeed(it.title, it.url, it.siteUrl, it.folder) },
            Opml.parse(Opml.write(feeds).toByteArray()),
        )
    }

    @Test fun readsFeedsOutsideFolders() {
        val opml = "<opml><body><outline text='A' xmlUrl='https://a.example/rss'/></body></opml>"
        assertEquals(listOf(OpmlFeed("A", "https://a.example/rss", "", "")), Opml.parse(opml.toByteArray()))
    }

    @Test fun rejectsOtherFiles() {
        assertThrows(IllegalArgumentException::class.java) { Opml.parse("<html></html>".toByteArray()) }
    }
}
