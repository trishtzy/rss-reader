package dev.trishtzy.rssreader.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The design's icons, copied from its SVG paths. Draw them with `Icon`, which supplies the colour. */
object Icons {
    private fun dot(x: Double, y: Double, r: Double) = "M${x - r},${y}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"
    private fun circle(x: Int, y: Int, r: Double) = dot(x.toDouble(), y.toDouble(), r)

    private fun icon(stroke: String = "", fill: String = "", width: Float = 1.8f): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            val ink = SolidColor(Color.Black)
            if (stroke.isNotEmpty()) addPath(
                addPathNodes(stroke), stroke = ink, strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
            if (fill.isNotEmpty()) addPath(addPathNodes(fill), fill = ink)
        }.build()

    private const val BOOKMARK = "M6 3.5h12V21l-6-4-6 4z"

    val Search = icon(circle(11, 11, 7.0) + "M20 20l-3.5-3.5")
    val MarkAllRead = icon("M2 12.5 6.5 17 15 7.5M12 16l1 1 9-10")
    val Today = icon("M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3zM8 9h8M8 13h8M8 17h5")
    val Saved = icon(BOOKMARK)
    val SavedFilled = icon(BOOKMARK, fill = BOOKMARK)
    val Sources = icon("M5 11a8 8 0 0 1 8 8M5 5a14 14 0 0 1 14 14" + circle(6, 18, 1.4), fill = circle(6, 18, 1.4))
    val Settings = icon("M4 7h10M18 7h2M4 17h4M12 17h8" + circle(16, 7, 2.0) + circle(10, 17, 2.0))
    val Back = icon("M19 12H5M12 19l-7-7 7-7")
    val Forward = icon("M5 12h14M12 5l7 7-7 7")
    val Share = icon(circle(18, 5, 2.6) + circle(6, 12, 2.6) + circle(18, 19, 2.6) + "M8.4 13.3l7.2 4.4M15.6 6.3l-7.2 4.4")
    val OpenExternal = icon("M14 4h6v6M20 4 10 14M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5", width = 2f)
    val Unread = icon(circle(12, 12, 8.0))
    val Add = icon("M12 5v14M5 12h14", width = 2f)
    val More = icon(fill = circle(12, 5, 1.7) + circle(12, 12, 1.7) + circle(12, 19, 1.7))
    val Close = icon("M6 6l12 12M18 6 6 18")
    val Import = icon("M12 15V4M7 9l5-5 5 5M5 15v5h14v-5")
}
