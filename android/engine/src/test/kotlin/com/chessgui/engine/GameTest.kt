package com.chessgui.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameTest {

    private fun Game.playSan(vararg sans: String) {
        for (s in sans) play(requireNotNull(Notation.parse(position, s)) { "No move $s in ${position.toFen()}" })
    }

    // --- Notation ---------------------------------------------------------

    @Test fun sanForOpeningAndCastling() {
        val g = Game()
        g.playSan("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "O-O")
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "O-O"), g.moves.map { it.san })
    }

    @Test fun sanDisambiguatesByFileThenRank() {
        // Knights on b1 and f3 can both reach d2: "Nbd2" / "Nfd2".
        val p1 = Position.fromFen("4k3/8/8/8/8/5N2/8/1N2K3 w - - 0 1")
        assertEquals("Nbd2", Notation.san(p1, p1.findMove(Squares.parse("b1"), Squares.parse("d2"))!!))
        // Rooks on a1 and a5 can both reach a3: "R1a3" / "R5a3".
        val p2 = Position.fromFen("4k3/8/8/R7/8/8/8/R3K3 w - - 0 1")
        assertEquals("R1a3", Notation.san(p2, p2.findMove(Squares.parse("a1"), Squares.parse("a3"))!!))
    }

    @Test fun sanForPromotionCaptureAndCheck() {
        val p = Position.fromFen("3r3k/4P3/8/8/8/8/8/4K3 w - - 0 1")
        val m = p.findMove(Squares.parse("e7"), Squares.parse("d8"), PieceType.QUEEN)!!
        assertEquals("exd8=Q+", Notation.san(p, m))
    }

    @Test fun sanForEnPassant() {
        val g = Game()
        g.playSan("e4", "a6", "e5", "d5")
        val ep = g.legalMoves().single { it.enPassant }
        assertEquals("exd6", g.play(ep).san)
        assertEquals(PieceType.PAWN, g.moves.last().captured?.type)
        assertNull(g.position[Squares.parse("d5")])
    }

    // --- Game end ---------------------------------------------------------

    @Test fun foolsMateIsCheckmate() {
        val g = Game()
        g.playSan("f3", "e5", "g4", "Qh4#")
        assertEquals(GameResult.Win(Side.BLACK, WinReason.CHECKMATE), g.result)
        assertEquals("Qh4#", g.moves.last().san)
        assertTrue(g.legalMoves().isEmpty())
    }

    @Test fun stalemate() {
        val g2 = Game(Position.fromFen("7k/8/5QK1/8/8/8/8/8 w - - 0 1"))
        g2.playSan("Qf7")
        assertEquals(GameResult.Draw(DrawReason.STALEMATE), g2.result)
    }

    @Test fun insufficientMaterial() {
        val g = Game(Position.fromFen("4k3/8/8/8/8/8/3r4/4K2N w - - 0 1"))
        g.playSan("Kxd2")
        assertEquals(GameResult.Draw(DrawReason.INSUFFICIENT_MATERIAL), g.result)
        // K+B v K+B counts as a dead draw only when the bishops run on the same colour.
        assertTrue(Position.fromFen("4k3/8/8/8/8/8/3b4/4K1B1 w - - 0 1").isInsufficientMaterial())   // d2 and g1: both dark
        assertFalse(Position.fromFen("4k3/8/8/8/8/8/2b5/4K1B1 w - - 0 1").isInsufficientMaterial())  // c2 light, g1 dark
    }

    @Test fun threefoldRepetition() {
        val g = Game()
        g.playSan("Nf3", "Nf6", "Ng1", "Ng8", "Nf3", "Nf6", "Ng1")
        assertNull(g.result)
        g.playSan("Ng8")   // the start position for the third time
        assertEquals(GameResult.Draw(DrawReason.REPETITION), g.result)
    }

    @Test fun fiftyMoveRule() {
        val g = Game(Position.fromFen("4k3/8/8/8/8/8/8/R3K3 w - - 99 80"))
        g.playSan("Ra2")
        assertEquals(GameResult.Draw(DrawReason.FIFTY_MOVES), g.result)
    }

    @Test fun resignDrawAndTimeout() {
        val g = Game()
        g.resign(Side.WHITE)
        assertEquals(GameResult.Win(Side.BLACK, WinReason.RESIGNATION), g.result)

        val d = Game(); d.agreeDraw()
        assertEquals(GameResult.Draw(DrawReason.AGREEMENT), d.result)

        val t = Game(); t.timeOut(Side.BLACK)
        assertEquals(GameResult.Win(Side.WHITE, WinReason.TIME), t.result)

        // White's flag falls but Black has only a knight: a draw.
        val n = Game(Position.fromFen("4k3/8/8/8/8/8/3n4/4K3 w - - 0 1")); n.timeOut(Side.WHITE)
        assertEquals(GameResult.Draw(DrawReason.TIMEOUT_NO_MATERIAL), n.result)
    }

    @Test fun undoRestoresPositionAndClearsResult() {
        val g = Game()
        g.playSan("f3", "e5", "g4", "Qh4#")
        assertNotNull(g.result)
        assertEquals("Qh4#", g.undo()?.san)
        assertNull(g.result)
        assertEquals(Side.BLACK, g.turn)
        g.undo(); g.undo(); g.undo()
        assertEquals(Position.START_FEN, g.position.toFen())
        assertNull(g.undo())
    }

    @Test fun capturesAreListedPerSide() {
        val g = Game()
        g.playSan("e4", "d5", "exd5", "Qxd5")
        assertEquals(listOf(PieceType.PAWN), g.capturedBy(Side.WHITE).map { it.type })
        assertEquals(listOf(PieceType.PAWN), g.capturedBy(Side.BLACK).map { it.type })
    }

    @Test fun castlingRightsLostWhenRookIsCaptured() {
        val p = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val after = p.play(p.findMove(Squares.parse("a1"), Squares.parse("a8"))!!)
        assertEquals("Kk", after.castling.fen)
    }

    @Test fun cannotCastleThroughCheck() {
        // Black rook on f8 covers f1: no O-O; queenside is fine.
        val p = Position.fromFen("4kr2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val castles = p.legalMoves().mapNotNull { it.castle }
        assertEquals(listOf(Castle.QUEEN_SIDE), castles)
    }

    // --- Computer ---------------------------------------------------------

    @Test fun computerFindsMateInOneOnEveryLevel() {
        // White to move: Qh5xf7# (scholar's mate).
        val fen = "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4"
        for (level in listOf(Level.MEDIUM, Level.HARD)) {
            val m = Computer.chooseMove(Position.fromFen(fen), level, Random(1))
            assertEquals("h5f7", m?.uci, "level $level")
        }
    }

    @Test fun computerTakesAHangingQueen() {
        val pos = Position.fromFen("4k3/8/8/3q4/8/8/3R4/4K3 w - - 0 1")
        assertEquals("d2d5", Computer.chooseMove(pos, Level.HARD, Random(1))?.uci)
    }

    @Test fun computerPlaysForBlackAndPromotesToQueen() {
        val pos = Position.fromFen("4k3/8/8/8/8/8/p7/4K3 b - - 0 1")
        val m = Computer.chooseMove(pos, Level.HARD, Random(1))
        assertEquals("a2a1q", m?.uci)
    }

    @Test fun computerGamesStayLegal() {
        // Easy vs Medium from the start: every move must be legal and the game must end or run long.
        val g = Game()
        val rnd = Random(42)
        var plies = 0
        while (!g.isOver && plies < 200) {
            val level = if (g.turn == Side.WHITE) Level.EASY else Level.MEDIUM
            g.play(Computer.chooseMove(g.position, level, rnd)!!)
            plies++
        }
        assertTrue(plies > 0)
    }

    // --- Clock ------------------------------------------------------------

    @Test fun clockRunsAfterFirstMoveAndAddsIncrement() {
        val c = ChessClock(ClockPreset.THREE_TWO)
        assertEquals(180_000, c.remaining(Side.WHITE, 0))
        c.onMove(Side.WHITE, movesPlayed = 1, now = 1_000)          // first move: no increment
        assertEquals(180_000, c.remaining(Side.WHITE, 1_000))
        assertEquals(Side.BLACK, c.running)
        assertEquals(175_000, c.remaining(Side.BLACK, 6_000))
        c.onMove(Side.BLACK, movesPlayed = 2, now = 6_000)          // +2 s
        assertEquals(177_000, c.remaining(Side.BLACK, 6_000))
        assertEquals(170_000, c.remaining(Side.WHITE, 16_000))
        c.onUndo(positionsInGame = 2)                               // back to the position after move 1
        assertEquals(180_000, c.remaining(Side.BLACK, 99_000))
        assertNull(c.running)
    }

    @Test fun clockFlagFalls() {
        val c = ChessClock(ClockPreset.FIVE)
        c.onMove(Side.WHITE, 1, 0)
        assertNull(c.flagged(299_999))
        assertEquals(Side.BLACK, c.flagged(300_000))
    }

    @Test fun clockFormatting() {
        assertEquals("5:00", ChessClock.format(300_000))
        assertEquals("4:52", ChessClock.format(291_500))
        assertEquals("0:10", ChessClock.format(10_000))
        assertEquals("0:09.9", ChessClock.format(9_950))
        assertEquals("0:00", ChessClock.format(0))
    }
}
