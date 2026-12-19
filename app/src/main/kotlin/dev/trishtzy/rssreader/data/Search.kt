package dev.trishtzy.rssreader.data

import java.text.Normalizer
import java.util.Locale

private val marks = Regex("\\p{Mn}+")

/** Lower case without accents, so "Café" and "cafe" compare equal. */
fun fold(text: String): String =
    (if (text.all { it.code < 128 }) text else marks.replace(Normalizer.normalize(text, Normalizer.Form.NFD), ""))
        .lowercase(Locale.ROOT)

/** What a search found: the best [articles], and whether more matched than are listed. */
class Found(val articles: List<Article>, val more: Boolean)

/**
 * Articles where every word of [query] appears in the title, excerpt, author or feed name, in any order.
 * Those with every word in the title come first. Each group keeps the order [scan] gives, newest first.
 * [scan] hands over every stored article until told to stop, so that a large library is never held at once.
 * This reads everything, so run it off the main thread.
 */
fun search(query: String, feeds: List<Feed>, limit: Int, scan: ((Article) -> Boolean) -> Unit): Found {
    val words = fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return Found(emptyList(), false)
    val names = feeds.associate { it.id to fold(it.title) }
    val inTitle = ArrayList<Article>()
    val elsewhere = ArrayList<Article>()
    var total = 0
    scan { article ->
        val title = fold(article.title)
        if (words.all { it in title }) {
            total++
            if (inTitle.size < limit) inTitle += article
        } else {
            val rest = fold("${article.excerpt}\n${article.author}") + "\n" + names[article.feedId].orEmpty()
            if (words.all { it in title || it in rest }) {
                total++
                if (elsewhere.size < limit) elsewhere += article
            }
        }
        // Once the list is full of title matches, nothing later can change it.
        inTitle.size < limit || total <= limit
    }
    return Found((inTitle + elsewhere).take(limit), total > limit)
}
