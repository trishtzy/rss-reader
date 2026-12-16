package dev.trishtzy.rssreader.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.trishtzy.rssreader.R

/** Colours from the design. The app is light only and ignores wallpaper colours. */
object Palette {
    val Ink = Color(0xFF18181B)
    val Body = Color(0xFF2A2A2E)
    val Strong = Color(0xFF3C4043)
    val Muted = Color(0xFF5F6368)
    val Faint = Color(0xFF6B6B70)
    val White = Color(0xFFFFFFFF)
    val Bar = Color(0xFFF7F7F5)
    val Selected = Color(0xFFFAFAF9)
    val Track = Color(0xFFF0F0EE)
    val Line = Color(0xFFEDEDEB)
    val ChipLine = Color(0xFFDADAD6)
    val ChipCount = Color(0xFFD4D4D8)
    val FieldLine = Color(0xFFC9C9C4)
    val Ring = Color(0xFF8A8A85)
    val Accent = Color(0xFFC2410C)
    val AccentText = Color(0xFF9A3412)
    val AccentSoft = Color(0xFFFBE4D6)

    private val tints = listOf(
        Color(0xFF3F5D7D), Color(0xFF7A4E2D), Color(0xFF4F6B4A), Color(0xFF6B4C7A),
        Color(0xFF8A3B3B), Color(0xFF2F5E66), Color(0xFF5B5B2E),
    )

    fun tint(index: Int) = tints[index.mod(tints.size)]
}

@OptIn(ExperimentalTextApi::class)
private fun variable(resource: Int, weight: Int, style: FontStyle = FontStyle.Normal, opticalSize: Float? = null): Font {
    val settings = listOfNotNull(FontVariation.weight(weight), opticalSize?.let { FontVariation.Setting("opsz", it) })
    return Font(resource, FontWeight(weight), style, variationSettings = FontVariation.Settings(*settings.toTypedArray()))
}

private val Inter = FontFamily(listOf(400, 500, 600).map { variable(R.font.inter, it) })

private val newsreaderSizes = mutableMapOf<Int, FontFamily>()

/** Newsreader changes shape with size, as browsers do automatically, so each size gets its own family. */
private fun newsreader(size: Int): FontFamily = newsreaderSizes.getOrPut(size) {
    val optical = size.toFloat().coerceIn(6f, 72f)
    FontFamily(
        listOf(400, 500, 600).flatMap {
            listOf(
                variable(R.font.newsreader, it, opticalSize = optical),
                variable(R.font.newsreader_italic, it, FontStyle.Italic, optical),
            )
        },
    )
}

// CSS centres text in its line box and keeps the space above the first line. Compose trims it by default.
private val cssLines = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** Interface text. Arguments read like the design's CSS: size in px, weight, unitless line height. */
fun sans(size: Int, weight: Int = 400, color: Color = Palette.Ink, line: Double = 1.4, spacing: Double = 0.0) = TextStyle(
    fontFamily = Inter, fontSize = size.sp, fontWeight = FontWeight(weight), color = color,
    lineHeight = line.em, letterSpacing = spacing.em, lineHeightStyle = cssLines,
)

/** Reading text: article titles and bodies. */
fun serif(size: Int, weight: Int = 400, color: Color = Palette.Ink, line: Double = 1.6, spacing: Double = 0.0) = TextStyle(
    fontFamily = newsreader(size), fontSize = size.sp, fontWeight = FontWeight(weight), color = color,
    lineHeight = line.em, letterSpacing = spacing.em, lineHeightStyle = cssLines,
)

@Composable
fun ReaderTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Palette.Ink, onPrimary = Palette.White, secondary = Palette.AccentText,
        background = Palette.White, onBackground = Palette.Ink, surface = Palette.White, onSurface = Palette.Ink,
        onSurfaceVariant = Palette.Muted, outline = Palette.FieldLine, outlineVariant = Palette.Line,
        surfaceContainer = Palette.White, surfaceContainerHigh = Palette.White, surfaceContainerHighest = Palette.White,
        surfaceContainerLow = Palette.White,
    ),
    content = content,
)
