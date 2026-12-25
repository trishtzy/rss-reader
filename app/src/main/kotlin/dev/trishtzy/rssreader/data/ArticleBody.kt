package dev.trishtzy.rssreader.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

data class Span(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val link: String? = null,
)

sealed interface Block {
    data class Paragraph(val spans: List<Span>) : Block
    data class Heading(val spans: List<Span>) : Block
    data class Quote(val spans: List<Span>) : Block
    data class ListItem(val marker: String, val depth: Int, val spans: List<Span>) : Block
    data class Code(val text: String) : Block
    data class Image(val url: String, val description: String) : Block
    data object Rule : Block
}

/** Converts feed HTML into blocks the reader can draw natively. Scripts and embeds are dropped. */
object ArticleBody {
    private val skipped = setOf("script", "style", "iframe", "object", "embed", "form", "svg", "noscript", "video", "audio", "template")
    private val containers = setOf(
        "p", "div", "article", "section", "main", "header", "footer", "figure", "figcaption", "aside", "address",
        "table", "thead", "tbody", "tfoot", "tr", "dl", "dt", "dd", "details", "summary", "body", "center",
    )

    fun parse(html: String, baseUrl: String): List<Block> {
        val builder = Builder()
        builder.children(Jsoup.parseBodyFragment(html, baseUrl).body(), Style())
        builder.flush()
        return builder.blocks
    }

    fun words(blocks: List<Block>): Int = blocks.sumOf { block ->
        val text = when (block) {
            is Block.Paragraph -> block.spans.text()
            is Block.Heading -> block.spans.text()
            is Block.Quote -> block.spans.text()
            is Block.ListItem -> block.spans.text()
            is Block.Code -> block.text
            else -> ""
        }
        text.split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    private fun List<Span>.text() = joinToString("") { it.text }

    private data class Style(
        val bold: Boolean = false, val italic: Boolean = false, val code: Boolean = false, val link: String? = null,
        val quote: Boolean = false, val heading: Boolean = false, val depth: Int = 0,
    )

    private class Builder {
        val blocks = mutableListOf<Block>()
        private var spans = mutableListOf<Span>()
        private var context = Style()
        private var marker: String? = null

        fun children(parent: Element, style: Style) = parent.childNodes().forEach { node(it, style) }

        private fun node(node: Node, style: Style) {
            if (node is TextNode) return text(node.wholeText, style)
            if (node !is Element) return
            when (val tag = node.normalName()) {
                in skipped -> Unit
                "br" -> spans += Span("\n")
                "hr" -> { flush(); blocks += Block.Rule }
                "img" -> image(node)
                "pre" -> {
                    flush()
                    node.wholeText().trim('\n').takeIf { it.isNotBlank() }?.let { blocks += Block.Code(it) }
                }
                "h1", "h2", "h3", "h4", "h5", "h6" -> section(node, style.copy(heading = true))
                "blockquote" -> section(node, style.copy(quote = true))
                "ul", "ol" -> {
                    flush()
                    var number = node.attr("start").toIntOrNull() ?: 1
                    node.children().forEach { item ->
                        marker = if (tag == "ol") "${number++}." else "•"
                        section(item, style.copy(depth = style.depth + 1))
                        marker = null
                    }
                }
                "b", "strong" -> children(node, style.copy(bold = true))
                "i", "em", "cite" -> children(node, style.copy(italic = true))
                "code", "kbd", "samp", "tt" -> children(node, style.copy(code = true))
                "a" -> {
                    val link = node.absUrl("href").takeIf { it.startsWith("http://") || it.startsWith("https://") }
                    children(node, style.copy(link = link ?: style.link))
                }
                "td", "th" -> { children(node, style); text(" ", style) }
                in containers -> section(node, style)
                else -> children(node, style)
            }
        }

        private fun section(element: Element, style: Style) {
            flush()
            context = style
            children(element, style)
            flush()
        }

        private fun text(raw: String, style: Style) {
            var text = raw.replace(Regex("[\\s\\u00a0]+"), " ")
            val previous = spans.lastOrNull()?.text
            if (previous == null || previous.endsWith(' ') || previous.endsWith('\n')) text = text.trimStart()
            if (text.isEmpty()) return
            if (spans.isEmpty()) context = style
            spans += Span(text, style.bold, style.italic, style.code, style.link)
        }

        private fun image(element: Element) {
            // Skip tracking pixels.
            if (element.attr("width") in setOf("0", "1") || element.attr("height") in setOf("0", "1")) return
            val url = element.absUrl("src").ifEmpty { element.absUrl("data-src") }
            if (!url.startsWith("http")) return
            flush()
            blocks += Block.Image(secure(url), element.attr("alt").trim())
        }

        fun flush() {
            while (spans.isNotEmpty() && spans.last().text.isBlank()) spans.removeAt(spans.lastIndex)
            if (spans.isEmpty()) return
            spans[spans.lastIndex] = spans.last().let { it.copy(text = it.text.trimEnd()) }
            val content = spans.toList()
            spans = mutableListOf()
            blocks += when {
                context.heading -> Block.Heading(content)
                context.depth > 0 -> Block.ListItem(marker.orEmpty(), context.depth, content).also { marker = "" }
                context.quote -> Block.Quote(content)
                else -> Block.Paragraph(content)
            }
        }
    }
}

internal val Block.spans: List<Span>
    get() = when (this) {
        is Block.Paragraph -> spans
        is Block.Heading -> spans
        is Block.Quote -> spans
        is Block.ListItem -> spans
        else -> emptyList()
    }

internal fun List<Block>.text() = flatMap { it.spans }.joinToString("") { it.text }.trim()

/** A leading heading that repeats the title is dropped. */
fun List<Block>.withoutTitle(title: String): List<Block> {
    val first = firstOrNull()
    val repeatsTitle = first is Block.Heading && listOf(first).text().equals(title.trim(), ignoreCase = true)
    return if (repeatsTitle) drop(1) else this
}

/** Words, a picture or code. Links alone are not content. */
fun List<Block>.hasContent() = any { block ->
    block is Block.Image || block is Block.Code || block.spans.any { it.link == null && it.text.any(Char::isLetterOrDigit) }
}

/**
 * What the reader draws for a parsed body, without a leading heading that repeats the title.
 * Link-only feeds, whose body is empty or nothing but links, give the excerpt instead, or nothing at all.
 */
fun readerBlocks(parsed: List<Block>, title: String, excerpt: String): List<Block> {
    val body = parsed.withoutTitle(title)
    return when {
        body.hasContent() -> body
        excerpt.isNotBlank() && excerpt.trim() != body.text() -> listOf(Block.Paragraph(listOf(Span(excerpt.trim()))))
        else -> emptyList()
    }
}
