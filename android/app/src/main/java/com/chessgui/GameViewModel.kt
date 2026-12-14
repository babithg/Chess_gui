package com.chessgui

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chessgui.engine.Castle
import com.chessgui.engine.ChessClock
import com.chessgui.engine.ClockPreset
import com.chessgui.engine.Computer
import com.chessgui.engine.DrawReason
import com.chessgui.engine.Game
import com.chessgui.engine.GameResult
import com.chessgui.engine.Level
import com.chessgui.engine.Move
import com.chessgui.engine.Piece
import com.chessgui.engine.PieceType
import com.chessgui.engine.Position
import com.chessgui.engine.Side
import com.chessgui.engine.WinReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.random.Random

enum class Screen { NEW_GAME, GAME, HISTORY }

data class PlayerInfo(
    val side: Side,
    val name: String,
    val sub: String,
    val captured: List<Piece>,
    /** Material lead in pawns, shown as "+N" (0 = none). */
    val advantage: Int,
    /** Clock text, or null when the game is untimed. */
    val clock: String?,
    val clockLow: Boolean,
    val clockRunning: Boolean,
    /** It's this side's turn in a live game. */
    val active: Boolean,
)

/** A move to animate: each part is a (from, to) slide; castling also slides the rook. */
data class AnimMove(val key: Int, val parts: List<Pair<Int, Int>>)

/** Everything the game screen draws. Rebuilt after every change. */
data class GameUi(
    val position: Position,
    val lastMove: Pair<Int, Int>?,
    val checkSquare: Int?,
    val selected: Int?,
    val targets: Set<Int>,
    val flipped: Boolean,
    val moves: List<String>,
    /** Index of the current move in [moves]; -1 for the start position. */
    val currentIndex: Int,
    val reviewing: Boolean,
    val autoPlaying: Boolean,
    val top: PlayerInfo,
    val bottom: PlayerInfo,
    val canUndo: Boolean,
    val canReview: Boolean,
    val canEndGame: Boolean,
    val result: GameResult?,
    val thinking: Boolean,
    val interactive: Boolean,
    val anim: AnimMove?,
)

data class GameOverInfo(
    val title: String,
    val detail: String,
    /** The winner's king, or null for a draw (shows ½). */
    val winnerKing: Piece?,
    val celebrate: Boolean,
)

/** What the End game dialog offers. */
data class EndGameOptions(val resignLabel: String, val message: String, val canDraw: Boolean)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    private val sound = SoundPlayer()
    private val history = HistoryStore(app)

    var screen by mutableStateOf(Screen.NEW_GAME)
        private set
    var setup by mutableStateOf(prefs.loadSetup())
        private set
    var settings by mutableStateOf(prefs.loadSettings())
        private set
    var ui by mutableStateOf<GameUi?>(null)
        private set
    /** A pawn move waiting for the promotion choice: (from, to, side). */
    var promotion by mutableStateOf<Triple<Int, Int, Side>?>(null)
        private set
    var gameOver by mutableStateOf<GameOverInfo?>(null)
        private set
    var toast by mutableStateOf<String?>(null)
        private set
    /** Bumped on every move; the UI turns it into a short vibration. */
    var hapticTick by mutableIntStateOf(0)
        private set

    val hasGame: Boolean get() = game != null

    /** Past games, newest first, and the players ranked by wins. */
    var historyGames by mutableStateOf(history.games)
        private set
    var leaderboard by mutableStateOf(history.leaderboard())
        private set
    /** An old game from the history is open in review mode (read-only). */
    var replaying by mutableStateOf(false)
        private set

    /** A game is open and not finished. A finished game stays finished: no going back to it, no take-back. */
    val hasLiveGame: Boolean get() = game?.isOver == false

    private var game: Game? = null
    private var clock = ChessClock(ClockPreset.OFF)
    private var mode = Mode.COMPUTER
    private var level = Level.MEDIUM
    private var humanSide = Side.WHITE
    private var names = mapOf(Side.WHITE to "White", Side.BLACK to "Black")
    /** Your name in a game against the computer. */
    private var humanName = "You"
    /** The game already saved to the history, so it's never saved twice. */
    private var recordedGame: Game? = null
    private var flipped = false
    private var selected: Int? = null
    /** null = live game; otherwise the index of the move being looked at (-1 = start). */
    private var reviewIndex: Int? = null
    private var thinking = false
    private var hidden = false
    private val warned = BooleanArray(2)
    private var animCounter = 0
    private var anim: AnimMove? = null

    private var aiJob: Job? = null
    private var clockJob: Job? = null
    private var autoJob: Job? = null
    private var toastJob: Job? = null
    private var gameOverJob: Job? = null

    private fun now() = SystemClock.elapsedRealtime()

    // ------------------------------------------------------------------
    // New game
    // ------------------------------------------------------------------

    fun updateSetup(change: (Setup) -> Setup) {
        setup = change(setup)
    }

    fun openNewGame() {
        pauseForMenu()
        screen = Screen.NEW_GAME
    }

    /** Leave the New game screen without starting a new game. */
    fun backToGame() {
        if (game == null) return
        screen = Screen.GAME
        resumeClock()
        maybeComputerMove()
    }

    fun startGame() {
        val s = setup
        prefs.saveSetup(s)
        aiJob?.cancel(); autoJob?.cancel(); gameOverJob?.cancel(); clockJob?.cancel()
        thinking = false
        gameOver = null
        promotion = null

        val coinToss = s.side == SideChoice.RANDOM
        val first = when (s.side) {
            SideChoice.WHITE -> Side.WHITE
            SideChoice.BLACK -> Side.BLACK
            SideChoice.RANDOM -> if (Random.nextBoolean()) Side.WHITE else Side.BLACK
        }
        mode = s.mode
        level = s.level
        var intro: String
        replaying = false
        if (mode == Mode.COMPUTER) {
            humanSide = first
            humanName = cleanName(s.humanName, "You")
            intro = if (first == Side.WHITE) "You play White. Your move." else "You play Black. The computer moves first."
        } else {
            val p1 = cleanName(s.name1, "Player 1")
            var p2 = cleanName(s.name2, "Player 2")
            if (p2.equals(p1, ignoreCase = true)) p2 += " 2"
            names = if (first == Side.WHITE) mapOf(Side.WHITE to p1, Side.BLACK to p2) else mapOf(Side.WHITE to p2, Side.BLACK to p1)
            intro = "${names[Side.WHITE]} plays White and goes first."
        }
        if (coinToss) intro = "Coin toss: " + if (mode == Mode.COMPUTER) intro.replaceFirstChar { it.lowercase() } else intro

        game = Game()
        clock = ChessClock(s.clock)
        warned.fill(false)
        flipped = mode == Mode.COMPUTER && humanSide == Side.BLACK
        selected = null
        reviewIndex = null
        anim = null
        screen = Screen.GAME
        startClockLoop()
        refresh()
        showToast(intro)
        maybeComputerMove()
    }

    private fun cleanName(raw: String, fallback: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(20).ifEmpty { fallback }

    private fun name(side: Side): String =
        if (mode == Mode.COMPUTER) {
            if (side != humanSide) "Computer" else if (replaying) humanName else "You"
        } else names.getValue(side)

    // ------------------------------------------------------------------
    // Moving
    // ------------------------------------------------------------------

    private fun canHumanMove(): Boolean {
        val g = game ?: return false
        return !g.isOver && reviewIndex == null && !thinking && promotion == null &&
            !(mode == Mode.COMPUTER && g.turn != humanSide)
    }

    fun onSquareTap(sq: Int) {
        val g = game ?: return
        if (!canHumanMove()) return
        val pos = g.position
        val sel = selected
        if (sel != null && sq != sel && pos.legalMoves().any { it.from == sel && it.to == sq }) {
            attempt(sel, sq)
            return
        }
        val p = pos[sq]
        selected = if (p != null && p.side == pos.turn && sq != sel) sq else null
        refresh()
    }

    /** A drag started on [sq]. Returns true if that piece can be dragged. */
    fun onDragStart(sq: Int): Boolean {
        val g = game ?: return false
        if (!canHumanMove()) return false
        val p = g.position[sq]
        if (p == null || p.side != g.turn) return false
        selected = sq
        refresh()
        return true
    }

    fun onDrop(from: Int, to: Int?) {
        val g = game ?: return
        if (to != null && to != from && g.position.legalMoves().any { it.from == from && it.to == to }) {
            attempt(from, to, animate = false)
        } else {
            refresh()
        }
    }

    private fun attempt(from: Int, to: Int, animate: Boolean = true) {
        val g = game ?: return
        val candidates = g.position.legalMoves().filter { it.from == from && it.to == to }
        if (candidates.isEmpty()) return
        if (candidates.any { it.promotion != null }) {
            promotion = Triple(from, to, g.turn)
            refresh()
            return
        }
        play(candidates.first(), animate)
    }

    fun choosePromotion(type: PieceType) {
        val (from, to, _) = promotion ?: return
        promotion = null
        val g = game ?: return
        g.position.findMove(from, to, type)?.let { play(it, animate = true) } ?: refresh()
    }

    fun cancelPromotion() {
        promotion = null
        selected = null
        refresh()
    }

    private fun play(move: Move, animate: Boolean) {
        val g = game ?: return
        val record = g.play(move)
        selected = null
        clock.onMove(record.side, g.moves.size, now())
        if (hidden) clock.pause(now())
        anim = if (animate) AnimMove(++animCounter, slides(move)) else null
        if (settings.vibrate) hapticTick++
        playSound(
            when {
                record.isCheck -> SoundKind.CHECK
                record.captured != null -> SoundKind.CAPTURE
                else -> SoundKind.MOVE
            }
        )
        refresh()
        if (g.isOver) onGameEnded() else maybeComputerMove()
    }

    private fun slides(move: Move): List<Pair<Int, Int>> {
        val row = move.from / 8 * 8
        return when (move.castle) {
            Castle.KING_SIDE -> listOf(move.from to move.to, row + 7 to row + 5)
            Castle.QUEEN_SIDE -> listOf(move.from to move.to, row + 0 to row + 3)
            null -> listOf(move.from to move.to)
        }
    }

    // ------------------------------------------------------------------
    // The computer
    // ------------------------------------------------------------------

    private fun maybeComputerMove() {
        val g = game ?: return
        if (mode != Mode.COMPUTER || g.isOver || reviewIndex != null || screen != Screen.GAME) return
        if (g.turn == humanSide || aiJob?.isActive == true) return
        thinking = true
        refresh()
        val pos = g.position
        val lvl = level
        aiJob = viewModelScope.launch {
            delay(450)   // let the "thinking" state show, as in the web game
            val move = withContext(Dispatchers.Default) { Computer.chooseMove(pos, lvl) }
            thinking = false
            if (move != null && game === g && g.position === pos && !g.isOver && reviewIndex == null) {
                play(move, animate = true)
            } else {
                refresh()
            }
        }
    }

    private fun cancelComputer() {
        aiJob?.cancel()
        aiJob = null
        thinking = false
    }

    // ------------------------------------------------------------------
    // Take back, end game
    // ------------------------------------------------------------------

    fun undo() {
        val g = game ?: return
        if (ui?.canUndo != true) return
        gameOverJob?.cancel()
        gameOver = null
        if (mode == Mode.COMPUTER) {
            // Take back the computer's reply too, so it's your turn again.
            while (true) {
                val undone = g.undo() ?: break
                if (undone.side == humanSide) break
            }
        } else {
            g.undo()
        }
        clock.onUndo(g.positions.size)
        for (side in Side.entries) {
            if (clock.remaining(side, now()) >= ChessClock.WARN_TIME_MS) warned[side.ordinal] = false
        }
        selected = null
        promotion = null
        anim = null
        resumeClock()
        playSound(SoundKind.MOVE)
        refresh()
        maybeComputerMove()
    }

    fun endGameOptions(): EndGameOptions? {
        val g = game ?: return null
        if (g.isOver) return null
        return if (mode == Mode.COMPUTER) {
            EndGameOptions("Resign", "If you resign, the computer wins. You can still review the moves afterwards.", canDraw = false)
        } else {
            val mover = name(g.turn)
            EndGameOptions(
                "$mover resigns",
                "It's $mover's turn. Resign to give the game to ${name(g.turn.other)}, or agree a draw.",
                canDraw = true,
            )
        }
    }

    fun resign() {
        val g = game ?: return
        if (g.isOver) return
        val side = if (mode == Mode.COMPUTER) humanSide else g.turn
        stopEverythingForEnd()
        g.resign(side)
        onGameEnded()
    }

    fun agreeDraw() {
        val g = game ?: return
        if (g.isOver || mode != Mode.FRIEND) return
        stopEverythingForEnd()
        g.agreeDraw()
        onGameEnded()
    }

    private fun stopEverythingForEnd() {
        cancelComputer()
        autoJob?.cancel()
        promotion = null
        selected = null
        reviewIndex = null
    }

    private fun onGameEnded() {
        val g = game ?: return
        clock.pause(now())
        refresh()
        val result = g.result ?: return
        saveToHistory(g, result)
        gameOverJob?.cancel()
        gameOverJob = viewModelScope.launch {
            delay(500)
            if (g.result === result) {
                val info = describe(result, g)
                gameOver = info
                playSound(
                    when {
                        result is GameResult.Draw -> SoundKind.DRAW
                        info.celebrate -> SoundKind.WIN
                        else -> SoundKind.LOSE
                    }
                )
            }
        }
    }

    private fun describe(r: GameResult, g: Game): GameOverInfo {
        val moves = ceil(g.moves.size / 2.0).toInt()
        return when (r) {
            is GameResult.Draw -> GameOverInfo(
                title = "It’s a draw",
                detail = when (r.reason) {
                    DrawReason.STALEMATE -> "The side to move has no legal moves, but isn’t in check."
                    DrawReason.INSUFFICIENT_MATERIAL -> "Neither side has enough pieces left to checkmate."
                    DrawReason.FIFTY_MOVES -> "50 moves in a row passed with no capture and no pawn move."
                    DrawReason.REPETITION -> "The same position came up three times."
                    DrawReason.TIMEOUT_NO_MATERIAL -> "Time ran out, but the other side doesn’t have enough pieces left to checkmate."
                    DrawReason.AGREEMENT -> "You agreed to a draw."
                },
                winnerKing = null,
                celebrate = false,
            )
            is GameResult.Win -> {
                val winner = r.winner
                val loser = winner.other
                val humanLost = mode == Mode.COMPUTER && winner != humanSide
                val (title, detail) = when (r.reason) {
                    WinReason.TIME -> if (mode == Mode.COMPUTER) {
                        if (humanLost) "Out of time" to "Your clock ran out. Try a longer time control next time."
                        else "You win!" to "The computer ran out of time."
                    } else "${name(winner)} wins!" to "${name(loser)} ran out of time."
                    WinReason.RESIGNATION -> if (mode == Mode.COMPUTER) {
                        "You resigned" to "The computer wins this one. Review the moves to see where it turned."
                    } else "${name(winner)} wins!" to "${name(loser)} resigned."
                    WinReason.CHECKMATE -> if (mode == Mode.COMPUTER) {
                        if (humanLost) "The computer wins" to "Checkmate. Review the moves to see where it turned."
                        else "You win!" to "Checkmate in $moves moves against the ${level.label.lowercase()} computer."
                    } else "${name(winner)} wins!" to "Checkmate in $moves moves."
                }
                GameOverInfo(title, detail, Piece(PieceType.KING, winner), celebrate = !humanLost)
            }
        }
    }

    private fun saveToHistory(g: Game, result: GameResult) {
        if (replaying || recordedGame === g) return
        recordedGame = g
        val (winner, reason) = HistoryStore.resultOf(result)
        val computer = "Computer (${level.label})"
        history.add(
            GameRecord(
                endedAt = System.currentTimeMillis(),
                mode = mode,
                white = if (mode == Mode.COMPUTER) (if (humanSide == Side.WHITE) humanName else computer) else names.getValue(Side.WHITE),
                black = if (mode == Mode.COMPUTER) (if (humanSide == Side.BLACK) humanName else computer) else names.getValue(Side.BLACK),
                level = if (mode == Mode.COMPUTER) level else null,
                humanSide = if (mode == Mode.COMPUTER) humanSide else null,
                clock = clock.preset,
                winner = winner,
                reason = reason,
                moves = g.moves.map { it.move.uci },
            ),
        )
        historyGames = history.games
        leaderboard = history.leaderboard()
    }

    // ------------------------------------------------------------------
    // History
    // ------------------------------------------------------------------

    fun openHistory() {
        screen = Screen.HISTORY
    }

    fun closeHistory() {
        screen = Screen.NEW_GAME
    }

    fun clearHistory() {
        history.clear()
        historyGames = history.games
        leaderboard = history.leaderboard()
    }

    /** Open an old game in review mode, at the start, ready to step or auto-play through. */
    fun replay(record: GameRecord) {
        val g = HistoryStore.rebuild(record) ?: run { showToast("This game can't be replayed."); return }
        if (g.moves.isEmpty()) return
        aiJob?.cancel(); autoJob?.cancel(); gameOverJob?.cancel(); clockJob?.cancel()
        thinking = false
        gameOver = null
        promotion = null
        selected = null
        anim = null
        replaying = true
        mode = record.mode
        if (record.mode == Mode.COMPUTER) {
            level = record.level ?: Level.MEDIUM
            humanSide = record.humanSide ?: Side.WHITE
            humanName = record.name(humanSide)
        } else {
            names = mapOf(Side.WHITE to record.white, Side.BLACK to record.black)
        }
        game = g
        recordedGame = g
        clock = ChessClock(ClockPreset.OFF)   // clock times aren't kept in the history
        flipped = record.mode == Mode.COMPUTER && humanSide == Side.BLACK
        reviewIndex = null
        screen = Screen.GAME
        jumpTo(-1)
    }

    /** Leave a replayed game and go back to the history list. */
    private fun leaveReplay() {
        autoJob?.cancel()
        replaying = false
        game = null
        reviewIndex = null
        anim = null
        refresh()
        screen = Screen.HISTORY
    }

    fun dismissGameOver() {
        gameOver = null
    }

    fun reviewFromGameOver() {
        gameOver = null
        enterReview()
    }

    // ------------------------------------------------------------------
    // Clock
    // ------------------------------------------------------------------

    private fun startClockLoop() {
        clockJob?.cancel()
        if (!clock.enabled) return
        clockJob = viewModelScope.launch {
            while (isActive) {
                delay(100)
                tickClock()
            }
        }
    }

    private fun tickClock() {
        val side = clock.running ?: return
        val left = clock.remaining(side, now())
        if (left < ChessClock.WARN_TIME_MS && !warned[side.ordinal]) {
            warned[side.ordinal] = true
            playSound(SoundKind.LOW_TIME)
        }
        if (clock.flagged(now()) != null) flagFall(side) else refresh()
    }

    private fun flagFall(side: Side) {
        val g = game ?: return
        clock.setOutOfTime(side)
        stopEverythingForEnd()
        g.timeOut(side)
        onGameEnded()
    }

    /** Run the clock of the side to move, if a timed game is in progress and in view. */
    private fun resumeClock() {
        val g = game ?: return
        if (!clock.enabled || g.isOver || reviewIndex != null || g.moves.isEmpty() || hidden || screen != Screen.GAME) return
        clock.start(g.turn, now())
    }

    private fun pauseForMenu() {
        clock.pause(now())
        cancelComputer()
        autoJob?.cancel()
        refresh()
    }

    /** The app went to the background: stop the clock. */
    fun onAppHidden() {
        hidden = true
        clock.pause(now())
        refresh()
    }

    fun onAppShown() {
        hidden = false
        if (reviewIndex == null) resumeClock()
        refresh()
    }

    // ------------------------------------------------------------------
    // Review
    // ------------------------------------------------------------------

    fun enterReview() {
        val g = game ?: return
        if (g.moves.isEmpty()) return
        jumpTo(g.moves.lastIndex)
    }

    fun exitReview() {
        if (replaying) { leaveReplay(); return }
        if (reviewIndex == null) return
        autoJob?.cancel()
        reviewIndex = null
        anim = null
        refresh()
        resumeClock()
        maybeComputerMove()
    }

    fun jumpTo(index: Int, animate: Boolean = false) {
        val g = game ?: return
        if (g.moves.isEmpty()) return
        if (reviewIndex == null) {
            clock.pause(now())   // the clock waits while you look back
            cancelComputer()
            selected = null
            promotion = null
        }
        val idx = index.coerceIn(-1, g.moves.lastIndex)
        val stepForward = idx == (reviewIndex ?: g.moves.lastIndex) + 1
        reviewIndex = idx
        anim = if (animate && stepForward && idx >= 0) AnimMove(++animCounter, slides(g.moves[idx].move)) else null
        if (anim != null) playSound(if (g.moves[idx].captured != null) SoundKind.CAPTURE else SoundKind.MOVE)
        refresh()
    }

    fun reviewFirst() { autoJob?.cancel(); jumpTo(-1) }

    fun reviewPrev() {
        autoJob?.cancel()
        val g = game ?: return
        val idx = reviewIndex
        if (idx == null) jumpTo(g.moves.lastIndex - 1) else if (idx > -1) jumpTo(idx - 1)
    }

    fun reviewNext() {
        autoJob?.cancel()
        val g = game ?: return
        val idx = reviewIndex ?: return
        if (idx < g.moves.lastIndex) jumpTo(idx + 1, animate = true) else if (!replaying) exitReview()
    }

    fun reviewLast() {
        autoJob?.cancel()
        val g = game ?: return
        if (reviewIndex != null) jumpTo(g.moves.lastIndex)
    }

    fun toggleAutoPlay() {
        val g = game ?: return
        if (autoJob?.isActive == true) {
            autoJob?.cancel()
            refresh()
            return
        }
        if (g.moves.isEmpty()) return
        jumpTo(-1)
        autoJob = viewModelScope.launch {
            refresh()
            while (isActive) {
                delay(900)
                val idx = reviewIndex ?: break
                if (idx >= g.moves.lastIndex) break
                jumpTo(idx + 1, animate = true)
            }
        }
        autoJob?.invokeOnCompletion { viewModelScope.launch { refresh() } }
    }

    // ------------------------------------------------------------------
    // Board and settings
    // ------------------------------------------------------------------

    fun flip() {
        flipped = !flipped
        anim = null
        refresh()
    }

    fun updateSettings(change: (Settings) -> Settings) {
        settings = change(settings)
        prefs.saveSettings(settings)
        refresh()
    }

    private fun showToast(text: String) {
        toastJob?.cancel()
        toast = text
        toastJob = viewModelScope.launch {
            delay(2600)
            toast = null
        }
    }

    private fun playSound(kind: SoundKind) {
        if (settings.sound) sound.play(kind)
    }

    // ------------------------------------------------------------------
    // Building the screen state
    // ------------------------------------------------------------------

    private fun refresh() {
        val g = game ?: run { ui = null; return }
        val reviewing = reviewIndex != null
        val shownIndex = reviewIndex ?: g.moves.lastIndex
        val pos = g.positions[shownIndex + 1]
        val last = if (shownIndex >= 0) g.moves[shownIndex].move.let { it.from to it.to } else null
        val check = if (pos.inCheck()) pos.kingSquare(pos.turn) else null
        val sel = selected
        val targets = if (sel != null && settings.showLegalMoves && !reviewing) {
            pos.legalMoves().filter { it.from == sel }.map { it.to }.toSet()
        } else emptySet()
        val bottomSide = if (flipped) Side.BLACK else Side.WHITE
        val canUndo = !g.isOver && !reviewing && !thinking && g.moves.isNotEmpty() &&
            (mode == Mode.FRIEND || g.moves.any { it.side == humanSide })

        ui = GameUi(
            position = pos,
            lastMove = last,
            checkSquare = check,
            selected = if (reviewing) null else sel,
            targets = targets,
            flipped = flipped,
            moves = g.moves.map { it.san },
            currentIndex = shownIndex,
            reviewing = reviewing,
            autoPlaying = autoJob?.isActive == true,
            top = player(g, bottomSide.other, reviewing),
            bottom = player(g, bottomSide, reviewing),
            canUndo = canUndo,
            canReview = g.moves.isNotEmpty(),
            canEndGame = !g.isOver,
            result = g.result,
            thinking = thinking,
            interactive = canHumanMove(),
            anim = anim,
        )
    }

    private fun player(g: Game, side: Side, reviewing: Boolean): PlayerInfo {
        val live = !g.isOver && !reviewing
        val toMove = live && g.turn == side
        val sub = when {
            mode == Mode.COMPUTER && side != humanSide ->
                if (thinking) "Thinking…" else "${level.label} · ${side.label}"
            mode == Mode.COMPUTER -> if (toMove) "${side.label} · your move" else side.label
            else -> if (toMove) "${side.label} · to move" else side.label
        }
        val captured = g.capturedBy(side).sortedByDescending { it.type.value }
        val lead = (captured.sumOf { it.type.value } - g.capturedBy(side.other).sumOf { it.type.value }) / 100
        var clockText: String? = null
        var low = false
        if (clock.enabled) {
            val ms = if (reviewing) {
                val (w, b) = clock.timesAt((reviewIndex ?: 0) + 1)
                if (side == Side.WHITE) w else b
            } else clock.remaining(side, now())
            clockText = ChessClock.format(ms)
            low = ms < ChessClock.LOW_TIME_MS
        }
        return PlayerInfo(
            side = side,
            name = name(side),
            sub = sub,
            captured = captured,
            advantage = lead.coerceAtLeast(0),
            clock = clockText,
            clockLow = low,
            clockRunning = clock.running == side,
            active = toMove,
        )
    }

    override fun onCleared() {
        sound.release()
    }
}
