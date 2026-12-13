package com.chessgui.engine

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Perft: count every legal move sequence to a fixed depth and compare with published totals.
 * A mismatch means a bug in move generation (castling, en passant, promotion, pins, checks).
 * Reference numbers: https://www.chessprogramming.org/Perft_Results
 */
class PerftTest {

    private fun perft(pos: Position, depth: Int): Long {
        if (depth == 0) return 1
        val moves = pos.legalMoves()
        if (depth == 1) return moves.size.toLong()
        return moves.sumOf { perft(pos.play(it), depth - 1) }
    }

    private fun check(fen: String, vararg expected: Long) {
        val pos = Position.fromFen(fen)
        expected.forEachIndexed { i, want ->
            assertEquals(want, perft(pos, i + 1), "perft(${i + 1}) for $fen")
        }
    }

    @Test fun startPosition() = check(Position.START_FEN, 20, 400, 8_902, 197_281)

    @Test fun kiwipete() = check(
        "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
        48, 2_039, 97_862,
    )

    @Test fun endgameWithEnPassantPins() = check("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", 14, 191, 2_812, 43_238)

    @Test fun promotionsAndCastlingRights() = check(
        "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1",
        6, 264, 9_467,
    )

    @Test fun position5() = check("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8", 44, 1_486, 62_379)
}
