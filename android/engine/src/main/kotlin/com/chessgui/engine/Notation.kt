package com.chessgui.engine

/** Standard algebraic notation (SAN), e.g. "Nf3", "exd5", "O-O", "e8=Q+", "Qxf7#". */
object Notation {

    /** SAN for [move] played from [position]. The move must be legal there. */
    fun san(position: Position, move: Move): String {
        val base = when (move.castle) {
            Castle.KING_SIDE -> "O-O"
            Castle.QUEEN_SIDE -> "O-O-O"
            null -> body(position, move)
        }
        val after = position.play(move)
        return when {
            after.isCheckmate() -> "$base#"
            after.inCheck() -> "$base+"
            else -> base
        }
    }

    private fun body(position: Position, move: Move): String {
        val piece = requireNotNull(position[move.from])
        val capture = position.capturedBy(move) != null
        val sb = StringBuilder()
        if (piece.type == PieceType.PAWN) {
            if (capture) sb.append(Squares.FILES[Squares.col(move.from)])
        } else {
            sb.append(piece.type.letter)
            sb.append(disambiguation(position, move, piece))
        }
        if (capture) sb.append('x')
        sb.append(Squares.name(move.to))
        move.promotion?.let { sb.append('=').append(it.letter) }
        return sb.toString()
    }

    /** File, rank or both, when another piece of the same kind can also reach the square. */
    private fun disambiguation(position: Position, move: Move, piece: Piece): String {
        val rivals = position.legalMoves()
            .filter { it.to == move.to && it.from != move.from && position[it.from] == piece }
            .map { it.from }
            .distinct()
        if (rivals.isEmpty()) return ""
        val sameFile = rivals.any { Squares.col(it) == Squares.col(move.from) }
        val sameRank = rivals.any { Squares.row(it) == Squares.row(move.from) }
        val name = Squares.name(move.from)
        return when {
            !sameFile -> name.substring(0, 1)
            !sameRank -> name.substring(1, 2)
            else -> name
        }
    }

    /** Find the legal move with this SAN in [position] (check/mate marks optional). Handy for tests. */
    fun parse(position: Position, san: String): Move? {
        val wanted = san.trimEnd('+', '#', '!', '?')
        return position.legalMoves().firstOrNull { san(position, it).trimEnd('+', '#') == wanted }
    }
}
