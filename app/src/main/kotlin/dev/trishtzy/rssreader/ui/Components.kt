package dev.trishtzy.rssreader.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.data.Feed

@Composable
fun Hairline(modifier: Modifier = Modifier) = HorizontalDivider(modifier, 1.dp, Palette.Line)

/** Large title and subtitle with actions on the right, as on Today and Sources. */
@Composable
fun ScreenHeader(title: String, subtitle: String, bottom: Int = 4, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = bottom.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title, Modifier.semantics { heading() }, style = sans(26, 600, line = 1.2, spacing = -0.01),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, style = sans(14, color = Palette.Muted))
        }
        actions()
    }
}

@Composable
fun IconAction(
    icon: ImageVector, label: String, modifier: Modifier = Modifier, tint: Color = Palette.Strong, enabled: Boolean = true,
    onClick: () -> Unit,
) = IconButton(onClick, modifier.size(44.dp), enabled = enabled) {
    Icon(icon, label, Modifier.size(22.dp), tint = if (enabled) tint else Palette.ChipLine)
}

/** The coloured initial that stands for a feed. 20dp in article rows, 32dp in Sources. */
@Composable
fun FeedIcon(title: String, tint: Int, size: Int = 20) = Box(
    Modifier.size(size.dp).clip(RoundedCornerShape(if (size > 24) 8.dp else 5.dp)).background(Palette.tint(tint)),
    contentAlignment = Alignment.Center,
) {
    val initial = title.removePrefix("The ").firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"
    Text(initial, Modifier.clearAndSetSemantics {}, style = sans(if (size > 24) 14 else 11, 600, Palette.White, 1.0))
}

@Composable
fun FeedIcon(feed: Feed, size: Int = 20) = FeedIcon(feed.title, feed.tint, size)

/** A folder chip: filled when selected, with an optional count. */
@Composable
fun FolderChip(label: String, selected: Boolean, modifier: Modifier = Modifier, count: Int = 0, onClick: () -> Unit) = Surface(
    selected = selected, onClick = onClick, modifier = modifier.height(36.dp), shape = CircleShape,
    color = if (selected) Palette.Ink else Palette.White,
    border = BorderStroke(1.dp, if (selected) Palette.Ink else Palette.ChipLine),
) {
    Row(
        Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = sans(14, 500, if (selected) Palette.White else Palette.Strong), maxLines = 1)
        if (count > 0) Text(grouped(count), style = sans(12, 500, if (selected) Palette.ChipCount else Palette.Faint))
    }
}

/** The filled black pill button. */
@Composable
fun PillButton(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true, height: Int = 52, size: Int = 16,
    icon: ImageVector? = null, onClick: () -> Unit,
) = Button(
    onClick, modifier.height(height.dp), enabled = enabled, shape = CircleShape,
    colors = ButtonDefaults.buttonColors(
        containerColor = Palette.Ink, contentColor = Palette.White,
        disabledContainerColor = Palette.Track, disabledContentColor = Palette.Muted,
    ),
    contentPadding = PaddingValues(horizontal = 18.dp),
) {
    Text(text, style = sans(size, 600, Color.Unspecified), maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (icon != null) {
        Spacer(Modifier.size(6.dp))
        Icon(icon, null, Modifier.size(18.dp))
    }
}

/** Centred title, explanation and optional action, for screens with nothing to list. */
@Composable
fun EmptyState(title: String, text: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) = Column(
    modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 72.dp),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
) {
    Text(title, style = serif(24, 600, line = 1.25).copy(textAlign = TextAlign.Center))
    Text(text, style = sans(14, color = Palette.Muted, line = 1.45).copy(textAlign = TextAlign.Center))
    Spacer(Modifier.height(6.dp))
    action()
}

/** The system file pickers for OPML, shared by every screen that offers them. Each ends in the view model. */
class OpmlPickers(val import: () -> Unit, val export: () -> Unit)

@Composable
fun rememberOpmlPickers(vm: AppViewModel): OpmlPickers {
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.importOpml(it) } }
    // Android has no type for .opml. With any other type, a second export is named "feeds.opml (1)" and loses its extension.
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let { vm.exportOpml(it) }
    }
    // Any file may be picked: an .opml file rarely reports a type of its own.
    return remember(importer, exporter) { OpmlPickers({ importer.launch(arrayOf("*/*")) }, { exporter.launch("feeds.opml") }) }
}

/**
 * The design's one-line text field. [label] is what screen readers call it.
 * [trailing] is a 44dp button at its right end, such as one that clears it.
 */
@Composable
fun Field(
    value: String, onChange: (String) -> Unit, label: String, placeholder: String, options: KeyboardOptions,
    modifier: Modifier = Modifier, actions: KeyboardActions = KeyboardActions.Default, trailing: (@Composable () -> Unit)? = null,
    visual: VisualTransformation = VisualTransformation.None,
) {
    var held by remember { mutableStateOf(TextFieldValue(value)) }
    val shown = if (held.text == value) held else held.copy(text = value)
    Field(shown, { held = it; if (it.text != value) onChange(it.text) }, label, placeholder, options, modifier, actions, trailing, visual)
}

/** The same field for a caller that sets the selection, such as one that opens with its text selected. */
@Composable
fun Field(
    value: TextFieldValue, onChange: (TextFieldValue) -> Unit, label: String, placeholder: String, options: KeyboardOptions,
    modifier: Modifier = Modifier, actions: KeyboardActions = KeyboardActions.Default, trailing: (@Composable () -> Unit)? = null,
    visual: VisualTransformation = VisualTransformation.None,
) {
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().height(52.dp).onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        textStyle = sans(16), singleLine = true, keyboardOptions = options, keyboardActions = actions,
        cursorBrush = SolidColor(Palette.Accent), visualTransformation = visual,
    ) { text ->
        Row(
            Modifier.fillMaxSize()
                .border(if (focused) 2.dp else 1.dp, if (focused) Palette.Accent else Palette.FieldLine, RoundedCornerShape(12.dp))
                .padding(start = 16.dp, end = if (trailing == null) 16.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (value.text.isEmpty()) Text(placeholder, style = sans(16, color = Palette.Faint), maxLines = 1)
                text()
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun ReaderSnackbar(data: SnackbarData) = Snackbar(
    Modifier.padding(12.dp), containerColor = Palette.Ink,
    action = data.visuals.actionLabel?.let {
        { TextButton(data::performAction) { Text(it, style = sans(14, 600, Palette.AccentSoft)) } }
    },
) { Text(data.visuals.message, style = sans(14, color = Palette.White)) }

enum class Tab(val label: String, val icon: ImageVector) {
    Today("Today", Icons.Today), Saved("Saved", Icons.Saved), Sources("Sources", Icons.Sources), Settings("Settings", Icons.Settings)
}

@Composable
fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) = Column(Modifier.background(Palette.Bar)) {
    Hairline()
    Row(
        Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(79.dp)
            .padding(start = 8.dp, top = 12.dp, end = 8.dp, bottom = 12.dp).selectableGroup(),
    ) {
        Tab.entries.forEach { tab ->
            val selected = tab == current
            Column(
                Modifier.weight(1f).testTag("tab_${tab.name.lowercase()}")
                    .selectable(selected, role = Role.Tab, interactionSource = null, indication = null) { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier.size(64.dp, 32.dp).clip(CircleShape)
                        .background(if (selected) Palette.AccentSoft else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { Icon(tab.icon, null, Modifier.size(22.dp), tint = if (selected) Palette.AccentText else Palette.Muted) }
                Text(
                    tab.label, maxLines = 1,
                    style = sans(12, if (selected) 600 else 500, if (selected) Palette.Ink else Palette.Muted, 1.2),
                )
            }
        }
    }
}
