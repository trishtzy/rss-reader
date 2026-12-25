package dev.trishtzy.rssreader.data

data class Feed(
    val id: Long,
    val url: String,
    val siteUrl: String,
    val title: String,
    val folder: String,
    /** Index into the tint palette. Assigned once, so a feed keeps its colour. */
    val tint: Int,
    val failed: Boolean = false,
)

/** An article as shown in lists. The body is loaded separately because it can be large. */
data class Article(
    val id: Long,
    val feedId: Long,
    val title: String,
    val link: String,
    val author: String,
    val excerpt: String,
    val publishedAt: Long,
    val read: Boolean,
    val saved: Boolean,
    /** Whether a copy of the full article from its own page is stored, in place of what the feed sent. */
    val fullCopy: Boolean = false,
    /** The public snapshot of the article on archive.org, when there is one. */
    val archiveUrl: String? = null,
    /** Whether the feed sent a link and nothing to read, as Hacker News does. Lists open such an article in the browser. */
    val linkOnly: Boolean = false,
    /** Where the article is discussed, when the feed says. */
    val commentsUrl: String? = null,
)

data class ParsedFeed(val title: String, val siteUrl: String, val items: List<ParsedItem>)

data class ParsedItem(
    val guid: String,
    val title: String,
    val link: String,
    val author: String,
    val html: String,
    val excerpt: String,
    /** Null when the feed gives no usable date. */
    val publishedAt: Long?,
    val linkOnly: Boolean = false,
    val commentsUrl: String? = null,
)

data class FeedCandidate(val url: String, val feed: ParsedFeed)

data class OpmlFeed(val title: String, val url: String, val siteUrl: String, val folder: String)
