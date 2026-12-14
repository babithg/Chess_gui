package com.chessgui.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessgui.GameViewModel
import com.chessgui.Mode
import com.chessgui.R
import com.chessgui.SideChoice
import com.chessgui.engine.ClockPreset
import com.chessgui.engine.Level
import com.chessgui.engine.Piece
import com.chessgui.engine.PieceType
import com.chessgui.engine.Side
import com.chessgui.ui.theme.Chess

@Composable
fun NewGameScreen(vm: GameViewModel) {
    val c = Chess.colors
    val s = vm.setup
    var showSettings by remember { mutableStateOf(false) }
    var showLicences by remember { mutableStateOf(false) }
    BackHandler(enabled = vm.hasLiveGame) { vm.backToGame() }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.table)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_name), fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Text("Who are you playing against?", fontSize = 16.sp, color = c.inkSoft)
                }
                CircleIconButton(ChessIcons.Settings, "Settings", onClick = { showSettings = true })
                if (vm.hasLiveGame) {
                    Spacer(Modifier.width(8.dp))
                    CircleIconButton(ChessIcons.Close, "Back to the game", onClick = vm::backToGame)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModeCard(
                    title = "The computer",
                    desc = "Pick a side and strength",
                    pieces = listOf(Piece(PieceType.KING, Side.WHITE), Piece(PieceType.KNIGHT, Side.BLACK)),
                    selected = s.mode == Mode.COMPUTER,
                    onClick = { vm.updateSetup { it.copy(mode = Mode.COMPUTER) } },
                    modifier = Modifier.weight(1f),
                )
                ModeCard(
                    title = "A friend",
                    desc = "Take turns on this phone",
                    pieces = listOf(Piece(PieceType.KING, Side.WHITE), Piece(PieceType.KING, Side.BLACK)),
                    selected = s.mode == Mode.FRIEND,
                    onClick = { vm.updateSetup { it.copy(mode = Mode.FRIEND) } },
                    modifier = Modifier.weight(1f),
                )
            }

            if (s.mode == Mode.COMPUTER) {
                NameField("Your name", s.humanName, "You", Modifier.fillMaxWidth()) { v -> vm.updateSetup { it.copy(humanName = v.take(20)) } }
            }

            if (s.mode == Mode.FRIEND) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NameField("First player", s.name1, "Player 1", Modifier.weight(1f)) { v -> vm.updateSetup { it.copy(name1 = v.take(20)) } }
                    NameField("Second player", s.name2, "Player 2", Modifier.weight(1f)) { v -> vm.updateSetup { it.copy(name2 = v.take(20)) } }
                }
            }

            Column {
                FieldLabel(if (s.mode == Mode.COMPUTER) "You play" else "First player plays")
                Segmented(
                    options = SideChoice.entries,
                    selected = s.side,
                    label = { it.label },
                    onSelect = { side ->
                        vm.updateSetup { if (it.mode == Mode.COMPUTER) it.copy(sideVsComputer = side) else it.copy(sideVsFriend = side) }
                    },
                    leading = { side ->
                        when (side) {
                            SideChoice.WHITE -> PieceImage(Piece(PieceType.KING, Side.WHITE), 20.dp)
                            SideChoice.BLACK -> PieceImage(Piece(PieceType.KING, Side.BLACK), 20.dp)
                            SideChoice.RANDOM -> Box {
                                PieceImage(Piece(PieceType.KING, Side.WHITE), 18.dp)
                                PieceImage(Piece(PieceType.KING, Side.BLACK), 18.dp, Modifier.offset(x = 8.dp))
                            }
                        }
                    },
                )
            }

            if (s.mode == Mode.COMPUTER) {
                Column {
                    FieldLabel("Computer strength")
                    Segmented(Level.entries, s.level, { it.label }, { lvl -> vm.updateSetup { it.copy(level = lvl) } })
                }
            }

            Column {
                FieldLabel("Chess clock")
                Segmented(ClockPreset.entries, s.clock, { it.label }, { p -> vm.updateSetup { it.copy(clock = p) } })
                Text(s.clock.hint, Modifier.padding(top = 6.dp), fontSize = 12.sp, color = c.inkSoft)
            }
        }

        InkButton(
            onClick = vm::startGame,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            fill = c.sun,
            contentColor = c.onSun,
            shadow = 4.dp,
            border = 3.dp,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
        ) { ButtonText("Start game", size = 18, weight = FontWeight.Bold) }
    }

    if (showSettings) {
        SettingsSheet(
            settings = vm.settings,
            onChange = vm::updateSettings,
            section = GameSection.NONE,
            onShowHistory = { showSettings = false; vm.openHistory() },
            onShowLicences = { showSettings = false; showLicences = true },
            onDismiss = { showSettings = false },
        )
    }
    if (showLicences) {
        LicencesDialog(onDismiss = { showLicences = false })
    }
}

@Composable
private fun ModeCard(
    title: String,
    desc: String,
    pieces: List<Piece>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Chess.colors
    InkButton(
        onClick = onClick,
        modifier = modifier,
        fill = if (selected) c.sun else c.paper,
        contentColor = if (selected) c.onSun else c.text,
        shape = RoundedCornerShape(16.dp),
        shadow = if (selected) 4.dp else 2.dp,
        border = if (selected) 3.dp else 2.5.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row { pieces.forEach { PieceImage(it, 44.dp) } }
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (selected) c.onSun else c.text)
            Text(desc, fontSize = 12.sp, color = if (selected) c.onSun else c.inkSoft, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun NameField(label: String, value: String, placeholder: String, modifier: Modifier, onChange: (String) -> Unit) {
    val c = Chess.colors
    Column(modifier) {
        FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            placeholder = { Text(placeholder, color = c.inkSoft) },
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = c.paper,
                unfocusedContainerColor = c.paper,
                focusedBorderColor = c.sunDeep,
                unfocusedBorderColor = c.line,
                focusedTextColor = c.text,
                unfocusedTextColor = c.text,
                cursorColor = c.text,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
