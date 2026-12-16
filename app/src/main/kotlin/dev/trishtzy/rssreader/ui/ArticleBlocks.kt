package dev.trishtzy.rssreader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import dev.trishtzy.rssreader.data.Block
import dev.trishtzy.rssreader.data.Span
import dev.trishtzy.rssreader.data.bare
import dev.trishtzy.rssreader.data.longDate
import java.time.ZoneId

/** At 220 words a minute, and never less than one. */
fun readMinutes(words: Int): Int = maxOf(1, (words + 219) / 220)

/** "Author · 16 Dec 2026", or only the date when the feed names no author. */
fun byline(author: String, publishedAt: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    listOf(author.trim(), longDate(publishedAt, zone)).filter { it.isNotEmpty() }.joinToString(" · ")

fun isWebLink(url: String): Boolean =
    url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

private val Block.spans: List<Span>
    get() = when (this) {
        is Block.Paragraph -> spans
        is Block.Heading -> spans
        is Block.Quote -> spans
        is Block.ListItem -> spans
        else -> emptyList()
    }

private fun List<Block>.text() = flatMap { it.spans }.joinToString("") { it.text }.trim()

/**
 * What the reader draws for a parsed body. A leading heading that repeats the title is dropped.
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

/**
 * The links of a link-only body, such as the Comments link of Hacker News, which the reader offers under
 * Open in browser. Each address is listed once, and one that repeats the article's own [link] is left out.
 */
fun readerLinks(parsed: List<Block>, title: String, link: String): List<Span> {
    val body = parsed.withoutTitle(title)
    if (body.hasContent()) return emptyList()
    return body.flatMap { it.spans }.filter { it.link != null && it.text.isNotBlank() && bare(it.link) != bare(link) }
        .distinctBy { bare(it.link.orEmpty()) }.map { Span(it.text.trim(), link = it.link) }
}

private fun List<Block>.withoutTitle(title: String): List<Block> {
    val first = firstOrNull()
    val repeatsTitle = first is Block.Heading && listOf(first).text().equals(title.trim(), ignoreCase = true)
    return if (repeatsTitle) drop(1) else this
}

/** Words, a picture or code. Links alone are not content. */
private fun List<Block>.hasContent() = any { block ->
    block is Block.Image || block is Block.Code || block.spans.any { it.link == null && it.text.any(Char::isLetterOrDigit) }
}

/** Draws body blocks in the design's reading type. [size] is the paragraph size in sp. */
@Composable
fun ArticleBlocks(blocks: List<Block>, size: Int, onLink: (String) -> Unit) = Column {
    val body = serif(size, color = Palette.Body)
    blocks.forEachIndexed { index, block ->
        // Items of one list sit closer together than separate blocks.
        if (index > 0) Spacer(Modifier.height(if (block is Block.ListItem && blocks[index - 1] is Block.ListItem) 8.dp else 18.dp))
        when (block) {
            is Block.Paragraph -> Text(block.spans.styled(onLink), style = body)
            is Block.Heading -> Text(
                block.spans.styled(onLink), Modifier.padding(top = 6.dp).semantics { heading() },
                style = serif(size + 5, 600, line = 1.25),
            )
            is Block.Quote -> Text(
                block.spans.styled(onLink),
                Modifier.drawBehind { drawRect(Palette.ChipLine, size = Size(3.dp.toPx(), this.size.height)) }
                    .padding(start = 16.dp),
                style = body.copy(color = Palette.Strong, fontStyle = FontStyle.Italic),
            )
            is Block.ListItem -> Row(Modifier.padding(start = (20 * (block.depth - 1)).dp)) {
                Text(block.marker, Modifier.widthIn(min = 28.dp).padding(end = 6.dp), style = body.copy(color = Palette.Muted))
                Text(block.spans.styled(onLink), Modifier.weight(1f), style = body)
            }
            is Block.Code -> Text(
                block.text,
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Palette.Bar)
                    .border(1.dp, Palette.Line, RoundedCornerShape(8.dp))
                    .horizontalScroll(rememberScrollState()).padding(14.dp),
                style = TextStyle(
                    fontFamily = FontFamily.Monospace, fontSize = (size - 5).sp, lineHeight = 1.5.em, color = Palette.Body,
                ),
                softWrap = false,
            )
            is Block.Image -> {
                var failed by remember(block.url) { mutableStateOf(false) }
                // Small pictures such as emoji keep their own size instead of filling the column.
                var small by remember(block.url) { mutableStateOf<Int?>(null) }
                if (!failed) AsyncImage(
                    block.url, block.description.ifEmpty { null },
                    (small?.let { Modifier.width(it.dp) } ?: Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)))
                        .testTag("article_image"),
                    contentScale = ContentScale.FillWidth, onError = { failed = true },
                    onSuccess = { small = it.result.image.width.takeIf { width -> width < 160 } },
                )
            }
            Block.Rule -> Hairline()
        }
    }
}

private val linkStyle = TextLinkStyles(SpanStyle(color = Palette.AccentText, textDecoration = TextDecoration.Underline))

private fun List<Span>.styled(onLink: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    for (span in this@styled) {
        val style = SpanStyle(
            fontWeight = if (span.bold) FontWeight(600) else null,
            fontStyle = if (span.italic) FontStyle.Italic else null,
            fontFamily = if (span.code) FontFamily.Monospace else null,
            fontSize = if (span.code) 0.85.em else androidx.compose.ui.unit.TextUnit.Unspecified,
            background = if (span.code) Palette.Track else androidx.compose.ui.graphics.Color.Unspecified,
        )
        withStyle(style) {
            val link = span.link
            if (link == null) append(span.text)
            else withLink(LinkAnnotation.Url(link, linkStyle) { onLink(link) }) { append(span.text) }
        }
    }
}
