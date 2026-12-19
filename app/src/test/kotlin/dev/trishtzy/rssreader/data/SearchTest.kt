package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTest {
    private fun article(id: Long, feedId: Long, title: String, excerpt: String = "", author: String = "", read: Boolean = false) =
        Article(id, feedId, title, "", author, excerpt, -id, read, false)

    // Newest first, as the library keeps them.
    private val feeds = listOf(Feed(1, "", "", "Low Tech Notes", "Tech", 0), Feed(2, "", "", "Señal Weekly", "Culture", 1))
    private val articles = listOf(
            article(1, 2, "Slow software, fast trains"),
            article(2, 1, "Why plain text keeps outliving every app", "Notes I wrote years ago still open everywhere.", "Mara Ellis"),
            article(3, 1, "A week with a paper calendar", "It never once asked me to update it.", "Mara Ellis", read = true),
            article(4, 2, "Crème brûlée at the café", "A plain recipe for a slow week.", "Zoë Ångström"),
            article(5, 1, "RSS never left", "Plain feeds, read every week."),
            article(6, 1, "A slow week"),
    )

    private fun found(query: String, limit: Int = 100) = search(query, feeds, limit) { each -> articles.all(each) }
    private fun find(query: String) = found(query).articles.map { it.id }

    @Test fun listsOnlyTheBestWhenMoreMatchThanFit() {
        // "week" matches five. The two title matches fill the list, so they are the ones kept.
        assertEquals(listOf(3L, 6L), found("week", 2).articles.map { it.id })
        assertEquals(true, found("week", 2).more)
        assertEquals(false, found("week", 5).more)
    }

    @Test fun stopsReadingOnceNothingLaterCouldBeListed() {
        var read = 0
        search("a", feeds, 1) { each -> articles.all { read++; each(it) } }
        // The first title match fills a list of one, and the second shows there are more. No later one could displace it.
        assertEquals(2, read)
    }

    @Test fun foldDropsCaseAndAccents() {
        assertEquals("creme brulee", fold("Crème BRÛLÉE"))
        assertEquals("angstrom", fold("Ångström"))
        assertEquals("plain", fold("PLAIN"))
    }

    @Test fun nothingTypedFindsNothing() {
        assertEquals(emptyList<Long>(), find(""))
        assertEquals(emptyList<Long>(), find("  \n "))
    }

    @Test fun ignoresCase() = assertEquals(listOf(5L), find("rss NEVER"))

    @Test fun ignoresAccentsInTheArticle() = assertEquals(listOf(4L), find("creme brulee"))

    @Test fun ignoresAccentsInTheQuery() = assertEquals(listOf(2L), find("pláin téxt"))

    @Test fun findsByExcerpt() = assertEquals(listOf(3L), find("update"))

    @Test fun findsByAuthor() {
        assertEquals(listOf(2L, 3L), find("mara"))
        assertEquals(listOf(4L), find("angstrom"))
    }

    @Test fun findsByFeedName() {
        assertEquals(listOf(2L, 3L, 5L, 6L), find("low tech"))
        assertEquals(listOf(1L, 4L), find("senal"))
    }

    @Test fun findsReadArticlesToo() = assertEquals(listOf(3L), find("calendar"))

    @Test fun everyWordMustMatchInAnyOrderAndAnyField() {
        // "ellis" is the author, "paper" the title, "notes" the feed.
        assertEquals(listOf(3L), find("ellis notes paper"))
        assertEquals(emptyList<Long>(), find("paper zebra"))
    }

    @Test fun wordsMatchInsideLongerWords() = assertEquals(listOf(2L), find("outliv"))

    @Test fun aWordDoesNotMatchAcrossTwoFields() = assertEquals(emptyList<Long>(), find("everywhere.mara"))

    @Test fun titleMatchesComeFirstNewestFirstInEachGroup() {
        // 3 and 6 have "week" in their titles. 1 has it in the feed name, 4 and 5 in the excerpt.
        assertEquals(listOf(3L, 6L, 1L, 4L, 5L), find("week"))
        // 2 has "plain" in its title. 4 and 5 only mention it.
        assertEquals(listOf(2L, 4L, 5L), find("plain"))
    }

    @Test fun aTitleMatchNeedsEveryWordInTheTitle() {
        // Only 6 has both words in its title. 1 has "slow" there but "week" in the feed name.
        assertEquals(listOf(6L, 1L, 4L), find("slow week"))
    }
}
