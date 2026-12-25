package dev.trishtzy.rssreader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.data.Feed
import dev.trishtzy.rssreader.data.hostOf
import dev.trishtzy.rssreader.data.isInsecure

/** "7 feeds in 3 folders". Only folders that hold a feed count, to match the list below. */
fun sourcesSummary(feeds: Int, folders: Int) = when (feeds) {
    0 -> "No feeds yet"
    else -> "${grouped(feeds)} ${if (feeds == 1) "feed" else "feeds"} in $folders ${if (folders == 1) "folder" else "folders"}"
}

/** Why a folder can't take this name, or null when it can. Folders that differ only in case would read the same in the list. */
fun renameProblem(name: String, current: String, folders: List<String>): String? {
    val trimmed = name.trim()
    val other = folders.firstOrNull { it != current && it.equals(trimmed, ignoreCase = true) }
    return when {
        trimmed.isEmpty() || trimmed == current -> ""
        other != null -> "There's already a folder called $other."
        else -> null
    }
}

@Composable
fun SourcesScreen(vm: AppViewModel) = Column(Modifier.fillMaxSize()) {
    val library by vm.library.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val groups = remember(library.folders, library.feeds) {
        library.folders.map { folder -> folder to library.feeds.filter { it.folder == folder } }.filter { it.second.isNotEmpty() }
    }
    val unread = library.unread
    val refreshing by vm.repository.refreshing.collectAsStateWithLifecycle()
    val pickers = rememberOpmlPickers(vm)

    // Counting is only worth showing when there are enough feeds for a refresh to take a while.
    val summary = refreshing?.takeIf { it.total >= COUNT_FROM }?.let { "Refreshing ${grouped(it.done)} of ${grouped(it.total)} feeds" }
        ?: sourcesSummary(library.feeds.size, groups.size)
    ScreenHeader("Sources", summary, bottom = 12) {
        IconAction(Icons.Add, "Add a feed", Modifier.background(Palette.Ink, CircleShape), Palette.White, onClick = vm::showAddFeed)
        Box {
            var open by remember { mutableStateOf(false) }
            IconAction(Icons.More, "More options") { open = true }
            // Refreshing or exporting nothing would do nothing, so those wait for the first feed.
            Menu(
                open, { open = false },
                ("Refresh all" to { vm.refresh("All feeds refreshed") }).takeIf { library.feeds.isNotEmpty() },
                "Import from OPML" to pickers.import,
                ("Export to OPML" to pickers.export).takeIf { library.feeds.isNotEmpty() },
            )
        }
    }
    RefreshLine(vm)

    if (library.feeds.isEmpty()) {
        EmptyState("Follow your first site", "Add a blog or news site and its new posts will be waiting for you in Today.") {
            PillButton("Add a feed", height = 44, size = 14, onClick = vm::showAddFeed)
        }
    } else LazyColumn(Modifier.fillMaxSize()) {
        item("all") {
            SourceRow(Modifier.clickable { vm.showFolder(null) }) {
                Box(Modifier.size(32.dp).background(Palette.AccentSoft, RoundedCornerShape(8.dp)), Alignment.Center) {
                    Icon(Icons.Today, null, Modifier.size(18.dp), Palette.AccentText)
                }
                Text("All articles", Modifier.weight(1f), style = sans(16, 600))
                Text(
                    grouped(unread.values.sum()), Modifier.semantics { contentDescription = "${grouped(unread.values.sum())} unread" },
                    style = sans(14, 500, Palette.Strong),
                )
            }
            Hairline()
        }
        groups.forEach { (folder, feeds) ->
            item("folder:$folder") { FolderHeading(folder, library.folders, vm) }
            items(feeds, { it.id }) { FeedRow(it, unread[it.id] ?: 0, library.folders, vm) }
        }
    }
}

@Composable
private fun SourceRow(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 20.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically, content = content,
)

private enum class FolderStep { Menu, Rename }

@Composable
private fun FolderHeading(folder: String, folders: List<String>, vm: AppViewModel) = Box {
    var step by remember { mutableStateOf<FolderStep?>(null) }
    val close = { step = null }

    Text(
        folder.uppercase(),
        Modifier.fillMaxWidth()
            .combinedClickable(onClickLabel = "Folder options", onLongClickLabel = "Folder options", onLongClick = { step = FolderStep.Menu }) {
                step = FolderStep.Menu
            }
            .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 8.dp).semantics { heading() },
        style = sans(12, 600, Palette.Muted, 1.3, 0.06),
    )
    Menu(step == FolderStep.Menu, close, "Rename folder" to { step = FolderStep.Rename })
    if (step == FolderStep.Rename) {
        var name by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(folder, TextRange(0, folder.length))) }
        val problem = renameProblem(name.text, folder, folders)
        val focus = remember { FocusRequester() }
        val rename = { if (problem == null) { vm.renameFolder(folder, name.text.trim()); close() } }
        LaunchedEffect(Unit) { focus.requestFocus() }
        ReaderDialog("Rename folder", close, "Rename", enabled = problem == null, onConfirm = rename) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(
                    name, { name = it }, "Folder name", "Folder name",
                    KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    Modifier.focusRequester(focus), KeyboardActions { rename() },
                )
                if (!problem.isNullOrEmpty()) Text(problem, style = sans(13, color = Palette.AccentText, line = 1.3))
            }
        }
    }
}

private enum class FeedStep { Menu, Move, Unsubscribe, Insecure }

@Composable
private fun FeedRow(feed: Feed, unread: Int, folders: List<String>, vm: AppViewModel) = Box {
    var step by remember { mutableStateOf<FeedStep?>(null) }
    val close = { step = null }

    SourceRow(
        Modifier.combinedClickable(onLongClickLabel = "Feed options", onLongClick = { step = FeedStep.Menu }) { vm.showFeed(feed.id) },
    ) {
        FeedIcon(feed, 32)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(feed.title, style = sans(16, 500, line = 1.3), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (feed.failed) Text("Couldn't refresh", style = sans(13, color = Palette.AccentText, line = 1.3))
            else Text(
                hostOf(feed.siteUrl.ifEmpty { feed.url }).let { if (isInsecure(feed.url)) "$NOT_SECURE · $it" else it },
                style = sans(13, color = Palette.Muted, line = 1.3), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier.defaultMinSize(minWidth = 28.dp).height(24.dp)
                .background(if (unread > 0) Palette.AccentSoft else Palette.Track, CircleShape).padding(horizontal = 8.dp),
            Alignment.Center,
        ) {
            Text(
                grouped(unread), Modifier.semantics { contentDescription = "${grouped(unread)} unread" },
                style = sans(12, 600, if (unread > 0) Palette.AccentText else Palette.Muted, 1.0),
            )
        }
    }

    Menu(
        step == FeedStep.Menu, close,
        "Move to folder" to { step = FeedStep.Move },
        // A feed that fails may be on a site without HTTPS. Whether that is so is only known by trying again.
        ("Connect without encryption" to { step = FeedStep.Insecure }).takeIf { feed.failed && !isInsecure(feed.url) },
        "Unsubscribe" to { step = FeedStep.Unsubscribe },
    )
    if (step == FeedStep.Insecure) InsecureDialog(hostOf(feed.url), refused = false, close) { vm.connectInsecurely(feed); close() }
    if (step == FeedStep.Move) ReaderDialog("Move to folder", onDismiss = close) {
        Column(Modifier.selectableGroup()) {
            folders.forEach { folder ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(folder == feed.folder, role = Role.RadioButton) {
                        vm.moveFeed(feed.id, folder)
                        close()
                    },
                    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioRing(folder == feed.folder)
                    Text(folder, style = sans(16))
                }
            }
        }
    }
    if (step == FeedStep.Unsubscribe) ReaderDialog(
        "Unsubscribe from ${feed.title}?", onDismiss = close, confirm = "Unsubscribe", onConfirm = { vm.unsubscribe(feed); close() },
    ) {
        Text("This deletes its articles from this device. Articles you saved are kept.", style = sans(14, color = Palette.Strong, line = 1.45))
    }
}

internal const val NOT_SECURE = "Not secure"

/** Asks before anything is fetched without encryption. [refused] says whether the site is known to have turned a secure connection down. */
@Composable
internal fun InsecureDialog(host: String, refused: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) = ReaderDialog(
    "Connect without encryption?", onDismiss, confirm = "Connect anyway", onConfirm = onConfirm,
) {
    Text(
        if (refused) "$host doesn't offer a secure connection. Anyone on the same network could see or change what you read from it."
        else "$host may not offer a secure connection. If it doesn't, anyone on the same network could see or change what you read from it.",
        style = sans(14, color = Palette.Strong, line = 1.45),
    )
}

/** A dropdown of plain actions. Null entries are left out. */
@Composable
internal fun Menu(open: Boolean, close: () -> Unit, vararg actions: Pair<String, () -> Unit>?) =
    DropdownMenu(open, close, containerColor = Palette.White) {
        actions.filterNotNull().forEach { (label, action) ->
            DropdownMenuItem({ Text(label, style = sans(16)) }, { close(); action() })
        }
    }

/** A dialog in the design's type and colours. Without [confirm] it only offers Cancel. */
@Composable
internal fun ReaderDialog(
    title: String, onDismiss: () -> Unit, confirm: String? = null, enabled: Boolean = true, onConfirm: () -> Unit = {},
    content: @Composable () -> Unit,
) = AlertDialog(
    onDismiss,
    confirmButton = {
        if (confirm != null) TextButton(onConfirm, enabled = enabled) {
            Text(confirm, style = sans(14, 600, if (enabled) Palette.AccentText else Palette.Faint))
        }
    },
    dismissButton = { TextButton(onDismiss) { Text("Cancel", style = sans(14, 600, Palette.Strong)) } },
    title = { Text(title, style = sans(20, 600, line = 1.3)) },
    text = content, containerColor = Palette.White,
)

private const val COUNT_FROM = 20

/** The line under a header: a hairline, or a moving one for as long as feeds are being refreshed. */
@Composable
fun RefreshLine(vm: AppViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    if (ui.refreshing) {
        LinearProgressIndicator(
            Modifier.fillMaxWidth().height(1.dp).semantics { contentDescription = "Refreshing" },
            color = Palette.Accent, trackColor = Palette.Line,
        )
    } else Hairline()
}
