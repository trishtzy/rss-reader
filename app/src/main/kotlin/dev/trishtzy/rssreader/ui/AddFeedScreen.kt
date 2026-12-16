package dev.trishtzy.rssreader.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.trishtzy.rssreader.AddFeedViewModel
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.Lookup
import dev.trishtzy.rssreader.data.FeedCandidate
import dev.trishtzy.rssreader.data.cadence
import dev.trishtzy.rssreader.foundHeading

@Composable
fun AddFeedScreen(vm: AppViewModel) {
    val model = viewModel { AddFeedViewModel(vm.repository::discover, vm.repository::subscribe) }
    // The model outlives the screen, so each opening starts clean. A rotation restores this value instead of running it.
    rememberSaveable { model.reset(); true }
    val library by vm.library.collectAsStateWithLifecycle()
    val state = model.state
    val folders = library.folders + state.newFolders
    val folder = state.folder ?: folders.firstOrNull()
    // The colour the feed will get once subscribed.
    val tint = (library.feeds.maxOfOrNull { it.id } ?: 0).toInt()
    var naming by rememberSaveable { mutableStateOf(false) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.importOpml(it) } }

    // The bottom bar is hidden here, so this screen keeps clear of the system bar and the keyboard itself.
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.padding(start = 6.dp, top = 8.dp, end = 20.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.Close, "Close", onClick = vm::closeOverlay)
            Text("Add a feed", Modifier.semantics { heading() }, style = sans(20, 600, line = 1.3))
        }

        BoxWithConstraints(Modifier.weight(1f)) {
            Column(
                // At least as tall as the space, so the import button rests at the bottom until the content outgrows it.
                Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Website or feed URL", style = sans(14, 500, Palette.Strong))
                    Field(
                        state.text, model::setText, "Website or feed URL", "example.com",
                        KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, KeyboardType.Uri, ImeAction.Done),
                    )
                    Text("Paste any website. We'll find its feed for you.", style = sans(13, color = Palette.Muted))
                }

                when (val lookup = state.lookup) {
                    Lookup.Idle -> Unit
                    Lookup.Searching -> Text(
                        "Looking for feeds…", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = sans(14, color = Palette.Muted),
                    )
                    is Lookup.Failed -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(lookup.message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = sans(14, 500, Palette.Strong))
                        PillButton("Try again", height = 44, size = 14, onClick = model::retry)
                    }
                    is Lookup.Found -> Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            foundHeading(lookup.feeds.size), Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
                            style = sans(14, 500, Palette.Strong, 1.3),
                        )
                        lookup.feeds.forEachIndexed { index, candidate ->
                            ResultCard(candidate, index == state.selected, tint) { model.select(index) }
                        }
                        state.notice?.let {
                            Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = sans(13, 500, Palette.AccentText))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add to folder", Modifier.semantics { heading() }, style = sans(14, 500, Palette.Strong, 1.3))
                    FlowRow(
                        Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        folders.forEach { name -> FolderChip(name, name == folder) { model.pickFolder(name) } }
                        Row(
                            Modifier.height(36.dp).clip(CircleShape).dashedOutline().clickable(role = Role.Button) { naming = true }
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Add, null, Modifier.size(16.dp), Palette.Strong)
                            Text("New folder", style = sans(14, 500, Palette.Strong))
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Row(
                    Modifier.align(Alignment.CenterHorizontally).heightIn(min = 44.dp).clip(CircleShape)
                        // Any file may be picked: an .opml file rarely reports a type of its own.
                        .clickable(role = Role.Button) { importer.launch(arrayOf("*/*")) }.padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Import, null, Modifier.size(18.dp), Palette.Strong)
                    Text("Import from an OPML file", style = sans(14, 500, Palette.Strong))
                }
            }
        }

        Hairline()
        PillButton(
            if (folder == null) "Subscribe" else "Subscribe to $folder",
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            enabled = folder != null && state.candidate != null && !state.subscribing,
        ) {
            model.subscribe(folder.orEmpty()) { title ->
                vm.closeOverlay()
                vm.showMessage("Subscribed to $title")
            }
        }
    }

    if (naming) {
        var name by rememberSaveable { mutableStateOf("") }
        val focus = remember { FocusRequester() }
        val add = { if (model.addFolder(name, library.folders)) naming = false }
        LaunchedEffect(Unit) { focus.requestFocus() }
        ReaderDialog("New folder", { naming = false }, "Add", enabled = name.isNotBlank(), onConfirm = add) {
            Field(
                name, { name = it }, "Folder name", "Folder name",
                KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                Modifier.focusRequester(focus), KeyboardActions { add() },
            )
        }
    }
}

@Composable
private fun ResultCard(candidate: FeedCandidate, selected: Boolean, tint: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    // As in CSS, the border takes its own room, so a selected card's content sits 1dp further in.
    val border = if (selected) 2.dp else 1.dp
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (selected) Palette.Selected else Palette.White)
            .border(border, if (selected) Palette.Ink else Palette.ChipLine, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 72.dp).padding(horizontal = 16.dp + border, vertical = 12.dp + border),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        FeedIcon(candidate.feed.title, tint, 32)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(candidate.feed.title, style = sans(16, 500, line = 1.3))
            Text(cadence(candidate.feed), style = sans(13, color = Palette.Muted, line = 1.3))
        }
        RadioRing(selected)
    }
}

@Composable
internal fun RadioRing(selected: Boolean) = Box(
    Modifier.size(22.dp).border(2.dp, if (selected) Palette.Ink else Palette.Ring, CircleShape), Alignment.Center,
) {
    if (selected) Box(Modifier.size(10.dp).background(Palette.Ink, CircleShape))
}

/** The design's one-line text field. [label] is what screen readers call it. */
@Composable
private fun Field(
    value: String, onChange: (String) -> Unit, label: String, placeholder: String, options: KeyboardOptions,
    modifier: Modifier = Modifier, actions: KeyboardActions = KeyboardActions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().height(52.dp).onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        textStyle = sans(16), singleLine = true, keyboardOptions = options, keyboardActions = actions,
        cursorBrush = SolidColor(Palette.Accent),
    ) { text ->
        Box(
            Modifier.fillMaxSize()
                .border(if (focused) 2.dp else 1.dp, if (focused) Palette.Accent else Palette.FieldLine, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp),
            Alignment.CenterStart,
        ) {
            if (value.isEmpty()) Text(placeholder, style = sans(16, color = Palette.Faint))
            text()
        }
    }
}

private fun Modifier.dashedOutline() = drawBehind {
    val line = 1.dp.toPx()
    inset(line / 2) {
        drawRoundRect(
            Palette.FieldLine, cornerRadius = CornerRadius(size.height / 2),
            style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
        )
    }
}
