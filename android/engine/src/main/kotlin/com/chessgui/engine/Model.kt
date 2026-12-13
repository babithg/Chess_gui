package com.chessgui.engine

/** The two sides. */
enum class Side {
    WHITE, BLACK;

    val other: Side get() = if (this == WHITE) BLACK else WHITE
    val label: String get() = if (this == WHITE) "White" else "Black"
}

/** Piece kinds, with their material value in centipawns (as in the web game). */
enum class PieceType(val letter: Char, val value: Int) {
    PAWN('P', 100),
    KNIGHT('N', 320),
    BISHOP('B', 330),
    ROOK('R', 500),
    QUEEN('Q', 900),
    KING('K', 20000);

    companion object {
        fun fromLetter(c: Char): PieceType? = entries.firstOrNull { it.letter == c.uppercaseChar() }
    }
}

data class Piece(val type: PieceType, val side: Side) {
    /** FEN letter: upper case for White, lower case for Black. */
    val fenChar: Char get() = if (side == Side.WHITE) type.letter else type.letter.lowercaseChar()
}

/**
 * Squares are numbered 0..63 the same way the web game indexes its board:
 * row 0 is rank 8 (Black's back rank), row 7 is rank 1; column 0 is the a-file.
 */
object Squares {
    const val FILES = "abcdefgh"

    fun of(row: Int, col: Int): Int = row * 8 + col
    fun row(sq: Int): Int = sq / 8
    fun col(sq: Int): Int = sq % 8
    fun name(sq: Int): String = "${FILES[col(sq)]}${8 - row(sq)}"

    /** "e4" -> square index. */
    fun parse(name: String): Int {
        require(name.length == 2) { "Bad square: $name" }
        val col = FILES.indexOf(name[0])
        val rank = name[1].digitToIntOrNull() ?: -1
        require(col >= 0 && rank in 1..8) { "Bad square: $name" }
        return of(8 - rank, col)
    }

    fun isLight(sq: Int): Boolean = (row(sq) + col(sq)) % 2 == 0
}

enum class Castle { KING_SIDE, QUEEN_SIDE }

data class Move(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null,
    val castle: Castle? = null,
    val enPassant: Boolean = false,
) {
    /** Long algebraic form, e.g. "e2e4" or "e7e8q". */
    val uci: String
        get() = Squares.name(from) + Squares.name(to) + (promotion?.letter?.lowercaseChar() ?: "")

    override fun toString(): String = uci
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true,
) {
    fun kingSide(side: Side) = if (side == Side.WHITE) whiteKingSide else blackKingSide
    fun queenSide(side: Side) = if (side == Side.WHITE) whiteQueenSide else blackQueenSide

    val fen: String
        get() = buildString {
            if (whiteKingSide) append('K')
            if (whiteQueenSide) append('Q')
            if (blackKingSide) append('k')
            if (blackQueenSide) append('q')
        }.ifEmpty { "-" }

    companion object {
        val NONE = CastlingRights(false, false, false, false)
    }
}
