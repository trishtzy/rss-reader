package dev.trishtzy.rssreader.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/** Finds the article inside a web page, leaving out menus, sidebars, comments and the like. */
object Readable {
    private const val REMOVED = "script, style, noscript, template, iframe, object, embed, svg, form, button, input, select, " +
        "nav, aside, footer, [hidden], [aria-hidden=true], [role=navigation], [role=banner], [role=complementary], [role=contentinfo]"
    private val clutter = Regex(
        "comment|sidebar|share|social|related|promo|advert|sponsor|newsletter|subscribe|cookie|banner|breadcrumb|" +
            "popup|modal|masthead|footer|menu|navbar|pagination|recommend",
    )
    private val kept = setOf("html", "body", "article", "main")

    /** The article as HTML, or null when the page has no run of prose long enough to be one. */
    fun extract(html: String, url: String): String? {
        val document = Jsoup.parse(html, url)
        document.select(REMOVED).remove()
        // A name such as "ContainerWithSidebar" may sit on a wrapper around the whole article, so wrappers stay.
        val prose = document.text().length
        document.allElements.filter {
            it.normalName() !in kept && clutter.containsMatchIn("${it.className()} ${it.id()}".lowercase()) &&
                it.selectFirst("article, main, [role=main], [itemprop=articleBody]") == null && it.text().length < prose * MOST_OF_PAGE
        }.forEach { it.remove() }

        // Each paragraph votes for the element holding it, and half as strongly for the one above.
        val scores = HashMap<Element, Double>()
        document.select("p, pre, blockquote").forEach { paragraph ->
            val text = paragraph.text()
            if (text.length < MIN_PARAGRAPH) return@forEach
            val score = 1 + text.count { it == ',' } + minOf(text.length / 100.0, 3.0)
            paragraph.parent()?.let { parent ->
                scores.merge(parent, score, Double::plus)
                parent.parent()?.let { scores.merge(it, score / 2, Double::plus) }
            }
        }
        val best = scores.maxByOrNull { it.value }?.key ?: return null
        // A page's own <article> is a better boundary than the winning block inside it, which may miss the opening.
        // Sites that wrap every paragraph in its own element would otherwise give up one paragraph.
        val article = generateSequence(best) { it.parent() }.firstOrNull { it.`is`("article, main, [role=main], [itemprop=articleBody]") } ?: best
        if (article.text().length < MIN_ARTICLE) return null
        // Addresses are made absolute, so the copy still works without the page it came from.
        article.select("[href]").forEach { it.attr("href", it.absUrl("href")) }
        article.select("img").forEach { image ->
            val source = image.absUrl("src").ifEmpty { image.absUrl("data-src") }
            if (source.isNotEmpty()) image.attr("src", source)
        }
        return article.html()
    }

    private const val MIN_PARAGRAPH = 25
    private const val MIN_ARTICLE = 400
    private const val MOST_OF_PAGE = 0.5
}
