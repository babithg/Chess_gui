package com.chessgui.engine

/**
 * An immutable chess position: the pieces, the side to move, castling rights,
 * the en passant target square, and the move counters.
 *
 * Ported from the rules in chess.js (move generation, attack detection, castling,
 * en passant and promotion), with the same board indexing.
 */
class Position private constructor(
    private val board: Array<Piece?>,
    val turn: Side,
    val castling: CastlingRights,
    /** Square a pawn can capture onto en passant, or null. */
    val enPassant: Int?,
    /** Half-moves since the last capture or pawn move (for the 50-move rule). */
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
) {
    operator fun get(sq: Int): Piece? = board[sq]

    /** All occupied squares with their pieces. */
    fun pieces(): List<Pair<Int, Piece>> =
        board.indices.mapNotNull { sq -> board[sq]?.let { sq to it } }

    // ------------------------------------------------------------------
    // Attacks and check
    // ------------------------------------------------------------------

    /** Is [sq] attacked by any piece of [by]? */
    fun isAttacked(sq: Int, by: Side): Boolean {
        val row = Squares.row(sq)
        val col = Squares.col(sq)

        // Pawns: a white pawn attacks upwards (towards row 0), so it sits one row below the target.
        val pawnRow = if (by == Side.WHITE) row + 1 else row - 1
        for (dc in intArrayOf(-1, 1)) {
            if (isPiece(pawnRow, col + dc, by, PieceType.PAWN)) return true
        }
        for ((dr, dc) in KNIGHT_STEPS) {
            if (isPiece(row + dr, col + dc, by, PieceType.KNIGHT)) return true
        }
        for ((dr, dc) in KING_STEPS) {
            if (isPiece(row + dr, col + dc, by, PieceType.KING)) return true
        }
        if (slidingAttack(row, col, by, DIAGONALS, PieceType.BISHOP)) return true
        if (slidingAttack(row, col, by, STRAIGHTS, PieceType.ROOK)) return true
        return false
    }

    private fun isPiece(r: Int, c: Int, side: Side, type: PieceType): Boolean {
        if (!inBounds(r, c)) return false
        val p = board[Squares.of(r, c)] ?: return false
        return p.side == side && p.type == type
    }

    private fun slidingAttack(row: Int, col: Int, by: Side, dirs: Array<IntArray>, type: PieceType): Boolean {
        for ((dr, dc) in dirs) {
            var r = row + dr
            var c = col + dc
            while (inBounds(r, c)) {
                val p = board[Squares.of(r, c)]
                if (p != null) {
                    if (p.side == by && (p.type == type || p.type == PieceType.QUEEN)) return true
                    break
                }
                r += dr
                c += dc
            }
        }
        return false
    }

    fun kingSquare(side: Side): Int? =
        board.indices.firstOrNull { board[it]?.let { p -> p.type == PieceType.KING && p.side == side } == true }

    fun inCheck(side: Side = turn): Boolean {
        val k = kingSquare(side) ?: return false
        return isAttacked(k, side.other)
    }

    // ------------------------------------------------------------------
    // Move generation
    // ------------------------------------------------------------------

    /** Moves that follow the piece rules but may leave the own king in check. */
    fun pseudoLegalMoves(): List<Move> {
        val moves = ArrayList<Move>(48)
        val side = turn
        val dir = if (side == Side.WHITE) -1 else 1
        val startRow = if (side == Side.WHITE) 6 else 1
        val promoRow = if (side == Side.WHITE) 0 else 7

        for (sq in 0 until 64) {
            val p = board[sq] ?: continue
            if (p.side != side) continue
            val r = Squares.row(sq)
            val c = Squares.col(sq)
            when (p.type) {
                PieceType.PAWN -> {
                    fun addPawn(to: Int, enPassant: Boolean = false) {
                        if (Squares.row(to) == promoRow) {
                            for (promo in PROMOTIONS) moves += Move(sq, to, promotion = promo)
                        } else {
                            moves += Move(sq, to, enPassant = enPassant)
                        }
                    }
                    val one = r + dir
                    if (inBounds(one, c) && board[Squares.of(one, c)] == null) {
                        addPawn(Squares.of(one, c))
                        val two = r + 2 * dir
                        if (r == startRow && board[Squares.of(two, c)] == null) {
                            moves += Move(sq, Squares.of(two, c))
                        }
                    }
                    for (dc in intArrayOf(-1, 1)) {
                        val nr = r + dir
                        val nc = c + dc
                        if (!inBounds(nr, nc)) continue
                        val to = Squares.of(nr, nc)
                        val target = board[to]
                        if (target != null && target.side != side) addPawn(to)
                        else if (target == null && enPassant == to) addPawn(to, enPassant = true)
                    }
                }
                PieceType.KNIGHT -> addSteps(moves, sq, r, c, KNIGHT_STEPS)
                PieceType.BISHOP -> addSlides(moves, sq, r, c, DIAGONALS)
                PieceType.ROOK -> addSlides(moves, sq, r, c, STRAIGHTS)
                PieceType.QUEEN -> {
                    addSlides(moves, sq, r, c, DIAGONALS)
                    addSlides(moves, sq, r, c, STRAIGHTS)
                }
                PieceType.KING -> {
                    addSteps(moves, sq, r, c, KING_STEPS)
                    addCastles(moves, sq, side)
                }
            }
        }
        return moves
    }

    private fun addSteps(moves: MutableList<Move>, from: Int, r: Int, c: Int, steps: Array<IntArray>) {
        for ((dr, dc) in steps) {
            val nr = r + dr
            val nc = c + dc
            if (!inBounds(nr, nc)) continue
            val to = Squares.of(nr, nc)
            val target = board[to]
            if (target == null || target.side != turn) moves += Move(from, to)
        }
    }

    private fun addSlides(moves: MutableList<Move>, from: Int, r: Int, c: Int, dirs: Array<IntArray>) {
        for ((dr, dc) in dirs) {
            var nr = r + dr
            var nc = c + dc
            while (inBounds(nr, nc)) {
                val to = Squares.of(nr, nc)
                val target = board[to]
                if (target == null) {
                    moves += Move(from, to)
                } else {
                    if (target.side != turn) moves += Move(from, to)
                    break
                }
                nr += dr
                nc += dc
            }
        }
    }

    private fun addCastles(moves: MutableList<Move>, from: Int, side: Side) {
        val row = if (side == Side.WHITE) 7 else 0
        if (from != Squares.of(row, 4)) return
        val rook = Piece(PieceType.ROOK, side)
        if (castling.kingSide(side) &&
            board[Squares.of(row, 5)] == null && board[Squares.of(row, 6)] == null &&
            board[Squares.of(row, 7)] == rook
        ) {
            moves += Move(from, Squares.of(row, 6), castle = Castle.KING_SIDE)
        }
        if (castling.queenSide(side) &&
            board[Squares.of(row, 3)] == null && board[Squares.of(row, 2)] == null &&
            board[Squares.of(row, 1)] == null && board[Squares.of(row, 0)] == rook
        ) {
            moves += Move(from, Squares.of(row, 2), castle = Castle.QUEEN_SIDE)
        }
    }

    /** Is this pseudo-legal move actually legal (own king safe, castling rules met)? */
    private fun isLegal(move: Move): Boolean {
        if (move.castle != null) {
            val row = Squares.row(move.from)
            val opp = turn.other
            // No castling out of, through, or into check.
            if (isAttacked(Squares.of(row, 4), opp)) return false
            val path = if (move.castle == Castle.KING_SIDE) intArrayOf(5, 6) else intArrayOf(3, 2)
            for (c in path) if (isAttacked(Squares.of(row, c), opp)) return false
        }
        return !play(move).inCheck(turn)
    }

    private var legalCache: List<Move>? = null

    /** All legal moves for the side to move. Promotions appear once per piece choice. */
    fun legalMoves(): List<Move> =
        legalCache ?: pseudoLegalMoves().filter(::isLegal).also { legalCache = it }

    fun isCheckmate(): Boolean = inCheck() && legalMoves().isEmpty()
    fun isStalemate(): Boolean = !inCheck() && legalMoves().isEmpty()

    // ------------------------------------------------------------------
    // Making moves
    // ------------------------------------------------------------------

    /** The position after [move]. The move is assumed to be at least pseudo-legal. */
    fun play(move: Move): Position {
        val b = board.copyOf()
        val piece = requireNotNull(b[move.from]) { "No piece on ${Squares.name(move.from)}" }
        val captured = b[move.to]
        b[move.to] = piece
        b[move.from] = null

        if (move.enPassant) {
            val capSq = move.to + if (piece.side == Side.WHITE) 8 else -8
            b[capSq] = null
        }
        when (move.castle) {
            Castle.KING_SIDE -> {
                val row = Squares.row(move.from) * 8
                b[row + 5] = b[row + 7]; b[row + 7] = null
            }
            Castle.QUEEN_SIDE -> {
                val row = Squares.row(move.from) * 8
                b[row + 3] = b[row + 0]; b[row + 0] = null
            }
            null -> Unit
        }
        if (move.promotion != null) b[move.to] = Piece(move.promotion, piece.side)

        val ep = if (piece.type == PieceType.PAWN && kotlin.math.abs(move.to - move.from) == 16)
            (move.from + move.to) / 2 else null

        var rights = castling
        if (piece.type == PieceType.KING) {
            rights = if (piece.side == Side.WHITE)
                rights.copy(whiteKingSide = false, whiteQueenSide = false)
            else
                rights.copy(blackKingSide = false, blackQueenSide = false)
        }
        // A rook leaving its corner, or anything landing on a corner, ends that castling right.
        for (sq in intArrayOf(move.from, move.to)) {
            rights = when (sq) {
                A1 -> rights.copy(whiteQueenSide = false)
                H1 -> rights.copy(whiteKingSide = false)
                A8 -> rights.copy(blackQueenSide = false)
                H8 -> rights.copy(blackKingSide = false)
                else -> rights
            }
        }

        val resetClock = piece.type == PieceType.PAWN || captured != null || move.enPassant
        return Position(
            board = b,
            turn = turn.other,
            castling = rights,
            enPassant = ep,
            halfMoveClock = if (resetClock) 0 else halfMoveClock + 1,
            fullMoveNumber = if (turn == Side.BLACK) fullMoveNumber + 1 else fullMoveNumber,
        )
    }

    /** The piece a move would capture (including en passant), or null. */
    fun capturedBy(move: Move): Piece? =
        if (move.enPassant) board[move.to + if (turn == Side.WHITE) 8 else -8] else board[move.to]

    /** Find the legal move matching from/to (and promotion, defaulting to a queen). */
    fun findMove(from: Int, to: Int, promotion: PieceType? = null): Move? {
        val candidates = legalMoves().filter { it.from == from && it.to == to }
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates[0]
        return candidates.firstOrNull { it.promotion == (promotion ?: PieceType.QUEEN) }
    }

    // ------------------------------------------------------------------
    // Draw rules
    // ------------------------------------------------------------------

    /**
     * Key for threefold repetition: pieces, side to move, castling rights, and the en passant
     * square only when an en passant capture is actually possible (FIDE rule).
     */
    fun repetitionKey(): String = buildString {
        for (p in board) append(p?.fenChar ?: '.')
        append(if (turn == Side.WHITE) 'w' else 'b')
        append(castling.fen)
        if (enPassant != null && legalMoves().any { it.enPassant }) append(Squares.name(enPassant))
    }

    /** Neither side can possibly checkmate: K v K, K v K+minor, K+B v K+B with same-colour bishops. */
    fun isInsufficientMaterial(): Boolean {
        val others = pieces().filter { it.second.type != PieceType.KING }
        if (others.isEmpty()) return true
        if (others.size == 1) {
            val t = others[0].second.type
            return t == PieceType.BISHOP || t == PieceType.KNIGHT
        }
        if (others.size == 2 && others.all { it.second.type == PieceType.BISHOP } &&
            others[0].second.side != others[1].second.side
        ) {
            return Squares.isLight(others[0].first) == Squares.isLight(others[1].first)
        }
        return false
    }

    /** Can [side] still deliver checkmate? Used when the other side runs out of time. */
    fun hasMatingMaterial(side: Side): Boolean {
        val own = pieces().filter { it.second.side == side && it.second.type != PieceType.KING }
        if (own.isEmpty()) return false
        if (own.size == 1 && (own[0].second.type == PieceType.BISHOP || own[0].second.type == PieceType.KNIGHT)) return false
        return true
    }

    // ------------------------------------------------------------------
    // FEN
    // ------------------------------------------------------------------

    fun toFen(): String = buildString {
        for (row in 0 until 8) {
            var empty = 0
            for (col in 0 until 8) {
                val p = board[Squares.of(row, col)]
                if (p == null) empty++ else {
                    if (empty > 0) { append(empty); empty = 0 }
                    append(p.fenChar)
                }
            }
            if (empty > 0) append(empty)
            if (row < 7) append('/')
        }
        append(if (turn == Side.WHITE) " w " else " b ")
        append(castling.fen)
        append(' ')
        append(enPassant?.let { Squares.name(it) } ?: "-")
        append(' ').append(halfMoveClock).append(' ').append(fullMoveNumber)
    }

    override fun toString(): String = toFen()

    companion object {
        private val KNIGHT_STEPS = arrayOf(
            intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
            intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1),
        )
        private val KING_STEPS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 0), intArrayOf(-1, 1), intArrayOf(0, -1),
            intArrayOf(0, 1), intArrayOf(1, -1), intArrayOf(1, 0), intArrayOf(1, 1),
        )
        private val DIAGONALS = arrayOf(intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1))
        private val STRAIGHTS = arrayOf(intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1))
        private val PROMOTIONS = arrayOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

        private const val A8 = 0
        private const val H8 = 7
        private const val A1 = 56
        private const val H1 = 63

        private fun inBounds(r: Int, c: Int) = r in 0..7 && c in 0..7

        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun initial(): Position = fromFen(START_FEN)

        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 2) { "Bad FEN: $fen" }
            val board = arrayOfNulls<Piece>(64)
            val rows = parts[0].split('/')
            require(rows.size == 8) { "Bad FEN board: $fen" }
            for ((row, text) in rows.withIndex()) {
                var col = 0
                for (ch in text) {
                    if (ch.isDigit()) {
                        col += ch.digitToInt()
                    } else {
                        val type = requireNotNull(PieceType.fromLetter(ch)) { "Bad FEN piece '$ch'" }
                        val side = if (ch.isUpperCase()) Side.WHITE else Side.BLACK
                        require(col < 8) { "Bad FEN row: $text" }
                        board[Squares.of(row, col)] = Piece(type, side)
                        col++
                    }
                }
                require(col == 8) { "Bad FEN row: $text" }
            }
            val turn = if (parts[1] == "b") Side.BLACK else Side.WHITE
            val c = parts.getOrElse(2) { "-" }
            val rights = CastlingRights('K' in c, 'Q' in c, 'k' in c, 'q' in c)
            val ep = parts.getOrElse(3) { "-" }.let { if (it == "-") null else Squares.parse(it) }
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return Position(board, turn, rights, ep, half, full)
        }
    }
}
