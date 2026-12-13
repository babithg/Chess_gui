package com.chessgui.engine

enum class WinReason { CHECKMATE, TIME, RESIGNATION }

enum class DrawReason { STALEMATE, INSUFFICIENT_MATERIAL, FIFTY_MOVES, REPETITION, TIMEOUT_NO_MATERIAL, AGREEMENT }

sealed interface GameResult {
    data class Win(val winner: Side, val reason: WinReason) : GameResult
    data class Draw(val reason: DrawReason) : GameResult
}

/** One move played in a game, with what the move list and the captured-pieces rows need. */
data class MoveRecord(
    val move: Move,
    val san: String,
    val piece: Piece,
    val captured: Piece?,
) {
    val side: Side get() = piece.side
    val isCheck: Boolean get() = san.endsWith('+') || san.endsWith('#')
}

/**
 * A game: the list of positions and moves, and its result once it ends.
 * Detects checkmate, stalemate, insufficient material, the 50-move rule and threefold
 * repetition, like checkGameEnd() in chess.js, and also handles resigning, agreed draws
 * and running out of time.
 */
class Game(start: Position = Position.initial()) {
    private val positionList = mutableListOf(start)
    private val moveList = mutableListOf<MoveRecord>()

    /** positions[0] is the start; positions[i + 1] is the position after moves[i]. */
    val positions: List<Position> get() = positionList
    val moves: List<MoveRecord> get() = moveList

    var result: GameResult? = null
        private set

    val position: Position get() = positionList.last()
    val turn: Side get() = position.turn
    val isOver: Boolean get() = result != null

    fun legalMoves(): List<Move> = if (isOver) emptyList() else position.legalMoves()

    /** Play a legal move. Returns the record, or throws if the move is not legal now. */
    fun play(move: Move): MoveRecord {
        check(!isOver) { "The game is over" }
        val before = position
        require(move in before.legalMoves()) { "Illegal move $move in ${before.toFen()}" }
        val record = MoveRecord(
            move = move,
            san = Notation.san(before, move),
            piece = before[move.from]!!,
            captured = before.capturedBy(move),
        )
        positionList += before.play(move)
        moveList += record
        result = detectResult()
        return record
    }

    /** Take back the last move. Returns it, or null when there is nothing to take back. */
    fun undo(): MoveRecord? {
        if (moveList.isEmpty()) return null
        positionList.removeAt(positionList.lastIndex)
        val undone = moveList.removeAt(moveList.lastIndex)
        result = null
        return undone
    }

    fun resign(side: Side) {
        if (!isOver) result = GameResult.Win(side.other, WinReason.RESIGNATION)
    }

    fun agreeDraw() {
        if (!isOver) result = GameResult.Draw(DrawReason.AGREEMENT)
    }

    /** [side]'s clock ran out: a loss, or a draw when the opponent can't possibly checkmate. */
    fun timeOut(side: Side) {
        if (isOver) return
        result = if (position.hasMatingMaterial(side.other)) GameResult.Win(side.other, WinReason.TIME)
        else GameResult.Draw(DrawReason.TIMEOUT_NO_MATERIAL)
    }

    /** Pieces [side] has captured so far, in the order they were taken. */
    fun capturedBy(side: Side): List<Piece> = moveList.filter { it.side == side }.mapNotNull { it.captured }

    private fun detectResult(): GameResult? {
        val pos = position
        if (pos.legalMoves().isEmpty()) {
            return if (pos.inCheck()) GameResult.Win(pos.turn.other, WinReason.CHECKMATE)
            else GameResult.Draw(DrawReason.STALEMATE)
        }
        if (pos.isInsufficientMaterial()) return GameResult.Draw(DrawReason.INSUFFICIENT_MATERIAL)
        if (pos.halfMoveClock >= 100) return GameResult.Draw(DrawReason.FIFTY_MOVES)
        val key = pos.repetitionKey()
        if (positionList.count { it.repetitionKey() == key } >= 3) return GameResult.Draw(DrawReason.REPETITION)
        return null
    }
}
