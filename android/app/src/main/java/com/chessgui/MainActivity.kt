package com.chessgui

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chessgui.ui.ExitDialog
import com.chessgui.ui.GameScreen
import com.chessgui.ui.HistoryScreen
import com.chessgui.ui.NewGameScreen
import com.chessgui.ui.theme.ChessTheme
import com.chessgui.ui.theme.Chess

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { ChessApp(this) }
    }
}

@Composable
private fun ChessApp(activity: ComponentActivity) {
    val vm: GameViewModel = viewModel()
    ChessTheme(appearance = vm.settings.appearance) {
        val dark = Chess.colors.isDark
        // Status and navigation bar icons follow the app's own light/dark choice.
        DisposableEffect(dark) {
            val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
            else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            onDispose { }
        }

        // Pause the chess clock while the app is in the background.
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onAppHidden() }
        LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.onAppShown() }

        // A short buzz on every move (when Vibrate is on).
        val haptics = remember { Haptics(activity) }
        LaunchedEffect(vm.hapticTick) {
            if (vm.hapticTick > 0) haptics.moveBuzz()
        }

        // System Back on a main screen asks before leaving. Screens and dialogs that handle
        // Back themselves (review mode, sheets, dialogs) are composed later and take priority.
        var askExit by remember { mutableStateOf(false) }
        BackHandler { askExit = true }

        when (vm.screen) {
            Screen.NEW_GAME -> NewGameScreen(vm)
            Screen.GAME -> GameScreen(vm)
            Screen.HISTORY -> HistoryScreen(vm)
        }

        if (askExit) {
            ExitDialog(
                gameInProgress = vm.hasLiveGame,
                onExit = { askExit = false; activity.finish() },
                onStay = { askExit = false },
            )
        }
    }
}
