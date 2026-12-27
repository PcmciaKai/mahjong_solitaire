package com.vortessence.mahjong

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.vortessence.mahjong.data.model.ContinueInfo
import com.vortessence.mahjong.data.model.DailyChallengeInfo
import com.vortessence.mahjong.ui.components.formatDailyDate
import com.vortessence.mahjong.ui.screens.ConstellationSelectScreen
import com.vortessence.mahjong.ui.screens.DailyArchiveScreen
import com.vortessence.mahjong.ui.screens.GameScreen
import com.vortessence.mahjong.ui.screens.LevelSelectScreen
import com.vortessence.mahjong.ui.screens.MainMenuScreen
import com.vortessence.mahjong.ui.screens.SettingsScreen
import com.vortessence.mahjong.ui.screens.StatsScreen
import com.vortessence.mahjong.ui.theme.MahjongTheme
import com.vortessence.mahjong.ui.viewmodel.MahjongViewModel
import com.vortessence.mahjong.ui.viewmodel.PendingGameReplace
import com.vortessence.mahjong.ui.viewmodel.Screen

/** How small a screen gets at the end of a back gesture, as in the system's own animation. */
private const val PREDICTIVE_BACK_MIN_SCALE = 0.9f

/** How long switching between screens fades, when not driven by a back gesture. */
private const val SCREEN_FADE_MS = 220

@Composable
fun MahjongApp(viewModel: MahjongViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val levelIndex by viewModel.currentLevelIndex.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val dailyInfo by viewModel.dailyInfo.collectAsStateWithLifecycle()
    val continueInfo by viewModel.continueInfo.collectAsStateWithLifecycle()
    val regularContinueInfo by viewModel.regularContinueInfo.collectAsStateWithLifecycle()
    val dailyContinueInfo by viewModel.dailyContinueInfo.collectAsStateWithLifecycle()
    val pendingGameReplace by viewModel.pendingGameReplace.collectAsStateWithLifecycle()
    val archiveInitialDate by viewModel.archiveInitialDate.collectAsStateWithLifecycle()
    val nextUncompletedDailyDate by viewModel.nextUncompletedDailyDate.collectAsStateWithLifecycle()
    val tutorialStep by viewModel.tutorialStep.collectAsStateWithLifecycle()
    val winSummary by viewModel.winSummary.collectAsStateWithLifecycle()
    val movesToWinnable by viewModel.movesToWinnable.collectAsStateWithLifecycle()
    val undoPrompt by viewModel.undoPrompt.collectAsStateWithLifecycle()
    val wayBackStatus by viewModel.wayBackStatus.collectAsStateWithLifecycle()
    val deadEndPair by viewModel.deadEndPair.collectAsStateWithLifecycle()
    // Not delegated: it is only read inside the game toolbar, so ticks don't recompose the app
    val timerSeconds = viewModel.timerSeconds.collectAsStateWithLifecycle()

    val goToMainMenu = { viewModel.navigateTo(Screen.MainMenu) }

    // Every screen goes back to the main menu, and the main menu leaves the app. While the back
    // gesture is in progress, the screen shrinks towards the edge it is swiped from, with the main
    // menu already waiting behind it (Android's predictive back).
    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    val backGesture = (backState.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent
    // Once a gesture completes, the screen has already made way: switch without fading again
    var switchInstantly by remember { mutableStateOf(false) }
    NavigationBackHandler(
        state = backState,
        isBackEnabled = currentScreen != Screen.MainMenu,
        onBackCompleted = {
            switchInstantly = true
            goToMainMenu()
        },
    )
    LaunchedEffect(currentScreen) { switchInstantly = false }

    MahjongTheme(darkMode = settings.darkMode) {
        ScreenSystemBars(screen = currentScreen)
        Box(modifier = Modifier.fillMaxSize()) {
            if (backGesture != null && currentScreen != Screen.MainMenu) {
                MainMenu(
                    viewModel = viewModel,
                    continueInfo = continueInfo,
                    dailyContinueInfo = dailyContinueInfo,
                    dailyInfo = dailyInfo,
                )
                // Lifts as the gesture goes on, so the menu comes forward
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f * (1f - backGesture.progress)))
                )
            }

            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    if (switchInstantly || !settings.animationsEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val fadeMs = settings.animationSpeed.scaleDuration(SCREEN_FADE_MS)
                        fadeIn(tween(fadeMs)) togetherWith fadeOut(tween(fadeMs))
                    }
                },
                label = "ScreenTransition",
                modifier = Modifier.predictiveBack(backGesture),
            ) { screen ->
                when (screen) {
                    is Screen.MainMenu -> MainMenu(
                        viewModel = viewModel,
                        continueInfo = continueInfo,
                        dailyContinueInfo = dailyContinueInfo,
                        dailyInfo = dailyInfo,
                    )

                    is Screen.LevelSelect -> {
                        LevelSelectScreen(
                            stats = stats,
                            isTablet = viewModel.isTablet,
                            chapters = viewModel.currentChapters,
                            regularContinueInfo = regularContinueInfo,
                            onLevelSelected = { level -> viewModel.startLevel(level) },
                            onBack = goToMainMenu,
                        )
                    }

                    is Screen.ConstellationSelect -> {
                        ConstellationSelectScreen(
                            stats = stats,
                            regularContinueInfo = regularContinueInfo,
                            onConstellationSelected = { constellation -> viewModel.startConstellation(constellation) },
                            onBack = goToMainMenu,
                        )
                    }

                    is Screen.DailyArchive -> {
                        DailyArchiveScreen(
                            dailyStats = stats.dailyStats,
                            today = today,
                            continueInfo = dailyContinueInfo,
                            initialDate = archiveInitialDate?.takeIf { !it.isAfter(today) } ?: today,
                            onPlayDate = { date -> viewModel.startDailyChallenge(date) },
                            onBack = goToMainMenu,
                        )
                    }

                    is Screen.Game -> {
                        GameScreen(
                            gameState = gameState,
                            timerSeconds = { timerSeconds.value },
                            winSummary = winSummary,
                            levelIndex = levelIndex,
                            settings = settings,
                            tutorialStep = tutorialStep,
                            totalLevels = viewModel.currentLevelConstellations.size,
                            onBack = goToMainMenu,
                            onTileClick = { tileId -> viewModel.onTileTapped(tileId) },
                            onTileMatch = { viewModel.playTileMatch() },
                            onHint = { viewModel.requestHint() },
                            onUndo = { viewModel.undo() },
                            onRestart = { viewModel.restartGame() },
                            onReshuffle = { viewModel.reshuffle() },
                            onUndoToWinnable = { viewModel.undoToWinnable() },
                            movesToWinnable = movesToWinnable,
                            undoPromptMoves = undoPrompt,
                            onUndoSingleMove = { viewModel.undoSingleMove() },
                            onDismissUndoPrompt = { viewModel.dismissUndoPrompt() },
                            wayBackStatus = wayBackStatus,
                            deadEndPair = deadEndPair,
                            onNextLevel = { viewModel.playNextLevel() },
                            onChooseConstellation = { viewModel.navigateTo(Screen.ConstellationSelect) },
                            onDailyArchive = { viewModel.navigateTo(Screen.DailyArchive) },
                            nextDailyDate = nextUncompletedDailyDate,
                            onNextDaily = { viewModel.playNextDaily() },
                            onMainMenu = goToMainMenu,
                            onTutorialContinue = { viewModel.advanceTutorial() },
                            onSettingsChanged = { updated -> viewModel.updateSettings(updated) },
                        )
                    }

                    is Screen.Settings -> {
                        SettingsScreen(
                            settings = settings,
                            onSettingsChanged = { updated -> viewModel.updateSettings(updated) },
                            onBack = goToMainMenu,
                        )
                    }

                    is Screen.Stats -> {
                        StatsScreen(
                            stats = stats,
                            isTablet = viewModel.isTablet,
                            today = today,
                            onDailyArchive = { viewModel.navigateTo(Screen.DailyArchive) },
                            onBack = goToMainMenu,
                        )
                    }
                }
            }
        }

        pendingGameReplace?.let { pending ->
            ReplaceGameConfirmDialog(
                pending = pending,
                onConfirm = { viewModel.confirmPendingGameReplace() },
                onDismiss = { viewModel.dismissPendingGameReplace() },
            )
        }
    }
}

@Composable
private fun ReplaceGameConfirmDialog(
    pending: PendingGameReplace,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val existing = pending.existing
    val remainingText = pluralStringResource(
        R.plurals.tiles_remaining,
        existing.remainingTiles,
        existing.remainingTiles,
    )
    val message = when {
        existing.dailyDate != null -> stringResource(
            R.string.replace_game_message_daily,
            formatDailyDate(existing.dailyDate),
            existing.constellationName,
            remainingText,
        )
        existing.levelIndex != null -> stringResource(
            R.string.replace_game_message_level,
            existing.levelIndex,
            existing.constellationName,
            remainingText,
        )
        else -> stringResource(
            R.string.replace_game_message_constellation,
            existing.constellationName,
            remainingText,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.replace_game_title)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.replace_game_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/**
 * The status and navigation bar icons for the screen being shown, decided here in one place so
 * screens fading in and out never overwrite each other's choice. Icons are light over dark
 * ground: the dark theme, the game's table (dark in either theme, with no scrim behind the
 * navigation bar), and the red poster at the top of the main menu in portrait.
 */
@Composable
private fun ScreenSystemBars(screen: Screen) {
    val activity = LocalActivity.current ?: return
    val view = LocalView.current
    if (view.isInEditMode) return
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isPortrait = LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE
    val lightStatusIcons = isDark || screen == Screen.Game || (screen == Screen.MainMenu && isPortrait)
    val lightNavigationIcons = isDark || screen == Screen.Game
    val navigationScrim = screen != Screen.Game
    // Keyed on the theme too: the theme sets up the bars again when it changes, after which
    // these have to be applied again
    DisposableEffect(activity, isDark, lightStatusIcons, lightNavigationIcons, navigationScrim) {
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !lightStatusIcons
        controller.isAppearanceLightNavigationBars = !lightNavigationIcons
        activity.window.isNavigationBarContrastEnforced = navigationScrim
        onDispose {}
    }
}

@Composable
private fun MainMenu(
    viewModel: MahjongViewModel,
    continueInfo: ContinueInfo?,
    dailyContinueInfo: ContinueInfo?,
    dailyInfo: DailyChallengeInfo,
) {
    MainMenuScreen(
        continueInfo = continueInfo,
        dailyContinueInfo = dailyContinueInfo,
        dailyInfo = dailyInfo,
        onContinue = { viewModel.continueGame() },
        onDailyChallenge = { viewModel.startDailyChallenge() },
        onDailyArchive = { viewModel.navigateTo(Screen.DailyArchive) },
        onPlayLevels = { viewModel.navigateTo(Screen.LevelSelect) },
        onChooseConstellation = { viewModel.navigateTo(Screen.ConstellationSelect) },
        onStats = { viewModel.navigateTo(Screen.Stats) },
        onSettings = { viewModel.navigateTo(Screen.Settings) },
    )
}

/**
 * Shrinks the screen with the back gesture, shifts it towards the edge the gesture started from
 * and rounds its corners, following Android's guidance for in-app predictive back.
 */
private fun Modifier.predictiveBack(gesture: NavigationEvent?): Modifier =
    if (gesture == null) {
        this
    } else {
        graphicsLayer {
            val progress = gesture.progress
            val scale = 1f - (1f - PREDICTIVE_BACK_MIN_SCALE) * progress
            scaleX = scale
            scaleY = scale
            val maxShift = size.width / 20f - 8.dp.toPx()
            translationX = when (gesture.swipeEdge) {
                NavigationEvent.EDGE_LEFT -> maxShift * progress
                NavigationEvent.EDGE_RIGHT -> -maxShift * progress
                else -> 0f
            }
            shape = RoundedCornerShape(32.dp * progress)
            clip = true
        }
    }
