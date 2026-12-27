package com.vortessence.mahjong.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.GameState
import com.vortessence.mahjong.data.model.WinSummary
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import com.vortessence.mahjong.engine.TutorialStep
import com.vortessence.mahjong.ui.components.DeadEndMoveLabel
import com.vortessence.mahjong.ui.components.formatDailyDate
import com.vortessence.mahjong.ui.viewmodel.WayBackStatus
import com.vortessence.mahjong.ui.components.GameIntroChip
import com.vortessence.mahjong.ui.components.GameToolbar
import com.vortessence.mahjong.ui.components.GameToolbarThickness
import com.vortessence.mahjong.ui.components.GameWonPanel
import com.vortessence.mahjong.ui.components.MahjongBoard
import com.vortessence.mahjong.ui.components.StalematePanel
import com.vortessence.mahjong.ui.components.TutorialCard
import java.time.LocalDate

/** Distance between the floating toolbar and the edge of the screen (beyond the system bars). */
private val TOOLBAR_SCREEN_OFFSET = 8.dp

/** Space between the tiles and the floating toolbar. */
private val TOOLBAR_BOARD_GAP = 4.dp

/** Space between the tiles and the screen edges that have no toolbar (beyond the system bars). */
private val BOARD_EDGE_MARGIN_HORIZONTAL = 20.dp
private val BOARD_EDGE_MARGIN_VERTICAL = 12.dp

/** Extra clearance beyond the system gesture zones (such as the edge back swipe). */
private val BOARD_GESTURE_MARGIN = 8.dp

@Composable
fun GameScreen(
    gameState: GameState?,
    // Read lazily so the clock ticking does not recompose the whole screen
    timerSeconds: () -> Long = { 0L },
    // The time of the won game against the best before it; null for the tutorial
    winSummary: WinSummary? = null,
    levelIndex: Int?,
    settings: GameSettings = GameSettings(),
    tutorialStep: TutorialStep? = null,
    totalLevels: Int = ConstellationRepository.totalLevels,
    onBack: () -> Unit,
    onTileClick: (Int) -> Unit,
    onTileMatch: () -> Unit = {},
    onHint: () -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onReshuffle: () -> Unit,
    onUndoToWinnable: () -> Unit = onUndo,
    // Once known for a dead end: how many moves back the last winnable position lies
    movesToWinnable: Int? = null,
    // Set while Undo asks whether to go back that many moves rather than just one
    undoPromptMoves: Int? = null,
    onUndoSingleMove: () -> Unit = onUndo,
    onDismissUndoPrompt: () -> Unit = {},
    wayBackStatus: WayBackStatus = WayBackStatus.IDLE,
    // After going back: the pair whose removal led into the dead end
    deadEndPair: Pair<Int, Int>? = null,
    onNextLevel: () -> Unit,
    onChooseConstellation: () -> Unit,
    onDailyArchive: () -> Unit = {},
    nextDailyDate: LocalDate? = null,
    onNextDaily: () -> Unit = {},
    onMainMenu: () -> Unit,
    onTutorialContinue: () -> Unit = {},
    onSettingsChanged: (GameSettings) -> Unit = {},
) {
    // Back is handled in MahjongApp, which animates the predictive back gesture

    var showRestartConfirmation by rememberSaveable { mutableStateOf(false) }

    // The system bar icons over the table are set in MahjongApp, for all screens in one place

    if (gameState == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    val hasNextLevel = (levelIndex != null) && (levelIndex < totalLevels)
    val dailyDate = DailyChallengeGenerator.parseDailyDate(gameState.constellation.id)
    val showsStalemate = gameState.showsStalemate(settings.warnDeadEnds)
    val goingBack = wayBackStatus == WayBackStatus.GOING_BACK
    val deadEndTileIds = deadEndPair?.let { setOf(it.first, it.second) } ?: emptySet()

    val tutorialHighlights = when {
        tutorialStep == null -> emptySet()
        tutorialStep.highlightFreeTiles -> gameState.tiles.filter { it.isFree }.map { it.id }.toSet()
        else -> tutorialStep.targetTileIds
    }

    // The scaffold measures the tutorial card before the board, so the board can keep its tiles
    // clear of the card from the very first frame, while the table still runs underneath it
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            // Makes way for the win panel once the last pair is gone
            if (tutorialStep != null && !gameState.isWon) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                ) {
                    TutorialCard(
                        step = tutorialStep,
                        settings = settings,
                        onContinue = onTutorialContinue,
                        onSettingsChanged = onSettingsChanged,
                        onExit = onBack,
                    )
                }
            }
        }
    ) { scaffoldPadding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // The tutorial card replaces the toolbar. In landscape, height is scarce: the toolbar
            // goes to the side.
            val toolbarPosition = when {
                tutorialStep != null -> ToolbarPosition.NONE
                maxWidth > maxHeight -> ToolbarPosition.END
                else -> ToolbarPosition.BOTTOM
            }
            val insets = WindowInsets.safeDrawing
            val boardPadding = boardContentPadding(
                insets = insets.asPaddingValues(),
                gestureInsets = WindowInsets.systemGestures.asPaddingValues(),
                toolbarPosition = toolbarPosition,
                bottomBarHeight = scaffoldPadding.calculateBottomPadding(),
                layoutDirection = LocalLayoutDirection.current
            )

            MahjongBoard(
                gameState = gameState,
                settings = settings,
                highlightedTileIds = tutorialHighlights,
                deadEndTileIds = deadEndTileIds,
                contentPadding = boardPadding,
                onTileClick = onTileClick,
                onTileMatch = onTileMatch,
                modifier = Modifier.fillMaxSize()
            )

            if (toolbarPosition != ToolbarPosition.NONE) {
                GameIntroChip(
                    title = when {
                        levelIndex != null -> stringResource(
                            R.string.level_subtitle,
                            levelIndex,
                            gameState.constellation.name,
                        )
                        dailyDate != null -> stringResource(
                            R.string.daily_game_subtitle,
                            formatDailyDate(dailyDate),
                            gameState.constellation.name,
                        )
                        else -> gameState.constellation.name
                    },
                    difficulty = stringResource(gameState.constellation.difficulty.labelRes),
                    gameKey = gameState.constellation.id,
                    animate = settings.animationsEnabled,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(insets)
                        .padding(top = BOARD_EDGE_MARGIN_VERTICAL)
                )

                DeadEndMoveLabel(
                    deadEndPair = deadEndPair,
                    animate = settings.animationsEnabled,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(insets)
                        .padding(top = BOARD_EDGE_MARGIN_VERTICAL)
                )

                val verticalToolbar = toolbarPosition == ToolbarPosition.END
                // Slides off the table when the game is won or stuck, leaving the stage to the panel
                AnimatedVisibility(
                    // Also while the moves are taken back, or while the final pair is still smashing
                    visible = !gameState.isWon && gameState.remainingTilesCount > 0 && !showsStalemate && !goingBack,
                    enter = if (settings.animationsEnabled) fadeIn() else EnterTransition.None,
                    exit = if (settings.animationsEnabled) {
                        fadeOut() + if (verticalToolbar) {
                            slideOutHorizontally { it }
                        } else {
                            slideOutVertically { it }
                        }
                    } else {
                        ExitTransition.None
                    },
                    modifier = Modifier
                        .align(if (verticalToolbar) Alignment.CenterEnd else Alignment.BottomCenter)
                        .windowInsetsPadding(insets)
                        .padding(TOOLBAR_SCREEN_OFFSET)
                ) {
                    GameToolbar(
                        gameState = gameState,
                        timerSeconds = timerSeconds,
                        showTimer = settings.showTimer,
                        vertical = verticalToolbar,
                        onHintClick = onHint,
                        onUndoClick = onUndo,
                        onRestartClick = {
                            // Nothing to lose before the first match, so skip the confirmation
                            if (gameState.moveHistory.isEmpty()) onRestart() else showRestartConfirmation = true
                        },
                        onMainMenuClick = onBack,
                        // Exactly as thick as the space the board keeps clear for it
                        modifier = if (verticalToolbar) {
                            Modifier.width(GameToolbarThickness)
                        } else {
                            Modifier.height(GameToolbarThickness)
                        }
                    )
                }
            }

            // The celebration, over the cleared table
            if (gameState.isWon) {
                GameWonPanel(
                    gameState = gameState,
                    winSummary = winSummary,
                    levelIndex = levelIndex,
                    hasNextLevel = hasNextLevel,
                    animate = settings.animationsEnabled,
                    onPlayAgain = onRestart,
                    onNextLevel = onNextLevel,
                    onChooseConstellation = onChooseConstellation,
                    onDailyArchive = onDailyArchive,
                    nextDailyDate = nextDailyDate,
                    onNextDaily = onNextDaily,
                    onMainMenu = onMainMenu,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(insets)
                )
            }

            // No more moves, or no way left to clear the board
            if (showsStalemate) {
                StalematePanel(
                    canUndo = gameState.moveHistory.isNotEmpty(),
                    hasFreePairs = gameState.availablePairsCount > 0,
                    movesToWinnable = movesToWinnable,
                    wayBackStatus = wayBackStatus,
                    animate = settings.animationsEnabled,
                    onReshuffle = onReshuffle,
                    onUndoToWinnable = onUndoToWinnable,
                    onRestart = onRestart,
                    insets = insets,
                )
            }
        }
    }

    // Undo in a dead end that one move back doesn't escape (with early warnings turned off)
    if (undoPromptMoves != null) {
        AlertDialog(
            onDismissRequest = onDismissUndoPrompt,
            title = { Text(stringResource(R.string.undo_prompt_title)) },
            text = {
                Text(
                    pluralStringResource(R.plurals.undo_prompt_message, undoPromptMoves, undoPromptMoves)
                )
            },
            confirmButton = {
                TextButton(onClick = onUndoToWinnable) {
                    Text(pluralStringResource(R.plurals.go_back_moves, undoPromptMoves, undoPromptMoves))
                }
            },
            dismissButton = {
                TextButton(onClick = onUndoSingleMove) {
                    Text(stringResource(R.string.undo_prompt_single))
                }
            }
        )
    }

    if (showRestartConfirmation) {
        AlertDialog(
            onDismissRequest = { showRestartConfirmation = false },
            title = { Text(stringResource(R.string.restart_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        if (dailyDate != null) R.string.restart_confirm_message_daily
                        else R.string.restart_confirm_message,
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartConfirmation = false
                        onRestart()
                    }
                ) {
                    Text(stringResource(R.string.restart))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

/** Where the floating toolbar is; the tutorial has none, as its instruction card replaces it. */
private enum class ToolbarPosition { BOTTOM, END, NONE }

/**
 * Where the tiles may go: clear of the system bars, display cutouts and system gesture zones (so
 * edge tiles don't fight the system back swipe), with a little margin, and clear of the floating
 * toolbar along the bottom (or the end, in landscape) or of the tutorial's instruction card
 * ([bottomBarHeight], which already includes the navigation bar). The table itself still fills the
 * whole screen.
 */
private fun boardContentPadding(
    insets: PaddingValues,
    gestureInsets: PaddingValues,
    toolbarPosition: ToolbarPosition,
    bottomBarHeight: Dp,
    layoutDirection: LayoutDirection,
): PaddingValues {
    val toolbarSpace = TOOLBAR_SCREEN_OFFSET + GameToolbarThickness + TOOLBAR_BOARD_GAP
    val start = maxOf(
        insets.calculateStartPadding(layoutDirection) + BOARD_EDGE_MARGIN_HORIZONTAL,
        gestureInsets.calculateStartPadding(layoutDirection) + BOARD_GESTURE_MARGIN,
    )
    val top = maxOf(
        insets.calculateTopPadding() + BOARD_EDGE_MARGIN_VERTICAL,
        gestureInsets.calculateTopPadding() + BOARD_GESTURE_MARGIN,
    )
    val end = if (toolbarPosition == ToolbarPosition.END) {
        insets.calculateEndPadding(layoutDirection) + toolbarSpace
    } else {
        maxOf(
            insets.calculateEndPadding(layoutDirection) + BOARD_EDGE_MARGIN_HORIZONTAL,
            gestureInsets.calculateEndPadding(layoutDirection) + BOARD_GESTURE_MARGIN,
        )
    }
    val bottom = when {
        toolbarPosition == ToolbarPosition.BOTTOM -> insets.calculateBottomPadding() + toolbarSpace
        bottomBarHeight > 0.dp -> bottomBarHeight + BOARD_EDGE_MARGIN_VERTICAL
        else -> maxOf(
            insets.calculateBottomPadding() + BOARD_EDGE_MARGIN_VERTICAL,
            gestureInsets.calculateBottomPadding() + BOARD_GESTURE_MARGIN,
        )
    }
    return PaddingValues(start = start, top = top, end = end, bottom = bottom)
}

