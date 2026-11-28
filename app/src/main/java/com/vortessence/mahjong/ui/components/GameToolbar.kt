package com.vortessence.mahjong.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalFloatingToolbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.GameState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/**
 * Space the floating toolbar takes up across its length: its height at the bottom of the screen,
 * or its width at the side. The board keeps its tiles clear of it. The toolbar is centred in this
 * space, whatever size its floating action button currently has.
 */
val GameToolbarThickness = 80.dp

/** How long the level name stays on screen when a game starts. */
private const val INTRO_CHIP_DURATION_MS = 2500L

/**
 * The game controls, floating over the table: an M3 Expressive floating toolbar with undo, the
 * clock and tiles left, and a menu, next to a floating action button for hints that shows how
 * many pairs are free. Laid out vertically at the side of the screen in landscape, where height
 * is precious.
 *
 * The clock is optional ([showTimer]); without it, the number of tiles left takes its place.
 */
@Composable
fun GameToolbar(
    gameState: GameState,
    // Read lazily so that only the clock recomposes every second
    timerSeconds: () -> Long,
    showTimer: Boolean,
    vertical: Boolean,
    onHintClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRestartClick: () -> Unit,
    onMainMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
        toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        toolbarContentColor = MaterialTheme.colorScheme.onSurface,
        fabContainerColor = MaterialTheme.colorScheme.primary,
        fabContentColor = MaterialTheme.colorScheme.onPrimary,
    )

    val undo: @Composable () -> Unit = {
        IconButton(
            onClick = onUndoClick,
            enabled = gameState.moveHistory.isNotEmpty()
        ) {
            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.undo))
        }
    }
    val status: @Composable (Modifier) -> Unit = { alignment ->
        GameStatus(
            remainingTiles = gameState.remainingTilesCount,
            timerSeconds = timerSeconds,
            showTimer = showTimer,
            modifier = alignment.padding(
                horizontal = if (vertical) 0.dp else 8.dp,
                vertical = if (vertical) 8.dp else 0.dp
            )
        )
    }
    val menu: @Composable () -> Unit = {
        GameMenu(onRestartClick = onRestartClick, onMainMenuClick = onMainMenuClick)
    }
    val hint: @Composable () -> Unit = {
        HintButton(
            availablePairs = gameState.availablePairsCount,
            colors = colors,
            onClick = onHintClick
        )
    }

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        if (vertical) {
            VerticalFloatingToolbar(
                expanded = true,
                floatingActionButton = hint,
                colors = colors,
            ) {
                menu()
                status(Modifier.align(Alignment.CenterHorizontally))
                undo()
            }
        } else {
            HorizontalFloatingToolbar(
                expanded = true,
                floatingActionButton = hint,
                colors = colors,
            ) {
                menu()
                status(Modifier.align(Alignment.CenterVertically))
                undo()
            }
        }
    }
}

/**
 * Two lines: the clock above the number of tiles left or, without the clock, the number of tiles
 * left above the word "tiles".
 */
@Composable
private fun GameStatus(
    remainingTiles: Int,
    timerSeconds: () -> Long,
    showTimer: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        if (showTimer) {
            StatusValue(formatTime(timerSeconds()))
            StatusLabel(pluralStringResource(R.plurals.tile_count, remainingTiles, remainingTiles))
        } else {
            StatusValue(remainingTiles.toString())
            StatusLabel(pluralStringResource(R.plurals.tiles_left_label, remainingTiles))
        }
    }
}

@Composable
private fun StatusValue(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun StatusLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/** The floating action button for hints, with the number of free pairs as a badge. */
@Composable
private fun HintButton(
    availablePairs: Int,
    colors: FloatingToolbarColors,
    onClick: () -> Unit,
) {
    val canHint = availablePairs > 0
    val description = pluralStringResource(R.plurals.hint_pairs_available, availablePairs, availablePairs)
    // The toolbar sizes its FAB through these constraints, so both fill them. The badge sits on
    // the button's corner, like a notification count, rather than over the bulb.
    Box(modifier = Modifier.fillMaxSize()) {
        FloatingToolbarDefaults.StandardFloatingActionButton(
            onClick = { if (canHint) onClick() },
            containerColor = colors.fabContainerColor,
            contentColor = colors.fabContentColor,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = description,
                modifier = Modifier.alpha(if (canHint) 1f else 0.5f)
            )
        }
        Badge(
            containerColor = if (canHint) {
                MaterialTheme.colorScheme.inverseSurface
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
            contentColor = if (canHint) {
                MaterialTheme.colorScheme.inverseOnSurface
            } else {
                MaterialTheme.colorScheme.onErrorContainer
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-4).dp)
                // Already part of the button's description
                .clearAndSetSemantics {}
        ) {
            Text(availablePairs.toString())
        }
    }
}

/** Less frequent actions: restarting, which is destructive, and leaving the game. */
@Composable
private fun GameMenu(
    onRestartClick: () -> Unit,
    onMainMenuClick: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.restart)) },
                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                onClick = {
                    expanded = false
                    onRestartClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.game_menu_main_menu)) },
                leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                onClick = {
                    expanded = false
                    onMainMenuClick()
                }
            )
        }
    }
}

/**
 * The level's name and difficulty, shown briefly when a game starts, then making way for the
 * board. It has no touch handling, so taps on tiles beneath it still go through.
 */
@Composable
fun GameIntroChip(
    title: String,
    difficulty: String,
    gameKey: Any,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val visibleState = remember(gameKey) { MutableTransitionState(!animate) }
    LaunchedEffect(gameKey) {
        visibleState.targetState = true
        delay(INTRO_CHIP_DURATION_MS.milliseconds)
        visibleState.targetState = false
    }

    AnimatedVisibility(
        visibleState = visibleState,
        enter = if (animate) fadeIn() + scaleIn(initialScale = 0.85f) else EnterTransition.None,
        exit = if (animate) fadeOut() + slideOutVertically { -it } else ExitTransition.None,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Text(
                text = difficulty,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

fun formatTime(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
