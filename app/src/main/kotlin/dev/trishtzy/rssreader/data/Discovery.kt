package dev.trishtzy.rssreader.data

import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** Finds the feeds behind a website address. */
class Discovery(private val http: Http) {
    fun find(url: String): List<FeedCandidate> {
        val page = http.get(url, null, null)
        if (page.status != 200) throw IOException("The site answered with an error (${page.status})")
        runCatching { FeedParser.parse(page.body, page.url, page.charset) }
            .onSuccess { return listOf(FeedCandidate(page.url, it)) }

        val document = Jsoup.parse(page.body.inputStream(), page.charset, page.url)
        val advertised = document.select("link[href]").filter { link ->
            val type = link.attr("type").lowercase()
            link.attr("rel").lowercase().split(' ').contains("alternate") &&
                (type.contains("rss") || type.contains("atom"))
        }.map { it.absUrl("href") }.filter { it.isNotEmpty() }
            // A secure page's feeds are fetched securely, whatever its links say.
            .map { if (isInsecure(url)) it else secure(it) }.distinct().take(MAX_CANDIDATES)

        val found = advertised.mapNotNull(::load)
        if (found.isNotEmpty()) return found.distinctBy { it.url }
        return COMMON_PATHS.firstNotNullOfOrNull { load(resolve(page.url, it)) }?.let(::listOf).orEmpty()
    }

    private fun load(url: String): FeedCandidate? = runCatching {
        val result = http.get(url, null, null)
        if (result.status != 200) return null
        FeedCandidate(result.url, FeedParser.parse(result.body, result.url, result.charset))
    }.getOrNull()

    private companion object {
        const val MAX_CANDIDATES = 6
        val COMMON_PATHS = listOf("/feed", "/rss", "/feed.xml", "/rss.xml", "/atom.xml", "/index.xml")
    }
}

/** For example "About 3 posts a week", estimated from the dates in the feed. */
fun cadence(feed: ParsedFeed): String {
    val dates = feed.items.mapNotNull { it.publishedAt }.sorted()
    if (feed.items.isEmpty()) return "No posts yet"
    if (dates.size < 2) return if (feed.items.size == 1) "1 post" else "${feed.items.size} posts"
    val days = ((dates.last() - dates.first()).toDouble() / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(1.0)
    val perDay = (dates.size - 1) / days
    fun about(count: Double, unit: String): String {
        val rounded = count.roundToInt().coerceAtLeast(1)
        return "About $rounded ${if (rounded == 1) "post" else "posts"} a $unit"
    }
    return when {
        perDay >= 1.5 -> about(perDay, "day")
        perDay * 7 >= 0.75 -> about(perDay * 7, "week")
        perDay * 30 >= 0.75 -> about(perDay * 30, "month")
        else -> about(perDay * 365, "year")
    }
}
