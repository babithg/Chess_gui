package com.chessgui.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.chessgui.R

/** Colours from style.css (":root" and the dark-mode set). */
@Immutable
data class ChessColors(
    val line: Color,
    val text: Color,
    val inkSoft: Color,
    val table: Color,
    val paper: Color,
    val well: Color,
    val hover: Color,
    val sun: Color,
    val sunDeep: Color,
    val onSun: Color,
    val rose: Color,
    val mint: Color,
    val inverse: Color,
    val inverseText: Color,
    val isDark: Boolean,
)

val LightColors = ChessColors(
    line = Color(0xFF1F2A44), text = Color(0xFF1F2A44), inkSoft = Color(0xFF55607A),
    table = Color(0xFFDCE6F2), paper = Color(0xFFFFFDF7), well = Color(0xFFF3F6FB), hover = Color(0xFFF1F4FA),
    sun = Color(0xFFFFC53D), sunDeep = Color(0xFFF2A900), onSun = Color(0xFF1F2A44),
    rose = Color(0xFFF2637E), mint = Color(0xFF3BB58A),
    inverse = Color(0xFF1F2A44), inverseText = Color(0xFFFFFDF7), isDark = false,
)

val DarkColors = ChessColors(
    line = Color(0xFF0D1322), text = Color(0xFFEEF1F8), inkSoft = Color(0xFFA3AEC6),
    table = Color(0xFF19202F), paper = Color(0xFF252E45), well = Color(0xFF1D2537), hover = Color(0xFF2F3954),
    sun = Color(0xFFFFC53D), sunDeep = Color(0xFFF2A900), onSun = Color(0xFF1F2A44),
    rose = Color(0xFFF2637E), mint = Color(0xFF3BB58A),
    inverse = Color(0xFFEEF1F8), inverseText = Color(0xFF1F2A44), isDark = true,
)

@Immutable
data class BoardColors(val light: Color, val dark: Color, val coordOnLight: Color, val coordOnDark: Color)

/** The four board themes from style.css, with their slightly dimmer dark-mode variants. */
enum class BoardTheme(val label: String, private val day: BoardColors, private val night: BoardColors) {
    BLUEBERRY(
        "Blueberry",
        BoardColors(Color(0xFFF4E4BC), Color(0xFF7D90CF), Color(0xFF6273B4), Color(0xFFF4E4BC)),
        BoardColors(Color(0xFFE3D3AB), Color(0xFF6C7FC0), Color(0xFF5869AA), Color(0xFFE3D3AB)),
    ),
    MINT(
        "Mint",
        BoardColors(Color(0xFFEEF3D8), Color(0xFF6FAF8F), Color(0xFF4E8E6F), Color(0xFFEEF3D8)),
        BoardColors(Color(0xFFDCE3C4), Color(0xFF5E9C7E), Color(0xFF46836A), Color(0xFFDCE3C4)),
    ),
    CANDY(
        "Candy",
        BoardColors(Color(0xFFFCE6EE), Color(0xFFE08AA6), Color(0xFFC26484), Color(0xFFFCE6EE)),
        BoardColors(Color(0xFFEBD3DC), Color(0xFFCF7A96), Color(0xFFB25A78), Color(0xFFEBD3DC)),
    ),
    WOOD(
        "Wood",
        BoardColors(Color(0xFFF0D9B5), Color(0xFFB58863), Color(0xFF9A6E4B), Color(0xFFF0D9B5)),
        BoardColors(Color(0xFFE0C8A3), Color(0xFFA67A56), Color(0xFF8C6343), Color(0xFFE0C8A3)),
    );

    fun colors(dark: Boolean): BoardColors = if (dark) night else day

    /** Colours for the swatch in Settings (always the daytime set). */
    val swatch: BoardColors get() = day
}

enum class Appearance(val label: String) { LIGHT("Light"), DARK("Dark"), SYSTEM("System") }

@OptIn(ExperimentalTextApi::class)
private fun fredoka(weight: Int) = Font(
    R.font.fredoka,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Fredoka, the web game's font, bundled as a variable font (OFL licence in assets/licenses). */
val Fredoka = FontFamily(fredoka(400), fredoka(500), fredoka(600), fredoka(700))

val LocalChessColors = staticCompositionLocalOf { LightColors }

/** Shortcut for the current palette: `Chess.colors.sun`. */
object Chess {
    val colors: ChessColors
        @Composable get() = LocalChessColors.current
}

@Composable
fun ChessTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val dark = when (appearance) {
        Appearance.LIGHT -> false
        Appearance.DARK -> true
        Appearance.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(primary = colors.sun, onPrimary = colors.onSun, surface = colors.paper, onSurface = colors.text, background = colors.table)
    } else {
        lightColorScheme(primary = colors.sun, onPrimary = colors.onSun, surface = colors.paper, onSurface = colors.text, background = colors.table)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalChessColors provides colors,
            LocalTextStyle provides TextStyle(fontFamily = Fredoka, color = colors.text),
            content = content,
        )
    }
}
