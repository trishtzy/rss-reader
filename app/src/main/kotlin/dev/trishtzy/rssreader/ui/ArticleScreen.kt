package dev.trishtzy.rssreader.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.ReaderPreferences
import dev.trishtzy.rssreader.TextSize
import dev.trishtzy.rssreader.data.Article
import dev.trishtzy.rssreader.data.ArticleBody
import dev.trishtzy.rssreader.data.Block
import dev.trishtzy.rssreader.data.Feed
import dev.trishtzy.rssreader.data.Span
import dev.trishtzy.rssreader.data.readerBlocks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ArticleScreen(vm: AppViewModel, articleId: Long) {
    val library by vm.library.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    // The article and where Next leads are read again after every change, such as saving it.
    // Until the next article has been read, the one before it stays, so nothing flashes empty in between.
    var opened by remember { mutableStateOf<Pair<Article, Long?>?>(null) }
    LaunchedEffect(articleId, ui.queue, ui.queueFrom) {
        vm.library.collect {
            if (!it.loaded) return@collect
            val article = vm.repository.article(articleId)
            // Its feed was removed, a refresh dropped it, or it was only kept while saved.
            if (article == null) vm.closeOverlay() else opened = article to vm.repository.next(ui.queue, articleId, ui.queueFrom)
        }
    }
    val (article, next) = opened ?: return
    val feed = library.everyFeed.firstOrNull { it.id == article.feedId }
    // A new key per article, so Next article starts at the top with nothing left over.
    key(article.id) { Reader(vm, article, feed, next) }
}

@Composable
private fun Reader(vm: AppViewModel, article: Article, feed: Feed?, next: Long?) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val textSize by vm.preferences.textSize.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    // Saving may swap in a fuller copy and store the pictures, so the body is read again when that changes.
    val body by produceState<Pair<List<Block>, List<Span>>?>(null, article.saved, article.fullCopy) {
        value = withContext(Dispatchers.Default) {
            val parsed = ArticleBody.parse(vm.repository.html(article.id), article.link.ifEmpty { feed?.siteUrl.orEmpty() })
                .map { block -> if (block is Block.Image) block.copy(url = vm.repository.savedImage(article.id, block.url) ?: block.url) else block }
            readerBlocks(parsed, article.title, article.excerpt) to readerLinks(parsed, article.title, article.link)
        }
    }
    val blocks = body?.first
    val links = body?.second.orEmpty()
    val open = { url: String -> if (!context.openInBrowser(url)) vm.showMessage("Couldn't open this link") }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.Back, "Back", onClick = vm::closeOverlay)
            Spacer(Modifier.weight(1f))
            TextSizeMenu(vm.preferences, textSize)
            if (article.saved) IconAction(Icons.SavedFilled, "Remove from saved", tint = Palette.Accent) { vm.setSaved(article, false) }
            else IconAction(Icons.Saved, "Save for later") { vm.setSaved(article, true) }
            IconAction(Icons.Share, "Share") { context.share(article) }
        }
        Progress(scroll, loaded = blocks != null)
        Column(
            Modifier.weight(1f).testTag("article_scroll").verticalScroll(scroll).padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (feed != null) {
                    FeedIcon(feed)
                    Text(feed.title, Modifier.weight(1f, fill = false), style = sans(13, 500, Palette.Strong, 1.3), maxLines = 1)
                }
                // A link-only article has nothing to time.
                blocks?.takeIf { it.isNotEmpty() }?.let {
                    if (feed != null) Text("·", Modifier.clearAndSetSemantics {}, style = sans(13, color = Palette.Muted, line = 1.3))
                    Text("${readMinutes(ArticleBody.words(it))} min read", style = sans(13, color = Palette.Muted, line = 1.3), maxLines = 1)
                }
            }
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(article.title, Modifier.semantics { heading() }, style = serif(32, 600, line = 1.15, spacing = -0.01))
                    Text(byline(article.author, article.publishedAt), style = sans(14, color = Palette.Muted))
                    if (article.fullCopy) Text("Full article saved on this device", style = sans(13, color = Palette.Muted, line = 1.3))
                    Hairline()
                    blocks?.let {
                        if (it.isEmpty()) Text("This feed only includes a link to the article.", style = sans(15, color = Palette.Muted, line = 1.5))
                        else ArticleBlocks(it, textSize.body, open)
                    }
                }
            }
            if (blocks != null && (isWebLink(article.link) || links.isNotEmpty() || article.archiveUrl != null)) Column {
                when {
                    !isWebLink(article.link) -> Unit
                    // With nothing to read here, the browser is the main action.
                    blocks.isEmpty() -> PillButton("Open in browser", height = 44, size = 14, icon = Icons.OpenExternal) { open(article.link) }
                    else -> TextLink("Open in browser") { open(article.link) }
                }
                // What a link-only feed sent instead of a body, such as the discussion on Hacker News.
                links.forEach { link -> TextLink(link.text) { open(link.link.orEmpty()) } }
                article.archiveUrl?.let { TextLink("View on archive.org") { open(it) } }
            }
        }
        Column(Modifier.background(Palette.Bar)) {
            Hairline()
            Row(
                Modifier.windowInsetsPadding(WindowInsets.navigationBars).fillMaxWidth().height(63.dp).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.height(44.dp).clip(CircleShape).clickable(role = Role.Button) { vm.markUnreadAndClose(article.id) }
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Unread, null, Modifier.size(18.dp), Palette.Strong)
                    Text("Mark unread", style = sans(14, 500, Palette.Strong))
                }
                if (next != null) PillButton("Next article", height = 44, size = 14, icon = Icons.Forward) { vm.openArticle(next, ui.queue, ui.queueFrom) }
            }
        }
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit) = Row(
    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onClick),
    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Text(text, Modifier.weight(1f, fill = false), style = sans(15, 500, Palette.AccentText), maxLines = 2, overflow = TextOverflow.Ellipsis)
    Icon(Icons.OpenExternal, null, Modifier.size(16.dp), Palette.AccentText)
}

/** The 2dp line under the top bar. Full when the whole article fits on screen. */
@Composable
private fun Progress(scroll: ScrollState, loaded: Boolean) {
    val fraction = when {
        !loaded || scroll.maxValue == Int.MAX_VALUE -> 0f
        scroll.maxValue == 0 -> 1f
        else -> scroll.value.toFloat() / scroll.maxValue
    }
    Box(
        Modifier.fillMaxWidth().height(2.dp).background(Palette.Track).testTag("reading_progress")
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
    ) { Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(Palette.Accent)) }
}

@Composable
private fun TextSizeMenu(preferences: ReaderPreferences, current: TextSize) = Box {
    var open by remember { mutableStateOf(false) }
    IconButton({ open = true }, Modifier.size(44.dp).semantics { contentDescription = "Text size" }) {
        Text("Aa", Modifier.clearAndSetSemantics {}, style = serif(18, 500, Palette.Strong, 1.0))
    }
    DropdownMenu(open, { open = false }, containerColor = Palette.White) {
        TextSize.entries.forEach { size ->
            val chosen = size == current
            DropdownMenuItem(
                text = { Text(size.label, style = sans(15, if (chosen) 600 else 400, if (chosen) Palette.AccentText else Palette.Ink)) },
                onClick = { preferences.setTextSize(size); open = false },
                modifier = Modifier.semantics { selected = chosen },
            )
        }
    }
}

internal fun Context.share(article: Article) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, article.title)
        .putExtra(Intent.EXTRA_TEXT, listOf(article.title, article.link).filter { it.isNotEmpty() }.joinToString("\n"))
    startActivity(Intent.createChooser(send, null))
}

/** Opens only web links. Returns false when the link is something else or no app can show it. */
internal fun Context.openInBrowser(url: String): Boolean = isWebLink(url) && try {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    true
} catch (_: ActivityNotFoundException) {
    false
}
