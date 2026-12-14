package com.chessgui.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.chessgui.GameViewModel
import com.chessgui.PlayerInfo
import com.chessgui.R
import com.chessgui.engine.Piece
import com.chessgui.engine.PieceType
import com.chessgui.ui.theme.Appearance
import com.chessgui.ui.theme.Chess

@Composable
fun GameScreen(vm: GameViewModel) {
    val state = vm.ui ?: return
    val c = Chess.colors
    var showSettings by remember { mutableStateOf(false) }
    var showEndGame by remember { mutableStateOf(false) }
    var showLicences by remember { mutableStateOf(false) }

    BackHandler(enabled = state.reviewing) { vm.exitReview() }

    Box(Modifier.fillMaxSize().background(c.table)) {
        Column(Modifier.fillMaxSize()) {
            // ---- Header ----
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.app_name), Modifier.weight(1f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                CircleIconButton(
                    icon = if (c.isDark) ChessIcons.Sun else ChessIcons.Moon,
                    description = if (c.isDark) "Switch to light mode" else "Switch to dark mode",
                    onClick = {
                        vm.updateSettings {
                            it.copy(appearance = if (c.isDark) Appearance.LIGHT else Appearance.DARK)
                        }
                    },
                )
                CircleIconButton(ChessIcons.Settings, "Settings", onClick = { showSettings = true })
            }

            // ---- Players and board: the board takes what space is left, up to the screen width ----
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
                val reserved = 58.dp * 2 + 44.dp + 12.dp * 3 + (if (state.reviewing) 56.dp else 0.dp)
                // `this.` makes the scope use explicit: Lint's UnusedBoxWithConstraintsScope check misses implicit receivers.
                val boardSize = min(this.maxWidth, this.maxHeight - reserved).coerceAtLeast(160.dp)
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PlayerCard(state.top, Modifier.width(boardSize))
                    Box(Modifier.size(boardSize)) {
                        ChessBoard(
                            state = state,
                            colors = vm.settings.boardTheme.colors(c.isDark),
                            onTap = vm::onSquareTap,
                            onDragStart = vm::onDragStart,
                            onDrop = vm::onDrop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Toast(vm.toast, Modifier.align(Alignment.TopCenter).padding(top = 14.dp))
                    }
                    PlayerCard(state.bottom, Modifier.width(boardSize))
                    MoveStrip(state.moves, state.currentIndex, onTapMove = { vm.jumpTo(it) }, modifier = Modifier.width(boardSize))
                    if (state.reviewing) {
                        InkButton(
                            onClick = vm::exitReview,
                            modifier = Modifier.width(boardSize),
                            fill = c.inverse,
                            contentColor = c.inverseText,
                        ) { ButtonText(if (vm.replaying) "Back to history" else "Back to the game") }
                    }
                }
            }

            // ---- Bottom bar ----
            if (state.reviewing) {
                ReviewBar(
                    autoPlaying = state.autoPlaying,
                    onFirst = vm::reviewFirst,
                    onPrev = vm::reviewPrev,
                    onPlay = vm::toggleAutoPlay,
                    onNext = vm::reviewNext,
                    onLast = vm::reviewLast,
                )
            } else {
                ActionBar(
                    canUndo = state.canUndo,
                    canReview = state.canReview,
                    onUndo = vm::undo,
                    onFlip = vm::flip,
                    onReview = vm::enterReview,
                )
            }
        }

        vm.gameOver?.let { info ->
            GameOverOverlay(
                info = info,
                onNewGame = { vm.dismissGameOver(); vm.openNewGame() },
                onReview = vm::reviewFromGameOver,
                onDismiss = vm::dismissGameOver,
            )
        }
    }

    vm.promotion?.let { (_, _, side) ->
        PromotionSheet(side = side, onChoose = vm::choosePromotion, onCancel = vm::cancelPromotion)
    }
    if (showSettings) {
        SettingsSheet(
            settings = vm.settings,
            onChange = vm::updateSettings,
            section = when {
                vm.replaying -> GameSection.NONE
                state.canEndGame -> GameSection.LIVE
                else -> GameSection.OVER
            },
            onEndGame = { showSettings = false; showEndGame = true },
            onNewGame = { showSettings = false; vm.openNewGame() },
            onShowLicences = { showSettings = false; showLicences = true },
            onDismiss = { showSettings = false },
        )
    }
    if (showLicences) {
        LicencesDialog(onDismiss = { showLicences = false })
    }
    if (showEndGame) {
        val options = vm.endGameOptions()
        if (options == null) {
            showEndGame = false
        } else {
            EndGameDialog(
                options = options,
                onResign = { showEndGame = false; vm.resign() },
                onDraw = { showEndGame = false; vm.agreeDraw() },
                onDismiss = { showEndGame = false },
            )
        }
    }
}

@Composable
private fun PlayerCard(p: PlayerInfo, modifier: Modifier = Modifier) {
    val c = Chess.colors
    Row(
        modifier
            .height(58.dp)
            .ink(c.paper, if (p.active) c.sunDeep else c.line, RoundedCornerShape(12.dp), border = if (p.active) 3.dp else 2.5.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PieceAvatar(Piece(PieceType.KING, p.side))
        Column(Modifier.weight(1f)) {
            Text(p.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (p.captured.isNotEmpty()) {
                    Row {
                        for (piece in p.captured.take(15)) PieceImage(piece, 16.dp)
                    }
                    if (p.advantage > 0) {
                        Text(" +${p.advantage}", fontSize = 12.sp, color = c.inkSoft, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text(p.sub, fontSize = 12.sp, color = c.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (p.clock != null) {
            val fill = when {
                p.clockLow -> c.rose
                p.clockRunning -> c.sun
                else -> c.well
            }
            Box(
                Modifier
                    .ink(fill, c.line, RoundedCornerShape(8.dp), border = 2.dp, shadow = 0.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    p.clock,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (p.clockLow) c.paper else if (p.clockRunning) c.onSun else c.text,
                )
            }
        }
    }
}

@Composable
private fun MoveStrip(moves: List<String>, current: Int, onTapMove: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Chess.colors
    val listState = rememberLazyListState()
    // Item 0 is "1.", item 1 White's move, item 2 Black's move, item 3 "2." ... so move i sits at i + i / 2 + 1.
    LaunchedEffect(current, moves.size) {
        if (current >= 0) listState.animateScrollToItem(maxOf(0, current + current / 2 + 1 - 3))
    }
    Box(
        modifier
            .height(44.dp)
            .ink(c.well, c.line, RoundedCornerShape(12.dp), border = 2.dp, shadow = 0.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (moves.isEmpty()) {
            Text("Moves will appear here", Modifier.padding(horizontal = 12.dp), fontSize = 13.sp, color = c.inkSoft)
        } else {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val cells = buildList {
                    moves.forEachIndexed { i, san ->
                        if (i % 2 == 0) add(-1 to "${i / 2 + 1}.")
                        add(i to san)
                    }
                }
                items(cells.size) { k ->
                    val (index, text) = cells[k]
                    if (index < 0) {
                        Text(text, Modifier.padding(start = 6.dp, end = 2.dp), fontSize = 13.sp, color = c.inkSoft, fontWeight = FontWeight.Medium)
                    } else {
                        val on = index == current
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .then(if (on) Modifier.background(c.sun).border(1.5.dp, c.line, RoundedCornerShape(6.dp)) else Modifier)
                                .clickable(role = Role.Button) { onTapMove(index) }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) c.onSun else c.text)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionBar(
    canUndo: Boolean,
    canReview: Boolean,
    onUndo: () -> Unit,
    onFlip: () -> Unit,
    onReview: () -> Unit,
) {
    val c = Chess.colors
    Column(Modifier.fillMaxWidth().background(c.paper)) {
        Box(Modifier.fillMaxWidth().height(2.5.dp).background(c.line))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            ActionItem(ChessIcons.Undo, "Take back", canUndo, onUndo)
            ActionItem(ChessIcons.Flip, "Flip", true, onFlip)
            ActionItem(ChessIcons.Review, "Review", canReview, onReview)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    primary: Boolean = false,
) {
    val c = Chess.colors
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .then(if (primary) Modifier.ink(c.sun, c.line, RoundedCornerShape(16.dp), border = 2.dp, shadow = 0.dp) else Modifier)
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = if (primary) c.onSun else c.text)
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ReviewBar(
    autoPlaying: Boolean,
    onFirst: () -> Unit,
    onPrev: () -> Unit,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    onLast: () -> Unit,
) {
    val c = Chess.colors
    Column(Modifier.fillMaxWidth().background(c.paper)) {
        Box(Modifier.fillMaxWidth().height(2.5.dp).background(c.line))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val buttons = listOf(
                Triple(ChessIcons.First, "First position", onFirst),
                Triple(ChessIcons.Prev, "Previous move", onPrev),
                Triple(if (autoPlaying) ChessIcons.Pause else ChessIcons.Play, if (autoPlaying) "Pause replay" else "Replay game", onPlay),
                Triple(ChessIcons.Next, "Next move", onNext),
                Triple(ChessIcons.Last, "Latest move", onLast),
            )
            buttons.forEachIndexed { i, (icon, label, action) ->
                InkButton(
                    onClick = action,
                    modifier = Modifier.size(width = 52.dp, height = 48.dp),
                    fill = if (i == 2) c.sun else c.paper,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp), tint = if (i == 2) c.onSun else c.text)
                }
            }
        }
    }
}

@Composable
private fun Toast(text: String?, modifier: Modifier = Modifier) {
    val c = Chess.colors
    // Keep the last text so it stays visible while fading out (a plain holder, not state).
    val last = remember { arrayOf("") }
    if (text != null) last[0] = text
    AnimatedVisibility(visible = text != null, modifier = modifier, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .ink(c.inverse, c.line, RoundedCornerShape(12.dp), border = 2.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(last[0], color = c.inverseText, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
    }
}
