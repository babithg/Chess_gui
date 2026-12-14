package com.chessgui

import android.content.Context
import android.util.AtomicFile
import com.chessgui.engine.ClockPreset
import com.chessgui.engine.Game
import com.chessgui.engine.GameResult
import com.chessgui.engine.Level
import com.chessgui.engine.Side
import com.chessgui.engine.WinReason
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One finished game, as kept in the history. */
data class GameRecord(
    /** When the game ended (epoch milliseconds). Also used as its id. */
    val endedAt: Long,
    val mode: Mode,
    val white: String,
    val black: String,
    /** Computer games only: the strength and which side the person played. */
    val level: Level?,
    val humanSide: Side?,
    val clock: ClockPreset,
    /** null for a draw. */
    val winner: Side?,
    /** A WinReason or DrawReason name, e.g. "CHECKMATE" or "STALEMATE". */
    val reason: String,
    /** Moves in long algebraic form ("e2e4", "e7e8q"), so the game can be replayed. */
    val moves: List<String>,
) {
    fun name(side: Side) = if (side == Side.WHITE) white else black

    /** The people in this game (the computer never goes on the leaderboard). */
    fun humans(): List<Side> = if (mode == Mode.COMPUTER) listOfNotNull(humanSide) else Side.entries
}

/** Totals for one person. Names match regardless of case: "Babith" and "babith" are the same player. */
data class PlayerStats(val name: String, val wins: Int = 0, val draws: Int = 0, val losses: Int = 0) {
    val games: Int get() = wins + draws + losses
}

/**
 * The game history, kept on the phone only, in the app's private files folder (history.json).
 * Holds the last [MAX_GAMES] games for the Recent games list and replay. The leaderboard totals
 * are kept separately, so they still count games that have dropped off the end of that list.
 */
class HistoryStore(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "history.json"))

    var games: List<GameRecord> = emptyList()
        private set
    private var stats: Map<String, PlayerStats> = emptyMap()

    init {
        runCatching { load() }.onFailure { games = emptyList(); stats = emptyMap() }
    }

    /** Most wins first; then fewer losses, more draws, and name. */
    fun leaderboard(): List<PlayerStats> = stats.values.sortedWith(
        compareByDescending<PlayerStats> { it.wins }
            .thenBy { it.losses }
            .thenByDescending { it.draws }
            .thenBy { it.name.lowercase() },
    )

    fun add(record: GameRecord) {
        games = (listOf(record) + games).take(MAX_GAMES)
        val updated = stats.toMutableMap()
        for (side in record.humans()) {
            val name = record.name(side)
            val key = name.lowercase()
            val old = updated[key] ?: PlayerStats(name)
            updated[key] = when (record.winner) {
                null -> old.copy(name = name, draws = old.draws + 1)
                side -> old.copy(name = name, wins = old.wins + 1)
                else -> old.copy(name = name, losses = old.losses + 1)
            }
        }
        stats = updated
        save()
    }

    fun clear() {
        games = emptyList()
        stats = emptyMap()
        save()
    }

    private fun load() {
        val base = file.baseFile
        if (!base.exists()) return
        val root = JSONObject(String(file.readFully(), Charsets.UTF_8))
        val list = root.optJSONArray("games") ?: JSONArray()
        games = (0 until list.length()).mapNotNull { i -> runCatching { list.getJSONObject(i).toRecord() }.getOrNull() }
        val players = root.optJSONArray("players") ?: JSONArray()
        stats = (0 until players.length()).mapNotNull { i ->
            runCatching {
                val o = players.getJSONObject(i)
                PlayerStats(o.getString("name"), o.optInt("wins"), o.optInt("draws"), o.optInt("losses"))
            }.getOrNull()
        }.associateBy { it.name.lowercase() }
    }

    private fun save() {
        val root = JSONObject()
            .put("version", 1)
            .put("games", JSONArray().apply { games.forEach { put(it.toJson()) } })
            .put("players", JSONArray().apply {
                stats.values.forEach {
                    put(JSONObject().put("name", it.name).put("wins", it.wins).put("draws", it.draws).put("losses", it.losses))
                }
            })
        val out = file.startWrite()
        try {
            out.write(root.toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
        }
    }

    private fun GameRecord.toJson() = JSONObject()
        .put("endedAt", endedAt)
        .put("mode", mode.name)
        .put("white", white)
        .put("black", black)
        .put("level", level?.name ?: JSONObject.NULL)
        .put("humanSide", humanSide?.name ?: JSONObject.NULL)
        .put("clock", clock.name)
        .put("winner", winner?.name ?: JSONObject.NULL)
        .put("reason", reason)
        .put("moves", moves.joinToString(" "))

    private fun JSONObject.toRecord() = GameRecord(
        endedAt = getLong("endedAt"),
        mode = Mode.valueOf(getString("mode")),
        white = getString("white"),
        black = getString("black"),
        level = optStringOrNull("level")?.let { Level.valueOf(it) },
        humanSide = optStringOrNull("humanSide")?.let { Side.valueOf(it) },
        clock = optStringOrNull("clock")?.let { n -> ClockPreset.entries.firstOrNull { it.name == n } } ?: ClockPreset.OFF,
        winner = optStringOrNull("winner")?.let { Side.valueOf(it) },
        reason = getString("reason"),
        moves = getString("moves").split(' ').filter { it.isNotEmpty() },
    )

    private fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key)) null else optString(key).ifEmpty { null }

    companion object {
        const val MAX_GAMES = 100

        /** A short description of how a game ended, for the Recent games list. */
        fun reasonLabel(reason: String): String = when (reason) {
            WinReason.CHECKMATE.name -> "checkmate"
            WinReason.TIME.name -> "on time"
            WinReason.RESIGNATION.name -> "resignation"
            "STALEMATE" -> "stalemate"
            "INSUFFICIENT_MATERIAL" -> "not enough pieces to mate"
            "FIFTY_MOVES" -> "50-move rule"
            "REPETITION" -> "threefold repetition"
            "TIMEOUT_NO_MATERIAL" -> "time ran out, no mating material"
            "AGREEMENT" -> "agreed"
            else -> reason.lowercase().replace('_', ' ')
        }

        /** Rebuilds a finished game from its record, or returns null if the moves don't replay. */
        fun rebuild(record: GameRecord): Game? = runCatching {
            val g = Game()
            for (uci in record.moves) {
                val move = g.position.legalMoves().first { it.uci == uci }
                g.play(move)
            }
            // Endings that aren't on the board itself.
            if (!g.isOver) {
                val winner = record.winner
                when {
                    winner == null -> g.agreeDraw()
                    record.reason == WinReason.TIME.name -> g.timeOut(winner.other)
                    else -> g.resign(winner.other)
                }
            }
            g
        }.getOrNull()

        fun resultOf(result: GameResult): Pair<Side?, String> = when (result) {
            is GameResult.Win -> result.winner to result.reason.name
            is GameResult.Draw -> null to result.reason.name
        }
    }
}
