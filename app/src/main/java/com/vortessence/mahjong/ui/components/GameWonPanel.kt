package com.vortessence.mahjong.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.GameState
import com.vortessence.mahjong.data.model.WinSummary
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import com.vortessence.mahjong.ui.theme.GoldAccent
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Dark text on the gold "new best time" badge, readable in both themes. */
private val OnGold = Color(0xFF2B1A00)

/**
 * The celebration after the last pair, rising over the cleared table: an emblem, the time (and
 * whether it is a new best), and what to do next. In a wide window the actions sit beside the
 * rest, so it fits a phone on its side without scrolling.
 *
 * [winSummary] is null for the tutorial, which has no clock.
 */
@Composable
fun GameWonPanel(
    gameState: GameState,
    winSummary: WinSummary?,
    levelIndex: Int?,
    hasNextLevel: Boolean,
    animate: Boolean,
    onPlayAgain: () -> Unit,
    onNextLevel: () -> Unit,
    onChooseConstellation: () -> Unit,
    onDailyArchive: () -> Unit = {},
    nextDailyDate: LocalDate? = null,
    onNextDaily: () -> Unit = {},
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isTutorial = gameState.constellation.id == ConstellationRepository.TUTORIAL_ID
    val dailyDate = DailyChallengeGenerator.parseDailyDate(gameState.constellation.id)
    val title = stringResource(
        when {
            isTutorial -> R.string.won_tutorial_complete
            dailyDate != null -> R.string.won_daily_complete
            else -> R.string.won_constellation_complete
        }
    )
    val motion = MaterialTheme.motionScheme
    // Shown at once without animations, otherwise it grows in as the last pair disappears
    val visibleState = remember { MutableTransitionState(!animate).apply { targetState = true } }

    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier) {
        val wide = maxWidth > maxHeight && maxWidth >= 560.dp

        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.slowSpatialSpec(), initialScale = 0.85f),
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = if (wide) 720.dp else 440.dp)
                    .fillMaxWidth()
                    // Announced like a dialog when it appears
                    .semantics { paneTitle = title },
            ) {
                val header = @Composable {
                    WinHeader(
                        gameState = gameState,
                        title = title,
                        levelIndex = levelIndex,
                        dailyDate = dailyDate,
                    )
                }
                val summary = @Composable {
                    WinSummaryBlock(gameState = gameState, winSummary = winSummary, isTutorial = isTutorial)
                }
                val actions = @Composable {
                    WinActions(
                        hasNextLevel = hasNextLevel && levelIndex != null,
                        isDaily = dailyDate != null,
                        nextDailyDate = nextDailyDate,
                        onPlayAgain = onPlayAgain,
                        onNextLevel = onNextLevel,
                        onChooseConstellation = onChooseConstellation,
                        onDailyArchive = onDailyArchive,
                        onNextDaily = onNextDaily,
                        onShareDaily = if (dailyDate != null && winSummary != null) {
                            {
                                val shareText = formatDailyShareText(
                                    context = context,
                                    date = dailyDate,
                                    constellation = gameState.constellation,
                                    timeSeconds = winSummary.timeSeconds,
                                    movesCount = gameState.movesCount,
                                    isAssisted = gameState.isAssisted,
                                    streakDays = winSummary.dailyStreak,
                                )
                                shareDailyResult(context, shareText)
                            }
                        } else {
                            null
                        },
                        onMainMenu = onMainMenu,
                    )
                }

                if (wide) {
                    // The emblem goes above the buttons, where there is height to spare
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            header()
                            Spacer(modifier = Modifier.height(12.dp))
                            summary()
                        }
                        Spacer(modifier = Modifier.width(24.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            WinEmblem(size = 72.dp, animate = animate)
                            Spacer(modifier = Modifier.height(16.dp))
                            actions()
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 20.dp),
                    ) {
                        WinEmblem(size = 88.dp, animate = animate)
                        Spacer(modifier = Modifier.height(12.dp))
                        header()
                        Spacer(modifier = Modifier.height(20.dp))
                        summary()
                        Spacer(modifier = Modifier.height(24.dp))
                        actions()
                    }
                }
            }
        }
    }
}

@Composable
private fun WinHeader(
    gameState: GameState,
    title: String,
    levelIndex: Int?,
    dailyDate: LocalDate?,
) {
    Row(horizontalArrangement = Arrangement.Center) {
        repeat(gameState.constellation.difficulty.stars) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    Text(
        text = when {
            levelIndex != null -> stringResource(R.string.level_subtitle, levelIndex, gameState.constellation.name)
            dailyDate != null -> stringResource(
                R.string.daily_game_subtitle,
                formatDailyDate(dailyDate),
                gameState.constellation.name,
            )
            else -> gameState.constellation.name
        },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
    )
}

/** A trophy on a scalloped Expressive shape, which turns into place as the panel appears. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WinEmblem(size: Dp, animate: Boolean) {
    val motion = MaterialTheme.motionScheme
    val turn = remember { Animatable(if (animate) -0.25f else 0f) }
    val grow = remember { Animatable(if (animate) 0.4f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            coroutineScope {
                launch { turn.animateTo(0f, motion.slowSpatialSpec()) }
                launch { grow.animateTo(1f, motion.slowSpatialSpec()) }
            }
        }
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    rotationZ = turn.value * 360f
                    scaleX = grow.value
                    scaleY = grow.value
                }
                .background(MaterialTheme.colorScheme.primary, MaterialShapes.Cookie9Sided.toShape()),
        )
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .size(size * 0.5f)
                .graphicsLayer {
                    scaleX = grow.value
                    scaleY = grow.value
                },
        )
    }
}

/** The time and how it compares, then the moves and assists in smaller print. */
@Composable
private fun WinSummaryBlock(gameState: GameState, winSummary: WinSummary?, isTutorial: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (winSummary != null) {
            Text(
                text = stringResource(R.string.stat_time),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatTime(winSummary.timeSeconds),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            val previous = winSummary.previousBestSeconds
            when {
                winSummary.isNewBest && previous != null -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    NewBestBadge()
                    Spacer(modifier = Modifier.height(4.dp))
                    SmallPrint(stringResource(R.string.won_previous_best, formatTime(previous)))
                }
                previous != null -> SmallPrint(stringResource(R.string.best_time, formatTime(previous)))
                else -> SmallPrint(stringResource(R.string.won_first_completion))
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        SmallPrint(
            stringResource(
                R.string.details_separator,
                pluralStringResource(R.plurals.won_moves, gameState.movesCount, gameState.movesCount),
                stringResource(gameState.constellation.difficulty.labelRes),
            )
        )
        if (!isTutorial) {
            SmallPrint(
                text = if (gameState.isAssisted) {
                    stringResource(
                        R.string.won_assists,
                        gameState.hintsUsed,
                        gameState.undosUsed,
                        gameState.reshufflesUsed,
                    )
                } else {
                    stringResource(R.string.won_no_assists)
                },
            )
        }
    }
}

@Composable
private fun SmallPrint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun NewBestBadge(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(GoldAccent, CircleShape)
            .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = OnGold,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.won_new_best),
            style = MaterialTheme.typography.labelLarge,
            color = OnGold,
        )
    }
}

/** The next level (or share/another go) first, then the ways out in decreasing emphasis. */
@Composable
private fun WinActions(
    hasNextLevel: Boolean,
    isDaily: Boolean,
    nextDailyDate: LocalDate?,
    onPlayAgain: () -> Unit,
    onNextLevel: () -> Unit,
    onChooseConstellation: () -> Unit,
    onDailyArchive: () -> Unit,
    onNextDaily: () -> Unit,
    onShareDaily: (() -> Unit)?,
    onMainMenu: () -> Unit,
) {
    val height = ButtonDefaults.MediumContainerHeight
    val showNextDaily = isDaily && nextDailyDate != null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            isDaily && onShareDaily != null -> {
                PanelButton(
                    text = stringResource(R.string.won_share_result),
                    icon = Icons.Rounded.Share,
                    onClick = onShareDaily,
                    height = height,
                    filled = true,
                )
                if (nextDailyDate != null) {
                    PanelButton(
                        text = stringResource(R.string.won_next_daily, formatDailyDate(nextDailyDate)),
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = onNextDaily,
                        height = height,
                        filled = false,
                    )
                } else {
                    PanelButton(
                        text = stringResource(R.string.won_daily_archive),
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = onDailyArchive,
                        height = height,
                        filled = false,
                    )
                }
            }
            hasNextLevel -> {
                PanelButton(
                    text = stringResource(R.string.won_next_level),
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = onNextLevel,
                    height = height,
                    filled = true,
                )
                PanelButton(
                    text = stringResource(R.string.won_play_again),
                    icon = Icons.Rounded.Replay,
                    onClick = onPlayAgain,
                    height = height,
                    filled = false,
                )
            }
            else -> {
                PanelButton(
                    text = stringResource(R.string.won_play_again),
                    icon = Icons.Rounded.Replay,
                    onClick = onPlayAgain,
                    height = height,
                    filled = true,
                )
            }
        }
        if (showNextDaily && onShareDaily != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDailyArchive, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.won_daily_archive), textAlign = TextAlign.Center)
                }
                TextButton(onClick = onPlayAgain, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.won_play_again), textAlign = TextAlign.Center)
                }
            }
            TextButton(onClick = onMainMenu, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.won_main_menu), textAlign = TextAlign.Center)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isDaily && onShareDaily != null) {
                    TextButton(onClick = onPlayAgain, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.won_play_again), textAlign = TextAlign.Center)
                    }
                } else {
                    TextButton(onClick = onChooseConstellation, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.menu_choose_constellation), textAlign = TextAlign.Center)
                    }
                }
                TextButton(onClick = onMainMenu, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.won_main_menu), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

