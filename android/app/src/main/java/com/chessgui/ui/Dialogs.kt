package com.chessgui.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chessgui.EndGameOptions
import com.chessgui.GameOverInfo
import com.chessgui.Settings
import com.chessgui.R
import com.chessgui.engine.Piece
import com.chessgui.engine.PieceType
import com.chessgui.engine.Side
import com.chessgui.ui.theme.Appearance
import com.chessgui.ui.theme.BoardTheme
import com.chessgui.ui.theme.Chess
import kotlin.random.Random

private val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

@Composable
private fun SheetHandle() {
    Box(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(Chess.colors.inkSoft.copy(alpha = 0.5f)))
    }
}

// ----------------------------------------------------------------------
// Promotion
// ----------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromotionSheet(side: Side, onChoose: (PieceType) -> Unit, onCancel: () -> Unit) {
    val c = Chess.colors
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = c.paper,
        scrimColor = c.line.copy(alpha = 0.5f),
        dragHandle = { SheetHandle() },
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Promote your pawn", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((type, label) in listOf(
                    PieceType.QUEEN to "Queen", PieceType.ROOK to "Rook",
                    PieceType.BISHOP to "Bishop", PieceType.KNIGHT to "Knight",
                )) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InkButton(
                            onClick = { onChoose(type) },
                            modifier = Modifier.size(68.dp),
                            fill = if (type == PieceType.QUEEN) c.sun else c.well,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(0.dp),
                        ) { PieceImage(Piece(type, side), 54.dp) }
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Text("Tap outside to cancel the move", fontSize = 12.sp, color = c.inkSoft)
        }
    }
}

// ----------------------------------------------------------------------
// Settings
// ----------------------------------------------------------------------

/** What the Settings sheet offers for the current game, if anything. */
enum class GameSection {
    /** Launch page or a replayed game: no game controls. */
    NONE,
    /** A game in progress: End game. */
    LIVE,
    /** A finished game on screen: New game. */
    OVER,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: Settings,
    onChange: ((Settings) -> Settings) -> Unit,
    section: GameSection,
    onShowLicences: () -> Unit,
    onDismiss: () -> Unit,
    onEndGame: () -> Unit = {},
    onNewGame: () -> Unit = {},
    /** Shown only on the launch page. */
    onShowHistory: (() -> Unit)? = null,
) {
    val c = Chess.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = c.paper,
        scrimColor = c.line.copy(alpha = 0.5f),
        dragHandle = { SheetHandle() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Settings", fontSize = 22.sp, fontWeight = FontWeight.Bold)

            Column {
                FieldLabel("Appearance")
                Segmented(
                    options = Appearance.entries,
                    selected = settings.appearance,
                    label = { it.label },
                    onSelect = { a -> onChange { it.copy(appearance = a) } },
                )
            }

            Column {
                FieldLabel("Board colours")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (theme in BoardTheme.entries) {
                        val on = theme == settings.boardTheme
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.RadioButton) { onChange { it.copy(boardTheme = theme) } }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val sw = theme.swatch
                            Canvas(
                                Modifier
                                    .size(56.dp)
                                    .ink(sw.light, if (on) c.sunDeep else c.line, RoundedCornerShape(12.dp), border = if (on) 4.dp else 2.5.dp, shadow = if (on) 2.dp else 0.dp),
                            ) {
                                val h = size.width / 2
                                drawRect(sw.dark, Offset(h, 0f), Size(h, h))
                                drawRect(sw.dark, Offset(0f, h), Size(h, h))
                            }
                            Text(theme.label, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                        }
                    }
                }
            }

            ToggleRow("Sound", "Moves, captures and check", settings.sound) { v -> onChange { it.copy(sound = v) } }
            ToggleRow("Vibrate", "A small buzz on each move", settings.vibrate) { v -> onChange { it.copy(vibrate = v) } }
            ToggleRow("Show legal moves", "Dots on the squares you can move to", settings.showLegalMoves) { v ->
                onChange { it.copy(showLegalMoves = v) }
            }

            if (section == GameSection.LIVE) {
                Column {
                    FieldLabel("This game")
                    InkButton(
                        onClick = onEndGame,
                        modifier = Modifier.fillMaxWidth(),
                        fill = c.paper,
                        contentColor = c.rose,
                        shadow = 0.dp,
                    ) {
                        Icon(ChessIcons.Flag, contentDescription = null, modifier = Modifier.size(18.dp), tint = c.rose)
                        Spacer(Modifier.width(8.dp))
                        ButtonText("End game")
                    }
                }
            } else if (section == GameSection.OVER) {
                // The game is over: the only way on is a new game.
                Column {
                    FieldLabel("This game is over")
                    InkButton(onClick = onNewGame, modifier = Modifier.fillMaxWidth(), fill = c.sun, contentColor = c.onSun, shadow = 0.dp) {
                        Icon(ChessIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp), tint = c.onSun)
                        Spacer(Modifier.width(8.dp))
                        ButtonText("New game")
                    }
                }
            }

            if (onShowHistory != null) {
                LinkRow("Game history", "Leaderboard and past games", onShowHistory)
            }
            LinkRow("Open-source licences", "Pieces, font and libraries used in this app", onShowLicences)

            InkButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), fill = c.inverse, contentColor = c.inverseText, shadow = 0.dp) {
                ButtonText("Done")
            }
        }
    }
}

// ----------------------------------------------------------------------
// Leave the app (system Back on the main screens)
// ----------------------------------------------------------------------

@Composable
fun ExitDialog(gameInProgress: Boolean, onExit: () -> Unit, onStay: () -> Unit) {
    val c = Chess.colors
    Dialog(onDismissRequest = onStay) {
        Column(
            Modifier
                .widthIn(max = 340.dp)
                .ink(c.paper, c.line, RoundedCornerShape(20.dp), border = 3.dp, shadow = 5.dp)
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Leave ${stringResource(R.string.app_name)}?", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                if (gameInProgress) "The game you're playing will be lost." else "You can start a new game any time.",
                fontSize = 14.sp,
                color = c.inkSoft,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            InkButton(onClick = onStay, modifier = Modifier.fillMaxWidth(), fill = c.sun, contentColor = c.onSun, shadow = 3.dp) {
                ButtonText("Stay")
            }
            InkButton(onClick = onExit, modifier = Modifier.fillMaxWidth(), fill = c.paper, contentColor = c.rose, shadow = 0.dp) {
                ButtonText("Exit")
            }
        }
    }
}

/** A yes/no question for something that can't be undone, e.g. clearing the history. */
@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = Chess.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 340.dp)
                .ink(c.paper, c.line, RoundedCornerShape(20.dp), border = 3.dp, shadow = 5.dp)
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(message, fontSize = 14.sp, color = c.inkSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            InkButton(onClick = onConfirm, modifier = Modifier.fillMaxWidth(), fill = c.rose, contentColor = Color.White, shadow = 3.dp) {
                ButtonText(confirmLabel)
            }
            Text(
                "Cancel",
                Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onDismiss).padding(8.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = c.inkSoft,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}

// ----------------------------------------------------------------------
// Open-source licences
// ----------------------------------------------------------------------

/** The notices list, then each full licence text, all read from assets/licenses/. */
private val LicenceFiles = listOf(
    "THIRD_PARTY_NOTICES.md",
    "cburnett-pieces-BSD-3-Clause.txt",
    "fredoka-OFL.txt",
    "apache-2.0.txt",
)

@Composable
fun LicencesDialog(onDismiss: () -> Unit) {
    val c = Chess.colors
    val assets = LocalContext.current.assets
    val texts = remember {
        LicenceFiles.map { name ->
            name to runCatching { assets.open("licenses/$name").bufferedReader().use { it.readText() } }.getOrDefault("")
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(c.paper)
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Open-source licences", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                CircleIconButton(ChessIcons.Close, "Close", onClick = onDismiss)
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                for ((name, text) in texts) {
                    if (name != LicenceFiles.first()) FieldLabel(name)
                    Text(text, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun LinkRow(title: String, sub: String, onClick: () -> Unit) {
    val c = Chess.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 12.sp, color = c.inkSoft)
        }
        Icon(ChessIcons.Next, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.inkSoft)
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Chess.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Switch) { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 12.sp, color = c.inkSoft)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.mint,
                checkedThumbColor = c.paper,
                checkedBorderColor = c.line,
                uncheckedTrackColor = c.well,
                uncheckedThumbColor = c.inkSoft,
                uncheckedBorderColor = c.line,
            ),
        )
    }
}

// ----------------------------------------------------------------------
// End game confirmation
// ----------------------------------------------------------------------

@Composable
fun EndGameDialog(options: EndGameOptions, onResign: () -> Unit, onDraw: () -> Unit, onDismiss: () -> Unit) {
    val c = Chess.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 340.dp)
                .ink(c.paper, c.line, RoundedCornerShape(20.dp), border = 3.dp, shadow = 5.dp)
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(64.dp).ink(c.rose, c.line, CircleShape, border = 3.dp, shadow = 0.dp),
                contentAlignment = Alignment.Center,
            ) { Icon(ChessIcons.Flag, contentDescription = null, modifier = Modifier.size(30.dp), tint = c.paper) }
            Text("End this game?", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(options.message, fontSize = 14.sp, color = c.inkSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            InkButton(onClick = onResign, modifier = Modifier.fillMaxWidth(), fill = c.rose, contentColor = Color.White, shadow = 3.dp) {
                ButtonText(options.resignLabel)
            }
            if (options.canDraw) {
                InkButton(onClick = onDraw, modifier = Modifier.fillMaxWidth()) { ButtonText("Agree a draw") }
            }
            Text(
                "Keep playing",
                Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onDismiss).padding(8.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = c.inkSoft,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}

// ----------------------------------------------------------------------
// Game over
// ----------------------------------------------------------------------

@Composable
fun GameOverOverlay(info: GameOverInfo, onNewGame: () -> Unit, onReview: () -> Unit, onDismiss: () -> Unit) {
    val c = Chess.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(c.line.copy(alpha = 0.5f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        if (info.celebrate) Confetti(pieces = 60) else if (info.winnerKing == null) Confetti(pieces = 20)
        Column(
            Modifier
                .padding(32.dp)
                .widthIn(max = 320.dp)
                .ink(c.paper, c.line, RoundedCornerShape(20.dp), border = 3.dp, shadow = 5.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(76.dp).ink(if (info.winnerKing == null) c.well else c.sun, c.line, CircleShape, border = 3.dp, shadow = 0.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (info.winnerKing != null) PieceImage(info.winnerKing, 56.dp)
                else Text("½", fontSize = 34.sp, fontWeight = FontWeight.Bold)
            }
            Text(info.title, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(info.detail, fontSize = 14.sp, color = c.inkSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            InkButton(onClick = onNewGame, modifier = Modifier.fillMaxWidth(), fill = c.sun, contentColor = c.onSun, shadow = 4.dp) {
                ButtonText("New game")
            }
            InkButton(onClick = onReview, modifier = Modifier.fillMaxWidth()) { ButtonText("Review moves") }
            Text(
                "Look at the board",
                Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onDismiss).padding(8.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = c.inkSoft,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}

private val ConfettiColors = listOf(
    0xFFFFC53D, 0xFFF2637E, 0xFF3BB58A, 0xFF7D90CF, 0xFFF4E4BC,
    0xFFFF9F43, 0xFF9B7FE6, 0xFF4CC3E0, 0xFFFFFFFF, 0xFF1F2A44,
).map { Color(it) }

private class Bit(val x: Float, val delay: Float, val speed: Float, val drift: Float, val spin: Float, val w: Float, val h: Float, val color: Color)

/** Falling confetti, like celebrate.js: each bit falls from the top with a little sideways wobble. */
@Composable
private fun Confetti(pieces: Int) {
    val bits = remember(pieces) {
        val r = Random(pieces)
        List(pieces) {
            val w = 5f + r.nextFloat() * 8f
            Bit(
                x = r.nextFloat(), delay = r.nextFloat(), speed = 0.6f + r.nextFloat() * 0.6f,
                drift = (r.nextFloat() - 0.5f) * 0.25f, spin = r.nextFloat() * 720f - 360f,
                w = w, h = if (r.nextBoolean()) w * 0.6f else w * 2.2f, color = ConfettiColors[it % ConfettiColors.size],
            )
        }
    }
    val time = rememberInfiniteTransition(label = "confetti")
    val t by time.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    Canvas(Modifier.fillMaxSize()) {
        for (b in bits) {
            val p = ((t * b.speed + b.delay) % 1f)
            val y = -40f + p * (size.height + 80f)
            val x = (b.x + b.drift * kotlin.math.sin(p * 12f)) * size.width
            rotate(b.spin * p, pivot = Offset(x, y)) {
                val w = b.w * density
                val h = b.h * density
                drawRect(b.color, Offset(x - w / 2, y - h / 2), Size(w, h))
            }
        }
    }
}
