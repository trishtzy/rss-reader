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
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import dev.trishtzy.rssreader.AppViewModel
import dev.trishtzy.rssreader.Archiving
import dev.trishtzy.rssreader.BuildConfig
import dev.trishtzy.rssreader.TextSize

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val library by vm.library.collectAsStateWithLifecycle()
    val textSize by vm.preferences.textSize.collectAsStateWithLifecycle()
    val archive by vm.preferences.archive.collectAsStateWithLifecycle()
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

        GroupHeading("Saved articles")
        ArchiveSettings(vm, archive)

        GroupHeading("About")
        SettingRow("Version", Modifier.semantics(mergeDescendants = true) {}) {
            Text(BuildConfig.VERSION_NAME, style = sans(14, 500, Palette.Strong))
        }
        SettingRow("Open source licences", Modifier.clickable(role = Role.Button) { licences = true }) {
            Icon(Icons.Forward, null, Modifier.size(18.dp), Palette.Muted)
        }
    }
}

/** Publishing is off until switched on here, because it sends the address of each saved article to archive.org. */
@Composable
private fun ArchiveSettings(vm: AppViewModel, archive: Archiving) {
    val context = LocalContext.current
    val set = vm.preferences::setArchive
    SettingRow(
        "Publish to archive.org",
        Modifier.toggleable(archive.publish, role = Role.Switch) { set(archive.copy(publish = it)) },
        "Saving an article also asks the Wayback Machine for a public snapshot of it",
    ) {
        Switch(
            archive.publish, null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Palette.White, checkedTrackColor = Palette.Accent,
                uncheckedThumbColor = Palette.Ring, uncheckedTrackColor = Palette.Track, uncheckedBorderColor = Palette.Ring,
            ),
        )
    }
    if (!archive.publish) return
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "archive.org only accepts this from an account. Sign in there, then copy your two keys from archive.org/account/s3.php.",
            style = sans(13, color = Palette.Muted, line = 1.45),
        )
        val keyboard = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, KeyboardType.Password, ImeAction.Done)
        Field(archive.access, { set(archive.copy(access = it)) }, "archive.org access key", "Access key", keyboard)
        Field(archive.secret, { set(archive.copy(secret = it)) }, "archive.org secret key", "Secret key", keyboard, visual = PasswordVisualTransformation())
        Text(
            if (archive.keys == null) "Nothing is published until both keys are filled in." else "Articles you save from now on are published.",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = sans(13, 500, Palette.Strong, 1.45),
        )
        PillButton("Get your keys", height = 44, size = 14, icon = Icons.OpenExternal) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://archive.org/account/s3.php"))) }
                .onFailure { vm.showMessage("Couldn't open this link") }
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
