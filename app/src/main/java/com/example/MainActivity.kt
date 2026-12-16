package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UserPreferencesRepository
import com.example.ui.AppScreen
import com.example.ui.CheckersViewModel
import com.example.ui.HapticEvent
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.theme.CrownCheckersTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CheckersViewModel by viewModels {
        CheckersViewModel.Factory(UserPreferencesRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            CrownCheckersTheme {
                CrownCheckersApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun CrownCheckersApp(viewModel: CheckersViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(viewModel) {
        viewModel.hapticEvents.collect { event ->
            val feedbackType = when (event) {
                HapticEvent.SELECT, HapticEvent.MOVE -> HapticFeedbackType.TextHandleMove
                HapticEvent.CAPTURE, HapticEvent.KING_PROMOTION, HapticEvent.VICTORY -> HapticFeedbackType.LongPress
            }
            haptic.performHapticFeedback(feedbackType)
        }
    }

    Crossfade(
        targetState = uiState.screen,
        animationSpec = tween(durationMillis = 260),
        label = "screen_transition",
        modifier = Modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            AppScreen.LOBBY -> LobbyScreen(
                uiState = uiState,
                onSelectDifficulty = viewModel::selectLobbyDifficulty,
                onSelectHumanSide = viewModel::selectLobbyHumanSide,
                onStartMatch = viewModel::startNewMatch,
                onResumeMatch = viewModel::resumeMatch,
                onSelectBoardTheme = viewModel::updateBoardTheme,
                onOpenSettings = viewModel::openSettings
            )

            AppScreen.GAME -> GameScreen(
                uiState = uiState,
                onSquareClick = viewModel::onSquareClicked,
                onUndo = viewModel::undoLastMove,
                onHint = viewModel::requestHint,
                onFlip = viewModel::toggleBoardFlip,
                onRestart = viewModel::restartCurrentMatch,
                onOpenSettings = viewModel::openSettings,
                onBackToLobby = viewModel::returnToLobby,
                onDismissOutcome = viewModel::dismissOutcomeModal
            )
        }
    }

    if (uiState.showSettingsSheet) {
        SettingsBottomSheet(
            settings = uiState.settings,
            onSelectBoardTheme = viewModel::updateBoardTheme,
            onToggleForcedCapture = viewModel::updateForcedCapture,
            onToggleFlyingKings = viewModel::updateFlyingKings,
            onToggleShowMoveHints = viewModel::updateShowMoveHints,
            onToggleShowCoordinates = viewModel::updateShowCoordinates,
            onToggleHaptics = viewModel::updateHapticsEnabled,
            onDismiss = viewModel::closeSettings
        )
    }
}
