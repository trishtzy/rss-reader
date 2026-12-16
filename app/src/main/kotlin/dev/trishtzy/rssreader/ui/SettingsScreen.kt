package dev.trishtzy.rssreader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.BuildConfig
import dev.trishtzy.rssreader.TextSize

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val library by vm.library.collectAsStateWithLifecycle()
    val textSize by vm.preferences.textSize.collectAsStateWithLifecycle()
    val pickers = rememberOpmlPickers(vm)
    // Kept here so Settings is where it was left when the licences close.
    val scroll = rememberScrollState()
    var licences by rememberSaveable { mutableStateOf(false) }
    if (licences) {
        BackHandler { licences = false }
        LicencesScreen { licences = false }
        return
    }

    ScreenHeader("Settings", "Reading, feeds and about", bottom = 12)
    Hairline()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = 20.dp)) {
        GroupHeading("Reading")
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Text size", style = sans(16, 500, line = 1.3))
            Text(
                "Articles are set in this size, so pick the one that reads easily.", Modifier.testTag("text_size_sample"),
                style = serif(textSize.body, color = Palette.Body),
            )
        }
        Column(Modifier.selectableGroup()) {
            TextSize.entries.forEach { size ->
                SettingRow(size.label, Modifier.selectable(size == textSize, role = Role.RadioButton) { vm.preferences.setTextSize(size) }) {
                    RadioRing(size == textSize)
                }
            }
        }

        GroupHeading("Feeds")
        // Any file may be picked, and new feeds land in Sources.
        SettingRow("Import from OPML", Modifier.clickable(role = Role.Button, onClick = pickers.import), "Add the feeds from another reader")
        // Exporting nothing would do nothing, so it waits for the first feed.
        if (library.feeds.isNotEmpty()) {
            SettingRow("Export to OPML", Modifier.clickable(role = Role.Button, onClick = pickers.export), "Save your feeds to a file")
        }

        GroupHeading("About")
        SettingRow("Version", Modifier.semantics(mergeDescendants = true) {}) {
            Text(BuildConfig.VERSION_NAME, style = sans(14, 500, Palette.Strong))
        }
        SettingRow("Open source licences", Modifier.clickable(role = Role.Button) { licences = true }) {
            Icon(Icons.Forward, null, Modifier.size(18.dp), Palette.Muted)
        }
    }
}

/** The uppercase heading over a group of rows, as over a folder in Sources. */
@Composable
internal fun GroupHeading(title: String) = Text(
    title.uppercase(), Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 8.dp).semantics { heading() },
    style = sans(12, 600, Palette.Muted, 1.3, 0.06),
)

/** A row as tall as a feed in Sources: a title, an optional line under it, and whatever belongs at the end. */
@Composable
internal fun SettingRow(title: String, modifier: Modifier = Modifier, subtitle: String? = null, end: @Composable RowScope.() -> Unit = {}) = Row(
    modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = sans(16, 500, line = 1.3))
        if (subtitle != null) Text(subtitle, style = sans(13, color = Palette.Muted, line = 1.3))
    }
    end()
}
