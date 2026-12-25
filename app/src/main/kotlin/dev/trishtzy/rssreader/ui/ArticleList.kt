package dev.trishtzy.rssreader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.data.Article
import dev.trishtzy.rssreader.data.Feed
import dev.trishtzy.rssreader.data.Library
import dev.trishtzy.rssreader.data.Selection
import dev.trishtzy.rssreader.data.hostOf
import dev.trishtzy.rssreader.data.relativeTime
import java.util.Locale

/** The folders that contain feeds, in their stored order, each with its unread count. */
fun Library.folderChips(): List<Pair<String, Int>> = folders.filter { folder -> feeds.any { it.folder == folder } }
    .map { folder -> folder to unread(Selection.Folder(folder)) }

/** The articles of one list, read a page at a time. */
class Listing(
    val selection: Selection,
    /** Null until the first page has been read, so nothing is called empty too early. */
    val articles: List<Article>?,
    /** Whether there may be more than [articles]. */
    val more: Boolean,
    val loadMore: () -> Unit,
)

/**
 * Reads [selection] again whenever the library changes, and further back when [Listing.loadMore] is called.
 * One read finishes before the next starts, so a refresh that changes the library often never starves the list.
 */
@Composable
fun rememberListing(vm: AppViewModel, selection: Selection): Listing {
    // Kept while an article is open, so coming back deep in a list finds the same rows to return to.
    var limit by rememberSaveable(selection) { mutableIntStateOf(PAGE) }
    var read by remember { mutableStateOf<Triple<Selection, Int, List<Article>>?>(null) }
    LaunchedEffect(selection, limit) {
        vm.library.collect { if (it.loaded) read = Triple(selection, limit, vm.repository.articles(selection, limit)) }
    }
    // Another list's articles are never shown under this one's name.
    val current = read?.takeIf { it.first == selection }
    return Listing(selection, current?.third, current != null && current.third.size >= current.second) {
        if (current != null && current.second == limit) limit += PAGE
    }
}

private const val PAGE = 200

/** A count as people write it: 12,480 rather than 12480. */
fun grouped(count: Int): String = String.format(Locale.getDefault(), "%,d", count)

/** "No saved articles", "1 article marked as read", "3 unread". */
fun countLabel(count: Int, none: String, one: String, many: String = one) = when (count) {
    0 -> none
    1 -> "1 $one"
    else -> "${grouped(count)} $many"
}

/**
 * The article rows shared by Today and Saved, with pull to refresh.
 * [empty] is shown instead of the rows, [footer] after them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleList(
    vm: AppViewModel, listing: Listing, footer: String? = null, state: LazyListState = rememberLazyListState(),
    empty: @Composable () -> Unit,
) {
    val articles = listing.articles.orEmpty()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val feeds = remember(library.feeds, library.keptFeeds) { library.everyFeed.associateBy { it.id } }
    val now = remember(articles) { System.currentTimeMillis() }

    // Rows are keyed, so the list holds its place when a refresh brings articles in above. Someone at the
    // very top is waiting for exactly those, so there the list follows them instead.
    val newest = articles.firstOrNull()?.id
    val shown = remember { longArrayOf(newest ?: -1) }
    if (shown[0] != (newest ?: -1)) {
        shown[0] = newest ?: -1
        if (state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0) state.requestScrollToItem(0)
    }
    val nearEnd by remember(articles.size) {
        derivedStateOf { (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= articles.size - 30 }
    }
    if (listing.more && nearEnd) LaunchedEffect(articles.size) { listing.loadMore() }
    val list = @Composable {
        LazyColumn(Modifier.fillMaxSize().testTag("articles"), state) {
            if (listing.articles?.isEmpty() == true) item { empty() }
            items(articles, { it.id }) { article ->
                ArticleRow(vm, article, feeds[article.feedId], now) { vm.openArticle(article.id, articles.map { it.id }, listing.selection) }
                Hairline()
            }
            if (footer != null && articles.isNotEmpty() && !listing.more) item {
                Text(
                    footer, Modifier.fillMaxWidth().padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 32.dp),
                    style = sans(13, color = Palette.Faint).copy(textAlign = TextAlign.Center),
                )
            }
        }
    }
    // Refreshing does nothing without feeds, which would leave the indicator hanging.
    if (library.feeds.isEmpty()) list() else PullToRefreshBox(ui.refreshingShown, { vm.refresh() }, Modifier.fillMaxSize()) { list() }
}

/**
 * One article as Today, Saved and search list it. [onOpen] shows it in the reader.
 * An article that is only a link has nothing to show there, so it gets a row that opens the link itself.
 */
@Composable
fun ArticleRow(vm: AppViewModel, article: Article, feed: Feed?, now: Long, onOpen: () -> Unit) =
    if (article.linkOnly) LinkRow(vm, article, feed, now, onOpen) else TextRow(article, feed, now, onOpen)

@Composable
private fun UnreadDot() = Box(
    Modifier.size(8.dp).background(Palette.Accent, CircleShape).semantics { contentDescription = "Unread" },
)

/**
 * A link with its site, where it is discussed, and the actions the reader would otherwise offer.
 * Once saved with a copy of the page there is something to read, so that opens in the reader.
 */
@Composable
private fun LinkRow(vm: AppViewModel, article: Article, feed: Feed?, now: Long, onOpen: () -> Unit) {
    val context = LocalContext.current
    val browse = { url: String -> if (!context.openInBrowser(url)) vm.showMessage("Couldn't open this link") }
    val open = {
        if (article.fullCopy) onOpen() else {
            vm.setRead(listOf(article.id), true)
            browse(article.link)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().clickable(onClickLabel = if (article.fullCopy) null else "open in browser", onClick = open)
                .padding(start = 20.dp, top = 16.dp, end = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FeedIcon(feed?.title.orEmpty(), feed?.tint ?: 0)
                Text(
                    hostOf(article.link).uppercase(), Modifier.weight(1f), style = sans(12, 600, Palette.Muted, 1.3, 0.06),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (!article.read) UnreadDot()
            }
            Text(
                article.title,
                style = serif(20, if (article.read) 400 else 600, if (article.read) Palette.Muted else Palette.Ink, 1.28),
            )
            Text(
                listOf(feed?.title.orEmpty(), relativeTime(article.publishedAt, now)).filter { it.isNotEmpty() }.joinToString(" · "),
                style = sans(13, color = Palette.Muted, line = 1.3), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        // The 44dp buttons end 9dp from the edge, so their 22dp icons line up with the text above.
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 9.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            article.commentsUrl?.let { comments ->
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(onClickLabel = "open in browser", role = Role.Button) { browse(comments) },
                    contentAlignment = Alignment.CenterStart,
                ) { Text("Comments", style = sans(14, 500, Palette.AccentText)) }
            }
            Spacer(Modifier.weight(1f).height(44.dp))
            if (article.saved) IconAction(Icons.SavedFilled, "Remove from saved", tint = Palette.Accent) { vm.setSaved(article, false) }
            else IconAction(Icons.Saved, "Save for later") { vm.setSaved(article, true) }
            Box {
                var menu by remember { mutableStateOf(false) }
                IconAction(Icons.More, "More options") { menu = true }
                Menu(
                    menu, { menu = false },
                    (if (article.read) "Mark as unread" else "Mark as read") to { vm.setRead(listOf(article.id), !article.read) },
                    "Share" to { context.share(article) },
                )
            }
        }
    }
}

@Composable
private fun TextRow(article: Article, feed: Feed?, now: Long, onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 18.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    val meta = sans(13, color = Palette.Muted, line = 1.3)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FeedIcon(feed?.title.orEmpty(), feed?.tint ?: 0)
        // The source gives way first, so a long name never pushes out the time or the dot.
        Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text(
                feed?.title.orEmpty(), Modifier.weight(1f, fill = false), style = sans(13, 500, Palette.Strong, 1.3),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text("·", Modifier.clearAndSetSemantics {}, style = meta)
            Text(relativeTime(article.publishedAt, now), style = meta, maxLines = 1)
        }
        if (!article.read) UnreadDot()
    }
    Text(
        article.title,
        style = serif(20, if (article.read) 400 else 600, if (article.read) Palette.Muted else Palette.Ink, 1.28),
    )
    if (article.excerpt.isNotBlank()) Text(
        article.excerpt, style = sans(14, color = Palette.Muted, line = 1.45), maxLines = 2, overflow = TextOverflow.Ellipsis,
    )
}
