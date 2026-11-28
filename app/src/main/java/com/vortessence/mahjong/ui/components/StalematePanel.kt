package com.vortessence.mahjong.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.ui.viewmodel.WayBackStatus
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/** How long the label naming the pair that led into a dead end stays; its highlight stays on. */
private val DEAD_END_LABEL_DURATION = 4.seconds

/**
 * Shown when no more pairs can be found, or when the remaining tiles can no longer all be cleared:
 * a panel that rises from the bottom of the table, in the style of the win panel. The board stays
 * visible above it under a light shade, which also keeps it from being played on meanwhile.
 *
 * In a dead end pairs are still visible on the board, so the panel says plainly that the game was
 * stopped early on purpose, and since when it can't be won, rather than that no moves are left.
 */
@Composable
fun StalematePanel(
    canUndo: Boolean,
    hasFreePairs: Boolean,
    animate: Boolean,
    // How many moves back the last winnable position lies, once known
    movesToWinnable: Int?,
    // Whether that is still being worked out, or the moves are being taken back
    wayBackStatus: WayBackStatus,
    onReshuffle: () -> Unit,
    // Takes back as many moves as needed, a single undo rarely escapes a dead end
    onUndoToWinnable: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    // The panel keeps clear of these; the shade itself covers the whole table
    insets: WindowInsets = WindowInsets(0),
) {
    val title = stringResource(
        if (hasFreePairs) R.string.stalemate_title_dead_end else R.string.stalemate_title
    )
    val motion = MaterialTheme.motionScheme
    val visibleState = remember { MutableTransitionState(!animate).apply { targetState = true } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.32f))
            // Taps on the shade do nothing, rather than reaching the tiles underneath
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(insets),
        ) {
            val wide = maxWidth > maxHeight && maxWidth >= 560.dp
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(motion.defaultEffectsSpec()) +
                    slideInVertically(motion.defaultSpatialSpec()) { it / 2 },
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .padding(12.dp)
                        .widthIn(max = if (wide) 720.dp else 480.dp)
                        .fillMaxWidth()
                        .semantics { paneTitle = title },
                ) {
                    val message = @Composable {
                        StalemateMessage(title = title, hasFreePairs = hasFreePairs, movesToWinnable = movesToWinnable)
                    }
                    val actions = @Composable {
                        StalemateActions(
                            canUndo = canUndo,
                            movesToWinnable = movesToWinnable,
                            wayBackStatus = wayBackStatus,
                            onReshuffle = onReshuffle,
                            onUndoToWinnable = onUndoToWinnable,
                            onRestart = onRestart,
                        )
                    }
                    if (wide) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(24.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f),
                            ) { message() }
                            Spacer(modifier = Modifier.width(24.dp))
                            Column(modifier = Modifier.weight(1f)) { actions() }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
                        ) {
                            message()
                            Spacer(modifier = Modifier.height(20.dp))
                            actions()
                        }
                    }
                }
            }
        }
    }
}

/** A sign on a scalloped Expressive shape, then what happened and since when. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StalemateMessage(title: String, hasFreePairs: Boolean, movesToWinnable: Int?) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialShapes.Cookie9Sided.toShape()),
    ) {
        Icon(
            imageVector = if (hasFreePairs) Icons.Rounded.DoNotDisturbOn else Icons.Rounded.Shuffle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(28.dp),
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(
            if (hasFreePairs) R.string.stalemate_message_dead_end else R.string.stalemate_message_no_pairs
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    if (movesToWinnable != null) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = pluralStringResource(R.plurals.stalemate_unwinnable_since, movesToWinnable, movesToWinnable),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
    // Only a dead end stops the game early; without a free pair it ends either way
    if (hasFreePairs) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.stalemate_settings_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Going back comes first when possible: it keeps the deal and shows where it went wrong, while a
 * reshuffle changes the tiles.
 *
 * Working out how far back to go can take a few seconds on big boards. Meanwhile the button
 * shows a spinner; tapping it then is fine, the moves are taken back as soon as that's known.
 */
@Composable
private fun StalemateActions(
    canUndo: Boolean,
    movesToWinnable: Int?,
    wayBackStatus: WayBackStatus,
    onReshuffle: () -> Unit,
    onUndoToWinnable: () -> Unit,
    onRestart: () -> Unit,
) {
    val height = ButtonDefaults.MediumContainerHeight
    val goingBack = wayBackStatus == WayBackStatus.GOING_BACK
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (canUndo) {
            PanelButton(
                text = when {
                    movesToWinnable != null ->
                        pluralStringResource(R.plurals.go_back_moves, movesToWinnable, movesToWinnable)
                    goingBack -> stringResource(R.string.stalemate_finding_way_back)
                    else -> stringResource(R.string.stalemate_undo_to_winnable)
                },
                icon = Icons.AutoMirrored.Rounded.Undo,
                onClick = onUndoToWinnable,
                height = height,
                filled = true,
                busy = movesToWinnable == null && wayBackStatus != WayBackStatus.IDLE,
                enabled = !goingBack,
            )
        }
        PanelButton(
            text = stringResource(R.string.stalemate_reshuffle),
            icon = Icons.Rounded.Shuffle,
            onClick = onReshuffle,
            height = height,
            filled = !canUndo,
            enabled = !goingBack,
        )
        TextButton(onClick = onRestart) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.stalemate_restart))
        }
    }
}

/**
 * After going back to the last winnable position: names the pair highlighted on the board, the
 * one whose removal led into the dead end, in that pair's highlight colour. Like the intro chip
 * it has no touch handling, so taps on tiles beneath it still go through, and it makes way after
 * a few seconds, as it lies over the top of the board; the highlight itself stays.
 */
@Composable
fun DeadEndMoveLabel(
    deadEndPair: Pair<Int, Int>?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(deadEndPair) {
        visible = deadEndPair != null
        if (visible) {
            delay(DEAD_END_LABEL_DURATION)
            visible = false
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = if (animate) fadeIn() + scaleIn(initialScale = 0.85f) else EnterTransition.None,
        exit = if (animate) fadeOut() + slideOutVertically { -it } else ExitTransition.None,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(TileRenderer.Highlight.DEAD_END.color)
            )
            Text(
                text = stringResource(R.string.dead_end_move_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * A full-width button with an icon, filled for the main action or tonal for the next one. It grows
 * to a second line rather than cutting off a long label on a narrow screen.
 */
@Composable
internal fun PanelButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    height: Dp,
    filled: Boolean,
    // A spinner in place of the icon, while what the button does is still being worked out
    busy: Boolean = false,
    enabled: Boolean = true,
) {
    val modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = height)
    val content: @Composable () -> Unit = {
        if (busy) {
            CircularProgressIndicator(
                color = LocalContentColor.current,
                strokeWidth = 2.5.dp,
                modifier = Modifier
                    .size(ButtonDefaults.iconSizeFor(height))
                    .padding(2.dp),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
            )
        }
        Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shapes = ButtonDefaults.shapesFor(height),
            contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
            modifier = modifier,
        ) { content() }
    } else {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            shapes = ButtonDefaults.shapesFor(height),
            contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
            modifier = modifier,
        ) { content() }
    }
}
