package dev.trishtzy.rssreader.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Something that ships in the app. [file] is its licence text in the repo's licenses/ folder, bundled as an asset. */
data class Licence(val name: String, val licence: String, val file: String)

private const val OFL = "SIL Open Font License 1.1"
private const val MIT = "MIT License"
private const val APACHE = "Apache License 2.0"

/** The fonts, then every library on the release classpath, grouped by licence. */
val licences = listOf(
    Licence("Inter", OFL, "Inter-OFL.txt"),
    Licence("Newsreader", OFL, "Newsreader-OFL.txt"),
    Licence("jsoup", MIT, "jsoup-MIT.txt"),
) + listOf(
    "Accompanist", "AndroidX", "Coil", "Compose Multiplatform", "Guava ListenableFuture", "JetBrains Annotations", "JSpecify",
    "Kotlin", "Kotlin coroutines", "Kotlin serialization", "OkHttp", "Okio",
).map { Licence(it, APACHE, "Apache-2.0.txt") }

/**
 * Licence files are wrapped at 70 columns. This joins each paragraph into one line, so it wraps to the screen instead.
 * Rules of dashes and short headings in capitals keep their own line.
 */
fun reflow(text: String): String = text.trim().split(Regex("\\n\\s*\\n")).joinToString("\n\n") { paragraph ->
    paragraph.lines().map { it.trim() }.reduceIndexed { index, joined, line ->
        val apart = isRule(line) || isRule(joined.substringAfterLast('\n')) || index == 1 && isHeading(joined)
        if (apart) "$joined\n$line" else "$joined $line"
    }
}

private fun isRule(line: String) = line.isNotEmpty() && line.all { it == '-' }
private fun isHeading(line: String) = line.length <= 30 && line.any { it.isLetter() } && line.none { it.isLowerCase() }

@Composable
fun LicencesScreen(onBack: () -> Unit) {
    val assets = LocalContext.current.assets
    // One licence is open at a time, so the list stays easy to scan.
    var open by rememberSaveable { mutableStateOf<String?>(null) }

    Row(
        Modifier.fillMaxWidth().padding(start = 6.dp, top = 8.dp, end = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(Icons.Back, "Back", onClick = onBack)
        Text(
            "Open source licences", Modifier.padding(start = 8.dp).semantics { heading() },
            style = sans(20, 600, line = 1.3), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
    Hairline()
    LazyColumn(Modifier.fillMaxSize().testTag("licences")) {
        licences.groupBy { it.licence }.forEach { (licence, group) ->
            item(licence) { GroupHeading(licence) }
            items(group, { it.name }) { item ->
                val shown = open == item.name
                SettingRow(
                    item.name,
                    Modifier.semantics { stateDescription = if (shown) "Expanded" else "Collapsed" }
                        .clickable(onClickLabel = if (shown) "hide the licence" else "read the licence", role = Role.Button) {
                            open = item.name.takeIf { !shown }
                        },
                ) { Text(if (shown) "Hide" else "Read", style = sans(14, 500, Palette.AccentText)) }
                if (shown) SelectionContainer {
                    Text(
                        remember(item.file) { reflow(assets.open(item.file).bufferedReader().use { it.readText() }) },
                        Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp), style = sans(13, color = Palette.Strong, line = 1.5),
                    )
                }
            }
        }
    }
}
