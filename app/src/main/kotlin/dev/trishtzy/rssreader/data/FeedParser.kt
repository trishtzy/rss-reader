package dev.trishtzy.rssreader.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.ByteArrayInputStream
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

class NotAFeedException : Exception("This isn't an RSS or Atom feed")

/** Parses RSS 2.0, RSS 1.0 (RDF) and Atom. jsoup tolerates the malformed XML real feeds contain. */
object FeedParser {
    fun parse(bytes: ByteArray, url: String, charset: String? = null): ParsedFeed {
        val doc = document(bytes, url, charset)
        val root = doc.children().firstOrNull { it.name() in setOf("rss", "rdf:rdf", "feed") }
            ?: throw NotAFeedException()
        return if (root.name() == "feed") atom(root, url) else rss(root, url)
    }

    internal fun document(bytes: ByteArray, url: String, charset: String?): Document = try {
        Jsoup.parse(ByteArrayInputStream(bytes), charset, url, Parser.xmlParser())
    } catch (_: java.io.UnsupportedEncodingException) {
        Jsoup.parse(ByteArrayInputStream(bytes), null, url, Parser.xmlParser())
    }

    private fun rss(root: Element, url: String): ParsedFeed {
        val channel = root.child("channel") ?: throw NotAFeedException()
        val site = resolve(url, channel.textOf("link"))
        // RSS 1.0 puts items beside the channel instead of inside it.
        val items = (channel.children() + root.children()).filter { it.name() == "item" }.mapNotNull { item ->
            val guid = item.child("guid")
            val permalink = guid?.takeIf { !it.attr("isPermaLink").equals("false", ignoreCase = true) }
                ?.value().orEmpty().takeIf { it.startsWith("http") }.orEmpty()
            val link = resolve(site.ifEmpty { url }, item.textOf("link").ifEmpty { permalink })
            val description = item.textOf("description")
            item(
                guid = guid?.value().orEmpty(),
                title = item.textOf("title"),
                link = link,
                author = item.textOf("dc:creator").ifEmpty { item.textOf("author") },
                html = item.textOf("content:encoded").ifEmpty { description },
                summary = description,
                date = parseDate(item.textOf("pubdate")) ?: parseDate(item.textOf("dc:date")),
            )
        }
        return ParsedFeed(plain(channel.textOf("title")).ifEmpty { hostOf(site.ifEmpty { url }) }, site, items)
    }

    private fun atom(root: Element, url: String): ParsedFeed {
        val site = atomLink(root, url)
        val feedAuthor = root.child("author")?.textOf("name").orEmpty()
        val items = root.children().filter { it.name() == "entry" }.mapNotNull { entry ->
            val summary = entry.child("summary")?.let(::atomHtml).orEmpty()
            item(
                guid = entry.textOf("id"),
                title = entry.child("title")?.let(::atomHtml).orEmpty(),
                link = atomLink(entry, site.ifEmpty { url }),
                author = entry.child("author")?.textOf("name").orEmpty().ifEmpty { feedAuthor },
                html = entry.child("content")?.let(::atomHtml).orEmpty().ifEmpty { summary },
                summary = summary,
                date = parseDate(entry.textOf("published")) ?: parseDate(entry.textOf("updated")),
            )
        }
        val title = plain(root.child("title")?.let(::atomHtml).orEmpty())
        return ParsedFeed(title.ifEmpty { hostOf(site.ifEmpty { url }) }, site, items)
    }

    private fun item(
        guid: String, title: String, link: String, author: String, html: String, summary: String, date: Long?,
    ): ParsedItem? {
        val excerpt = plain(summary.ifEmpty { html }).take(400)
        val cleanTitle = plain(title).ifEmpty { excerpt.take(90) }
        if (cleanTitle.isEmpty() && link.isEmpty()) return null
        return ParsedItem(
            guid = guid.ifEmpty { link.ifEmpty { cleanTitle } },
            title = cleanTitle.ifEmpty { link },
            link = link,
            author = plain(author),
            html = html,
            excerpt = excerpt,
            publishedAt = date,
        )
    }

    /** Atom text can be plain, escaped HTML, or inline XHTML. Returns HTML for all three. */
    private fun atomHtml(element: Element): String = when (element.attr("type").lowercase()) {
        "xhtml" -> element.html()
        "html", "text/html" -> element.value()
        else -> org.jsoup.nodes.Entities.escape(element.value())
    }

    private fun atomLink(parent: Element, base: String): String {
        val links = parent.children().filter { it.name() == "link" }
        val link = links.firstOrNull { it.attr("rel").ifEmpty { "alternate" } == "alternate" }
        return resolve(base, link?.attr("href").orEmpty())
    }

    private fun Element.name() = tagName().lowercase()
    private fun Element.value() = wholeText().trim()
    private fun Element.child(name: String) = children().firstOrNull { it.name() == name }
    private fun Element.textOf(name: String) = child(name)?.value().orEmpty()
}

/** Strips markup and collapses whitespace. */
internal fun plain(html: String): String =
    if (html.isEmpty()) "" else Jsoup.parse(html).text().replace(' ', ' ').trim()

internal fun resolve(base: String, link: String): String {
    if (link.isBlank()) return ""
    return runCatching { URI(base).resolve(link.trim()).toString() }.getOrDefault(link.trim())
}

fun hostOf(url: String): String =
    runCatching { URI(url).host }.getOrNull()?.removePrefix("www.") ?: url

private val rfc822 = listOf("d MMM yyyy HH:mm:ss", "d MMM yyyy HH:mm", "d MMM yy HH:mm:ss")
    .map { DateTimeFormatter.ofPattern(it, Locale.US) }

private val zoneNames = mapOf(
    "GMT" to 0, "UT" to 0, "UTC" to 0, "Z" to 0, "EST" to -5, "EDT" to -4,
    "CST" to -6, "CDT" to -5, "MST" to -7, "MDT" to -6, "PST" to -8, "PDT" to -7,
)

/** Reads the RFC 822 dates of RSS and the ISO 8601 dates of Atom. Returns epoch milliseconds. */
internal fun parseDate(text: String): Long? {
    val value = text.trim().replace(Regex("\\s+"), " ")
    if (value.isEmpty()) return null
    runCatching { return OffsetDateTime.parse(value).toInstant().toEpochMilli() }
    runCatching { return Instant.parse(value).toEpochMilli() }
    runCatching { return LocalDateTime.parse(value.replace(' ', 'T')).toInstant(ZoneOffset.UTC).toEpochMilli() }
    runCatching { return LocalDate.parse(value).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }

    // The weekday is often wrong or localised, so ignore it.
    val withoutDay = value.substringAfter(", ", value)
    val zone = withoutDay.substringAfterLast(' ')
    val offset = zoneNames[zone.uppercase()]?.let { ZoneOffset.ofHours(it) }
        ?: runCatching { ZoneOffset.of(zone) }.getOrNull()
    val local = if (offset == null) withoutDay else withoutDay.substringBeforeLast(' ')
    for (format in rfc822) {
        runCatching {
            return LocalDateTime.parse(local, format).toInstant(offset ?: ZoneOffset.UTC).toEpochMilli()
        }
    }
    return null
}
