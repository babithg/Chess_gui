package com.chessgui.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessgui.R
import com.chessgui.engine.Piece
import com.chessgui.engine.PieceType
import com.chessgui.engine.Side
import com.chessgui.ui.theme.Chess
import androidx.compose.material3.LocalContentColor

/**
 * The web game's "board game box" look: a fill, an ink outline, and a solid offset shadow.
 */
fun Modifier.ink(
    fill: Color,
    line: Color,
    shape: Shape = RoundedCornerShape(12.dp),
    border: Dp = 2.5.dp,
    shadow: Dp = 2.dp,
): Modifier = this
    .drawBehind {
        if (shadow > 0.dp) {
            val o = shadow.toPx()
            translate(o, o) { drawOutline(shape.createOutline(size, layoutDirection, this), line) }
        }
    }
    .clip(shape)
    .background(fill)
    .border(border, line, shape)

/** A pressable ink button. The shadow collapses and the button shifts while pressed, as on the web. */
@Composable
fun InkButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color = Chess.colors.paper,
    contentColor: Color = Chess.colors.text,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    shadow: Dp = 2.dp,
    border: Dp = 2.5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shift = if (pressed && enabled) shadow else 0.dp
    Row(
        modifier = modifier
            .offset(x = shift, y = shift)
            .ink(fill, Chess.colors.line, shape, border, if (pressed && enabled) 0.dp else shadow)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
    }
}

/** A button label in the button's content colour. */
@Composable
fun ButtonText(text: String, size: Int = 16, weight: FontWeight = FontWeight.SemiBold) {
    Text(text, color = LocalContentColor.current, fontSize = size.sp, fontWeight = weight)
}

@Composable
fun CircleIconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    InkButton(
        onClick = onClick,
        modifier = modifier.size(42.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp), tint = Chess.colors.text)
    }
}

/** A row of choices with one selected, like the web game's segmented controls. */
@Composable
fun <T> Segmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable (T) -> Unit)? = null,
) {
    val c = Chess.colors
    Row(
        modifier
            .fillMaxWidth()
            .ink(c.well, c.line, RoundedCornerShape(12.dp), shadow = 0.dp)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (opt in options) {
            val on = opt == selected
            Row(
                Modifier
                    .weight(1f)
                    .then(
                        if (on) Modifier.ink(c.sun, c.line, RoundedCornerShape(9.dp), border = 2.dp, shadow = 0.dp)
                        else Modifier.clip(RoundedCornerShape(9.dp))
                    )
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(opt) })
                    .padding(vertical = 10.dp, horizontal = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading(opt)
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    label(opt),
                    color = if (on) c.onSun else c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@DrawableRes
fun pieceDrawable(piece: Piece): Int = when (piece.side) {
    Side.WHITE -> when (piece.type) {
        PieceType.KING -> R.drawable.piece_wk
        PieceType.QUEEN -> R.drawable.piece_wq
        PieceType.ROOK -> R.drawable.piece_wr
        PieceType.BISHOP -> R.drawable.piece_wb
        PieceType.KNIGHT -> R.drawable.piece_wn
        PieceType.PAWN -> R.drawable.piece_wp
    }
    Side.BLACK -> when (piece.type) {
        PieceType.KING -> R.drawable.piece_bk
        PieceType.QUEEN -> R.drawable.piece_bq
        PieceType.ROOK -> R.drawable.piece_br
        PieceType.BISHOP -> R.drawable.piece_bb
        PieceType.KNIGHT -> R.drawable.piece_bn
        PieceType.PAWN -> R.drawable.piece_bp
    }
}

@Composable
fun PieceImage(piece: Piece, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(pieceDrawable(piece)), contentDescription = null, modifier = modifier.size(size))
}

/** A small label above a group of options. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier.padding(bottom = 6.dp), color = Chess.colors.inkSoft, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
}

/** Round avatar holding a piece. */
@Composable
fun PieceAvatar(piece: Piece, modifier: Modifier = Modifier) {
    val c = Chess.colors
    Box(
        modifier
            .size(38.dp)
            .ink(c.well, c.line, CircleShape, border = 2.dp, shadow = 0.dp),
        contentAlignment = Alignment.Center,
    ) { PieceImage(piece, 30.dp) }
}
