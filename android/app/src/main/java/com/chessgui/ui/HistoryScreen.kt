package com.chessgui.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessgui.GameRecord
import com.chessgui.GameViewModel
import com.chessgui.HistoryStore
import com.chessgui.Mode
import com.chessgui.PlayerStats
import com.chessgui.engine.ClockPreset
import com.chessgui.engine.Piece
import com.chessgui.engine.PieceType
import com.chessgui.engine.Side
import com.chessgui.ui.theme.Chess
import java.text.DateFormat
import java.util.Date

/** How many leaderboard places get the highlighted look. */
private const val TOP_PLACES = 5

@Composable
fun HistoryScreen(vm: GameViewModel) {
    val c = Chess.colors
    var askClear by remember { mutableStateOf(false) }
    BackHandler { vm.closeHistory() }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.table)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text("History", fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Text("Who wins most, and your last ${HistoryStore.MAX_GAMES} games", fontSize = 16.sp, color = c.inkSoft)
            }
            CircleIconButton(ChessIcons.Close, "Back", onClick = vm::closeHistory)
        }

        val board = vm.leaderboard
        val games = vm.historyGames
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { FieldLabel("Leaderboard") }
            if (board.isEmpty()) {
                item { EmptyNote("Finish a game and the players show up here, ranked by wins.") }
            }
            itemsIndexed(board, key = { _, p -> "p:" + p.name.lowercase() }) { i, p ->
                LeaderRow(rank = i + 1, stats = p, highlight = i < TOP_PLACES)
            }

            item {
                Spacer(Modifier.height(8.dp))
                FieldLabel("Recent games")
            }
            if (games.isEmpty()) {
                item { EmptyNote("No games yet. Finished games are saved here, so you can replay them.") }
            }
            items(games, key = { "g:" + it.endedAt }) { g ->
                GameRow(g, onReplay = { vm.replay(g) })
            }

            if (board.isNotEmpty() || games.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    InkButton(
                        onClick = { askClear = true },
                        modifier = Modifier.fillMaxWidth(),
                        fill = c.paper,
                        contentColor = c.rose,
                        shadow = 0.dp,
                    ) { ButtonText("Clear history") }
                }
            }
        }
    }

    if (askClear) {
        ConfirmDialog(
            title = "Clear the history?",
            message = "This deletes every saved game and resets the leaderboard. It can't be undone.",
            confirmLabel = "Clear history",
            onConfirm = { askClear = false; vm.clearHistory() },
            onDismiss = { askClear = false },
        )
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(text, fontSize = 14.sp, color = Chess.colors.inkSoft)
}

@Composable
private fun LeaderRow(rank: Int, stats: PlayerStats, highlight: Boolean) {
    val c = Chess.colors
    val fill = if (highlight) c.sun else c.paper
    val ink = if (highlight) c.onSun else c.text
    Row(
        Modifier
            .fillMaxWidth()
            .ink(fill, c.line, RoundedCornerShape(12.dp), border = if (highlight) 3.dp else 2.5.dp, shadow = if (highlight) 3.dp else 0.dp)
            .padding(horizontal = 12.dp, vertical = if (highlight) 12.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(if (highlight) 36.dp else 28.dp)
                .ink(if (highlight) c.paper else c.well, c.line, CircleShape, border = 2.dp, shadow = 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("$rank", fontSize = if (highlight) 18.sp else 14.sp, fontWeight = FontWeight.Bold, color = c.text)
        }
        Column(Modifier.weight(1f)) {
            Text(
                stats.name,
                fontSize = if (highlight) 18.sp else 16.sp,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${stats.games} ${if (stats.games == 1) "game" else "games"}",
                fontSize = 12.sp,
                color = if (highlight) ink.copy(alpha = 0.75f) else c.inkSoft,
            )
        }
        Score("W", stats.wins, ink)
        Score("D", stats.draws, ink)
        Score("L", stats.losses, ink)
    }
}

@Composable
private fun Score(label: String, value: Int, color: Color) {
    Column(Modifier.width(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color.copy(alpha = 0.7f))
    }
}

@Composable
private fun GameRow(g: GameRecord, onReplay: () -> Unit) {
    val c = Chess.colors
    val canReplay = g.moves.isNotEmpty()
    Row(
        Modifier
            .fillMaxWidth()
            .ink(c.paper, c.line, RoundedCornerShape(12.dp), shadow = 0.dp)
            .clickable(enabled = canReplay, role = Role.Button, onClick = onReplay)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PieceImage(Piece(PieceType.KING, Side.WHITE), 16.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    g.white,
                    Modifier.weight(1f, fill = false),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("  vs  ", fontSize = 13.sp, color = c.inkSoft)
                PieceImage(Piece(PieceType.KING, Side.BLACK), 16.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    g.black,
                    Modifier.weight(1f, fill = false),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(resultLine(g), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (g.winner == null) c.inkSoft else c.text)
            Text(detailLine(g), fontSize = 12.sp, color = c.inkSoft)
        }
        if (canReplay) {
            Icon(ChessIcons.Play, contentDescription = "Replay", modifier = Modifier.size(18.dp), tint = c.inkSoft)
        }
    }
}

private fun resultLine(g: GameRecord): String {
    val how = HistoryStore.reasonLabel(g.reason)
    val winner = g.winner ?: return "Draw · $how"
    return "${g.name(winner)} won · $how"
}

private fun detailLine(g: GameRecord): String {
    val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(g.endedAt))
    val fullMoves = (g.moves.size + 1) / 2
    val parts = mutableListOf(date, "$fullMoves ${if (fullMoves == 1) "move" else "moves"}")
    if (g.clock != ClockPreset.OFF) parts += g.clock.label
    if (g.mode == Mode.FRIEND) parts += "friends"
    return parts.joinToString(" · ")
}
