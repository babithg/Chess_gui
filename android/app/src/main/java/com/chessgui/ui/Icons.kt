package com.chessgui.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Line icons from index.html (24x24, round 2.4 stroke). Drawn in black; Icon() tints them.
 */
object ChessIcons {
    private fun icon(name: String, vararg paths: String, filled: Boolean = false): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (d in paths) {
            b.addPath(
                pathData = addPathNodes(d),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    /** A circle as a path (VectorDrawable-style paths have no circle element). */
    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r},${cy} a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0 z"

    val Undo = icon("undo", "M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3")
    val Flip = icon("flip", "M7 4v16M3 8l4-4 4 4M17 20V4M13 16l4 4 4-4")
    val Plus = icon("plus", "M12 5v14M5 12h14")
    val Moon = icon("moon", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z")
    val Sun = icon(
        "sun", circle(12f, 12f, 4f),
        "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4",
    )
    val Review = icon("review", "M3 12a9 9 0 1 0 3-6.7L3 8", "M3 3v5h5", "M12 7v5l3 2")
    val Settings = icon(
        "settings", "M4 6h9M19 6h1M4 12h3M13 12h7M4 18h11",
        circle(16f, 6f, 2.5f), circle(10f, 12f, 2.5f), circle(18f, 18f, 2f),
    )
    val First = icon("first", "M6 5v14M19 5l-9 7 9 7z")
    val Prev = icon("prev", "M16 5l-9 7 9 7z")
    val Play = icon("play", "M8 5l11 7-11 7z")
    val Pause = icon("pause", "M7 5h4v14H7zM13 5h4v14h-4z")
    val Next = icon("next", "M8 5l9 7-9 7z")
    val Last = icon("last", "M18 5v14M5 5l9 7-9 7z")
    val Flag = icon("flag", "M5 21V4", "M5 4h11l-2 4 2 4H5")
    val Close = icon("close", "M6 6l12 12M18 6L6 18")
}
