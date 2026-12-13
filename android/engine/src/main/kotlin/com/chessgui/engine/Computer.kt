package com.chessgui.engine

import kotlin.random.Random

/**
 * Computer strengths, matching AI_LEVELS in chess.js: the search depth after the root move,
 * and how much random noise (in centipawns) is added to each root move's score.
 */
enum class Level(val label: String, val depth: Int, val noise: Int) {
    EASY("Easy", 0, 90),
    MEDIUM("Medium", 1, 20),
    HARD("Hard", 2, 0),
}

/**
 * The computer opponent: minimax with alpha-beta pruning, scoring positions by material
 * plus piece-square tables (ported from chess.js). Scores are from White's point of view.
 */
object Computer {
    private const val MATE = 100_000

    /** Pick a move for the side to move, or null if it has none. Always promotes to a queen. */
    fun chooseMove(position: Position, level: Level, random: Random = Random.Default): Move? {
        val moves = position.legalMoves().filter { it.promotion == null || it.promotion == PieceType.QUEEN }
        if (moves.isEmpty()) return null
        val maximizing = position.turn == Side.WHITE
        var best: Move? = null
        var bestScore = if (maximizing) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
        for (move in ordered(position, moves)) {
            val score = search(position.play(move), level.depth, Int.MIN_VALUE, Int.MAX_VALUE, ply = 1) +
                (random.nextDouble() * 2 - 1) * level.noise
            if (if (maximizing) score > bestScore else score < bestScore) {
                bestScore = score
                best = move
            }
        }
        return best
    }

    private fun search(pos: Position, depth: Int, alphaIn: Int, betaIn: Int, ply: Int): Int {
        val moves = pos.legalMoves()
        if (moves.isEmpty()) {
            // Mated: the side to move loses. Prefer quicker mates, and slower defeats.
            return if (pos.inCheck()) {
                if (pos.turn == Side.WHITE) -MATE + ply else MATE - ply
            } else 0
        }
        if (depth == 0) return evaluate(pos)

        var alpha = alphaIn
        var beta = betaIn
        if (pos.turn == Side.WHITE) {
            var best = Int.MIN_VALUE
            for (m in ordered(pos, moves)) {
                val s = search(pos.play(m), depth - 1, alpha, beta, ply + 1)
                if (s > best) best = s
                if (s > alpha) alpha = s
                if (beta <= alpha) break
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (m in ordered(pos, moves)) {
                val s = search(pos.play(m), depth - 1, alpha, beta, ply + 1)
                if (s < best) best = s
                if (s < beta) beta = s
                if (beta <= alpha) break
            }
            return best
        }
    }

    /** Captures first (as in chess.js), so alpha-beta cuts off sooner. */
    private fun ordered(pos: Position, moves: List<Move>): List<Move> =
        moves.sortedByDescending { if (pos.capturedBy(it) != null) 1 else 0 }

    /** Material plus piece-square bonuses, positive when White is better. */
    fun evaluate(pos: Position): Int {
        var score = 0
        for ((sq, p) in pos.pieces()) {
            // Tables are written from White's side; mirror the row for Black.
            val idx = if (p.side == Side.WHITE) sq else (7 - Squares.row(sq)) * 8 + Squares.col(sq)
            val v = p.type.value + PST.getValue(p.type)[idx]
            score += if (p.side == Side.WHITE) v else -v
        }
        return score
    }

    private val PST: Map<PieceType, IntArray> = mapOf(
        PieceType.PAWN to intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            50, 50, 50, 50, 50, 50, 50, 50,
            10, 10, 20, 30, 30, 20, 10, 10,
            5, 5, 10, 25, 25, 10, 5, 5,
            0, 0, 0, 20, 20, 0, 0, 0,
            5, -5, -10, 0, 0, -10, -5, 5,
            5, 10, 10, -20, -20, 10, 10, 5,
            0, 0, 0, 0, 0, 0, 0, 0,
        ),
        PieceType.KNIGHT to intArrayOf(
            -50, -40, -30, -30, -30, -30, -40, -50,
            -40, -20, 0, 0, 0, 0, -20, -40,
            -30, 0, 10, 15, 15, 10, 0, -30,
            -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30,
            -30, 5, 10, 15, 15, 10, 5, -30,
            -40, -20, 0, 5, 5, 0, -20, -40,
            -50, -40, -30, -30, -30, -30, -40, -50,
        ),
        PieceType.BISHOP to intArrayOf(
            -20, -10, -10, -10, -10, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 10, 10, 10, 10, 0, -10,
            -10, 5, 5, 10, 10, 5, 5, -10,
            -10, 0, 10, 10, 10, 10, 0, -10,
            -10, 10, 10, 10, 10, 10, 10, -10,
            -10, 5, 0, 0, 0, 0, 5, -10,
            -20, -10, -10, -10, -10, -10, -10, -20,
        ),
        PieceType.ROOK to intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            5, 10, 10, 10, 10, 10, 10, 5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            0, 0, 0, 5, 5, 0, 0, 0,
        ),
        PieceType.QUEEN to intArrayOf(
            -20, -10, -10, -5, -5, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 5, 5, 5, 0, -10,
            -5, 0, 5, 5, 5, 5, 0, -5,
            0, 0, 5, 5, 5, 5, 0, -5,
            -10, 5, 5, 5, 5, 5, 0, -10,
            -10, 0, 5, 0, 0, 0, 0, -10,
            -20, -10, -10, -5, -5, -10, -10, -20,
        ),
        PieceType.KING to intArrayOf(
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -20, -30, -30, -40, -40, -30, -30, -20,
            -10, -20, -20, -20, -20, -20, -20, -10,
            20, 20, 0, 0, 0, 0, 20, 20,
            20, 30, 10, 0, 0, 10, 30, 20,
        ),
    )
}
