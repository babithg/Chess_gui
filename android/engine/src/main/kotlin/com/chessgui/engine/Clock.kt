package com.chessgui.engine

/** Time controls, matching CLOCK_PRESETS in chess.js. */
enum class ClockPreset(val id: String, val label: String, val baseMs: Long, val incrementMs: Long) {
    OFF("off", "Off", 0, 0),
    THREE_TWO("3+2", "3+2", 3 * 60_000L, 2_000L),
    FIVE("5+0", "5 min", 5 * 60_000L, 0),
    TEN("10+0", "10 min", 10 * 60_000L, 0),
    FIFTEEN_TEN("15+10", "15+10", 15 * 60_000L, 10_000L);

    val enabled: Boolean get() = this != OFF

    /** The line under the clock choice on the New game screen. */
    val hint: String
        get() {
            if (!enabled) return "No time limit. Take as long as you like."
            val inc = if (incrementMs > 0) ", plus ${incrementMs / 1000} seconds after every move" else ""
            return "${baseMs / 60_000} minutes each$inc. The clock starts after the first move. Run out of time and you lose."
        }

    companion object {
        fun fromId(id: String?): ClockPreset = entries.firstOrNull { it.id == id } ?: OFF
    }
}

/**
 * A chess clock driven by explicit timestamps (milliseconds), so it can be tested without
 * real time passing. Works like the clock in chess.js: it starts after the first move, the
 * first move earns no increment, and the times after every position are kept so a take-back
 * or a look back through the game shows the right times.
 */
class ChessClock(val preset: ClockPreset) {
    private val remaining = longArrayOf(preset.baseMs, preset.baseMs)
    private val history = mutableListOf(remaining.copyOf())

    /** Whose clock is running, or null when stopped. */
    var running: Side? = null
        private set
    private var lastTick = 0L

    val enabled: Boolean get() = preset.enabled

    /** Time left for [side] at time [now], counting the running clock. */
    fun remaining(side: Side, now: Long): Long {
        val base = remaining[side.ordinal]
        return if (running == side) maxOf(0, base - (now - lastTick)) else base
    }

    /** The saved times right after position [index] (0 = start of the game). */
    fun timesAt(index: Int): Pair<Long, Long> {
        val t = history[index.coerceIn(0, history.lastIndex)]
        return t[0] to t[1]
    }

    fun start(side: Side, now: Long) {
        if (!enabled) return
        commit(now)
        running = side
        lastTick = now
    }

    fun pause(now: Long) {
        commit(now)
        running = null
    }

    /** Call after a move: add the increment (except for the first move) and start the opponent's clock. */
    fun onMove(mover: Side, movesPlayed: Int, now: Long) {
        if (!enabled) return
        pause(now)
        if (movesPlayed > 1) remaining[mover.ordinal] += preset.incrementMs
        history += remaining.copyOf()
        start(mover.other, now)
    }

    /** Call after taking back moves: restore the times saved with the position now on the board. */
    fun onUndo(positionsInGame: Int) {
        if (!enabled) return
        running = null
        while (history.size > positionsInGame) history.removeAt(history.lastIndex)
        history.last().copyInto(remaining)
    }

    /** The side whose time has run out, if any. */
    fun flagged(now: Long): Side? = running?.takeIf { remaining(it, now) <= 0 }

    fun setOutOfTime(side: Side) {
        running = null
        remaining[side.ordinal] = 0
        history.last()[side.ordinal] = 0
    }

    private fun commit(now: Long) {
        val side = running ?: return
        remaining[side.ordinal] = maxOf(0, remaining[side.ordinal] - (now - lastTick))
        lastTick = now
    }

    companion object {
        /** Under this the clock turns red. */
        const val LOW_TIME_MS = 20_000L
        /** Under this the clock shows tenths, and a warning sound plays once. */
        const val WARN_TIME_MS = 10_000L

        /** "4:52", or "0:07.3" under ten seconds — as formatClock() in chess.js. */
        fun format(ms: Long): String {
            if (ms <= 0) return "0:00"
            if (ms < WARN_TIME_MS) {
                val tenths = ms / 100
                return "0:0${tenths / 10}.${tenths % 10}"
            }
            val total = (ms + 999) / 1000
            return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
        }
    }
}
