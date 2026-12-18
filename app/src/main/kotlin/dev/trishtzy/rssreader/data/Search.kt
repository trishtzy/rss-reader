package dev.trishtzy.rssreader.data

import java.text.Normalizer
import java.util.Locale

private val marks = Regex("\\p{Mn}+")

/** Lower case without accents, so "Café" and "cafe" compare equal. */
fun fold(text: String): String =
    (if (text.all { it.code < 128 }) text else marks.replace(Normalizer.normalize(text, Normalizer.Form.NFD), ""))
        .lowercase(Locale.ROOT)

/**
 * Everything stored, folded once so each keystroke only compares text.
 * Building and searching both take time with thousands of articles, so do them off the main thread.
 */
class SearchIndex(library: Library) {
    private class Entry(val article: Article, val title: String, val rest: String)

    private val entries = library.everyFeed.associate { it.id to fold(it.title) }.let { feeds ->
        library.everyArticle.map {
            Entry(it, fold(it.title), fold("${it.excerpt}\n${it.author}") + "\n" + feeds[it.feedId].orEmpty())
        }
    }

    /**
     * Articles where every word of [query] appears in the title, excerpt, author or feed name, in any order.
     * Those with every word in the title come first. Each group keeps the library's order, newest first.
     */
    fun find(query: String): List<Article> {
        val words = fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val (inTitle, elsewhere) = entries.filter { entry -> words.all { it in entry.title || it in entry.rest } }
            .partition { entry -> words.all { it in entry.title } }
        return (inTitle + elsewhere).map { it.article }
    }
}
