package com.chessgui

import android.content.Context
import com.chessgui.engine.ClockPreset
import com.chessgui.engine.Level
import com.chessgui.ui.theme.Appearance
import com.chessgui.ui.theme.BoardTheme

enum class Mode { COMPUTER, FRIEND }

enum class SideChoice(val label: String) { WHITE("White"), RANDOM("Random"), BLACK("Black") }

/** Choices on the New game screen (remembered between launches, like the web game's localStorage). */
data class Setup(
    val mode: Mode = Mode.COMPUTER,
    val level: Level = Level.MEDIUM,
    val sideVsComputer: SideChoice = SideChoice.WHITE,
    val sideVsFriend: SideChoice = SideChoice.WHITE,
    val clock: ClockPreset = ClockPreset.OFF,
    val name1: String = "",
    val name2: String = "",
    /** Your name in games against the computer (for the history and leaderboard). */
    val humanName: String = "",
) {
    val side: SideChoice get() = if (mode == Mode.COMPUTER) sideVsComputer else sideVsFriend
}

data class Settings(
    val appearance: Appearance = Appearance.SYSTEM,
    val boardTheme: BoardTheme = BoardTheme.BLUEBERRY,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
    val showLegalMoves: Boolean = true,
)

/** Small wrapper over SharedPreferences. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("chess", Context.MODE_PRIVATE)

    private inline fun <reified E : Enum<E>> enumOr(key: String, fallback: E): E =
        sp.getString(key, null)?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: fallback

    fun loadSetup() = Setup(
        mode = enumOr("mode", Mode.COMPUTER),
        level = enumOr("level", Level.MEDIUM),
        sideVsComputer = enumOr("side.computer", SideChoice.WHITE),
        sideVsFriend = enumOr("side.friend", SideChoice.WHITE),
        clock = enumOr("clock", ClockPreset.OFF),
        name1 = sp.getString("name1", "") ?: "",
        name2 = sp.getString("name2", "") ?: "",
        humanName = sp.getString("name.human", "") ?: "",
    )

    fun saveSetup(s: Setup) {
        sp.edit()
            .putString("mode", s.mode.name)
            .putString("level", s.level.name)
            .putString("side.computer", s.sideVsComputer.name)
            .putString("side.friend", s.sideVsFriend.name)
            .putString("clock", s.clock.name)
            .putString("name1", s.name1.trim())
            .putString("name2", s.name2.trim())
            .putString("name.human", s.humanName.trim())
            .apply()
    }

    fun loadSettings() = Settings(
        appearance = enumOr("appearance", Appearance.SYSTEM),
        boardTheme = enumOr("theme", BoardTheme.BLUEBERRY),
        sound = sp.getBoolean("sound", true),
        vibrate = sp.getBoolean("vibrate", true),
        showLegalMoves = sp.getBoolean("legal", true),
    )

    fun saveSettings(s: Settings) {
        sp.edit()
            .putString("appearance", s.appearance.name)
            .putString("theme", s.boardTheme.name)
            .putBoolean("sound", s.sound)
            .putBoolean("vibrate", s.vibrate)
            .putBoolean("legal", s.showLegalMoves)
            .apply()
    }
}
