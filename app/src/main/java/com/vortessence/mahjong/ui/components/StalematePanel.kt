package com.vortessence.mahjong.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R

/**
 * Shown when no more pairs can be found, or when the remaining tiles can no longer all be cleared:
 * a panel that rises from the bottom of the table, in the style of the win panel. The board stays
 * visible above it under a light shade, which also keeps it from being played on meanwhile.
 */
@Composable
fun StalematePanel(
    canUndo: Boolean,
    hasFreePairs: Boolean,
    animate: Boolean,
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
                        StalemateMessage(title = title, hasFreePairs = hasFreePairs)
                    }
                    val actions = @Composable {
                        StalemateActions(
                            canUndo = canUndo,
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

/** A shuffle sign on a scalloped Expressive shape, then what happened and what can be done. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StalemateMessage(title: String, hasFreePairs: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialShapes.Cookie9Sided.toShape()),
    ) {
        Icon(
            imageVector = Icons.Rounded.Shuffle,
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
}

@Composable
private fun StalemateActions(
    canUndo: Boolean,
    onReshuffle: () -> Unit,
    onUndoToWinnable: () -> Unit,
    onRestart: () -> Unit,
) {
    val height = ButtonDefaults.MediumContainerHeight
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PanelButton(
            text = stringResource(R.string.stalemate_reshuffle),
            icon = Icons.Rounded.Shuffle,
            onClick = onReshuffle,
            height = height,
            filled = true,
        )
        if (canUndo) {
            PanelButton(
                text = stringResource(R.string.stalemate_undo_to_winnable),
                icon = Icons.AutoMirrored.Rounded.Undo,
                onClick = onUndoToWinnable,
                height = height,
                filled = false,
            )
        }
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
) {
    val modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = height)
    val content: @Composable () -> Unit = {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
        )
        Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
    if (filled) {
        Button(
            onClick = onClick,
            shapes = ButtonDefaults.shapesFor(height),
            contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
            modifier = modifier,
        ) { content() }
    } else {
        FilledTonalButton(
            onClick = onClick,
            shapes = ButtonDefaults.shapesFor(height),
            contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
            modifier = modifier,
        ) { content() }
    }
}
