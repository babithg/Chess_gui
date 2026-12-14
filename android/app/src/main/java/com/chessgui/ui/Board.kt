package com.chessgui.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.chessgui.GameUi
import com.chessgui.engine.Squares
import com.chessgui.ui.theme.BoardColors
import com.chessgui.ui.theme.Chess
import com.chessgui.ui.theme.Fredoka
import kotlin.math.roundToInt

/**
 * The board: squares, highlights and coordinates on a Canvas, with the pieces laid on top
 * as images so they can slide (animated moves) and follow a finger (dragging).
 */
@Composable
fun ChessBoard(
    state: GameUi,
    colors: BoardColors,
    onTap: (Int) -> Unit,
    onDragStart: (Int) -> Boolean,
    onDrop: (from: Int, to: Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Chess.colors
    val frame = 8.dp
    Box(
        modifier
            .aspectRatio(1f)
            .ink(c.line, c.line, RoundedCornerShape(14.dp), border = 0.dp, shadow = 4.dp)
            .padding(frame)
            .semantics { contentDescription = "Chess board" },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))) {
            val density = LocalDensity.current
            // `this.` makes the scope use explicit: Lint's UnusedBoxWithConstraintsScope check misses implicit receivers.
            val boardPx = this.constraints.maxWidth.toFloat()
            val sqPx = boardPx / 8f
            val sqDp = with(density) { sqPx.toDp() }
            val flipped = state.flipped

            // Board square -> top-left pixel position on screen, and back.
            fun topLeft(sq: Int): Offset {
                val r = Squares.row(sq).let { if (flipped) 7 - it else it }
                val col = Squares.col(sq).let { if (flipped) 7 - it else it }
                return Offset(col * sqPx, r * sqPx)
            }
            fun squareAt(p: Offset): Int? {
                if (p.x < 0 || p.y < 0 || p.x >= boardPx || p.y >= boardPx) return null
                var col = (p.x / sqPx).toInt()
                var r = (p.y / sqPx).toInt()
                if (flipped) { col = 7 - col; r = 7 - r }
                return Squares.of(r, col)
            }

            // ---- Squares, highlights, coordinates ----
            val measurer = rememberTextMeasurer()
            val coordStyle = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 10.sp)
            Canvas(Modifier.fillMaxSize()) {
                val s = Size(sqPx, sqPx)
                for (sq in 0 until 64) {
                    val tl = topLeft(sq)
                    drawRect(if (Squares.isLight(sq)) colors.light else colors.dark, tl, s)
                }
                state.lastMove?.let { (a, b) ->
                    for (sq in intArrayOf(a, b)) drawRect(c.sun.copy(alpha = 0.55f), topLeft(sq), s)
                }
                state.selected?.let { drawRect(c.sun.copy(alpha = 0.85f), topLeft(it), s) }
                state.checkSquare?.let { sq ->
                    val tl = topLeft(sq)
                    drawCircle(c.rose.copy(alpha = 0.75f), radius = sqPx * 0.5f, center = tl + Offset(sqPx / 2, sqPx / 2))
                }
                for (sq in state.targets) {
                    val center = topLeft(sq) + Offset(sqPx / 2, sqPx / 2)
                    if (state.position[sq] != null) {
                        drawCircle(c.line.copy(alpha = 0.3f), radius = sqPx * 0.44f, center = center, style = Stroke(width = sqPx * 0.08f))
                    } else {
                        drawCircle(c.line.copy(alpha = 0.3f), radius = sqPx * 0.16f, center = center)
                    }
                }
                // Rank numbers down the left edge, file letters along the bottom.
                for (i in 0 until 8) {
                    val leftSq = squareAt(Offset(1f, i * sqPx + 1f)) ?: continue
                    val rank = (8 - Squares.row(leftSq)).toString()
                    drawText(
                        measurer, rank, Offset(3.dp.toPx(), i * sqPx + 1.dp.toPx()),
                        coordStyle.copy(color = if (Squares.isLight(leftSq)) colors.coordOnLight else colors.coordOnDark),
                    )
                    val bottomSq = squareAt(Offset(i * sqPx + 1f, boardPx - 1f)) ?: continue
                    val file = Squares.FILES[Squares.col(bottomSq)].toString()
                    val layout = measurer.measure(file, coordStyle)
                    drawText(
                        layout,
                        color = if (Squares.isLight(bottomSq)) colors.coordOnLight else colors.coordOnDark,
                        topLeft = Offset((i + 1) * sqPx - layout.size.width - 3.dp.toPx(), boardPx - layout.size.height - 1.dp.toPx()),
                    )
                }
            }

            // ---- Move animation ----
            val progress = remember { Animatable(1f) }
            var animatedKey by remember { mutableIntStateOf(-1) }
            val anim = state.anim
            LaunchedEffect(anim?.key) {
                if (anim != null && anim.key != animatedKey) {
                    progress.snapTo(0f)
                    animatedKey = anim.key
                    progress.animateTo(1f, tween(durationMillis = 180))
                }
            }
            // Until the effect starts, hold the piece at its starting square (no one-frame jump).
            val t = if (anim != null && anim.key != animatedKey) 0f else progress.value

            // ---- Dragging ----
            var dragFrom by remember { mutableStateOf<Int?>(null) }
            var dragPos by remember { mutableStateOf(Offset.Zero) }
            val tap by rememberUpdatedState(onTap)
            val start by rememberUpdatedState(onDragStart)
            val drop by rememberUpdatedState(onDrop)

            // ---- Pieces ----
            for ((sq, piece) in state.position.pieces()) {
                var at = topLeft(sq)
                val slide = anim?.parts?.firstOrNull { it.second == sq }
                if (slide != null && t < 1f) {
                    val from = topLeft(slide.first)
                    at = from + (at - from) * t
                }
                val dragging = dragFrom == sq
                if (dragging) at = dragPos - Offset(sqPx / 2, sqPx * 0.75f)
                PieceImage(
                    piece,
                    sqDp,
                    Modifier
                        .offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }
                        .zIndex(if (dragging) 2f else if (slide != null) 1f else 0f)
                        .scale(if (dragging) 1.2f else 1f),
                )
            }

            // ---- Input layer on top ----
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(3f)
                    .pointerInput(flipped, sqPx) {
                        detectTapGestures(onTap = { p -> squareAt(p)?.let { tap(it) } })
                    }
                    .pointerInput(flipped, sqPx) {
                        detectDragGestures(
                            onDragStart = { p ->
                                val sq = squareAt(p)
                                if (sq != null && start(sq)) {
                                    dragFrom = sq
                                    dragPos = p
                                }
                            },
                            onDrag = { change, amount ->
                                if (dragFrom != null) {
                                    change.consume()
                                    dragPos += amount
                                }
                            },
                            onDragEnd = {
                                val from = dragFrom
                                dragFrom = null
                                if (from != null) drop(from, squareAt(dragPos))
                            },
                            onDragCancel = {
                                val from = dragFrom
                                dragFrom = null
                                if (from != null) drop(from, null)
                            },
                        )
                    },
            )
        }
    }
}
