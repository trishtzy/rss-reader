package dev.trishtzy.rssreader.data

import org.jsoup.nodes.Element
import org.jsoup.nodes.Entities

object Opml {
    fun parse(bytes: ByteArray): List<OpmlFeed> {
        val body = FeedParser.document(bytes, "", null).getElementsByTag("opml").firstOrNull()
            ?.getElementsByTag("body")?.firstOrNull()
            ?: throw IllegalArgumentException("This isn't an OPML file")
        val feeds = mutableListOf<OpmlFeed>()
        fun visit(parent: Element, folder: String) {
            for (outline in parent.children().filter { it.tagName().equals("outline", ignoreCase = true) }) {
                val attributes = outline.attributes()
                val name = attributes.getIgnoreCase("title").ifEmpty { attributes.getIgnoreCase("text") }.trim()
                val url = attributes.getIgnoreCase("xmlUrl").trim()
                if (url.isEmpty()) visit(outline, name.ifEmpty { folder })
                else feeds += OpmlFeed(name, url, attributes.getIgnoreCase("htmlUrl").trim(), folder)
            }
        }
        visit(body, "")
        return feeds.distinctBy { it.url }
    }

    fun write(feeds: List<Feed>): String = buildString {
        fun attribute(value: String) = Entities.escape(value).replace("\"", "&quot;")
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<opml version=\"2.0\">\n")
        append("  <head><title>RSS Reader feeds</title></head>\n  <body>\n")
        for ((folder, members) in feeds.groupBy { it.folder }) {
            append("    <outline text=\"${attribute(folder)}\">\n")
            for (feed in members) {
                append("      <outline type=\"rss\" text=\"${attribute(feed.title)}\" ")
                append("xmlUrl=\"${attribute(feed.url)}\" htmlUrl=\"${attribute(feed.siteUrl)}\" />\n")
            }
            append("    </outline>\n")
        }
        append("  </body>\n</opml>\n")
    }
}
