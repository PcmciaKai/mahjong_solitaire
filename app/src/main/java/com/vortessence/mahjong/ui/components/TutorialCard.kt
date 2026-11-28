package com.vortessence.mahjong.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.engine.TutorialAction
import com.vortessence.mahjong.engine.TutorialScript
import com.vortessence.mahjong.engine.TutorialStep

/**
 * Instruction panel floating over the bottom of the table while the guided tutorial runs. It
 * takes the place of the game toolbar, so it also has the way out of the tutorial.
 */
@Composable
fun TutorialCard(
    step: TutorialStep,
    settings: GameSettings,
    onContinue: () -> Unit,
    onSettingsChanged: (GameSettings) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .padding(12.dp)
            // Readable line lengths in landscape and on tablets
            .widthIn(max = 560.dp)
            .fillMaxWidth()
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (settings.animationsEnabled) {
                    fadeIn() togetherWith fadeOut()
                } else {
                    EnterTransition.None togetherWith ExitTransition.None
                }
            },
            label = "TutorialStep",
        ) { current ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp, top = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.tutorial_step_counter,
                            TutorialScript.steps.indexOf(current) + 1,
                            TutorialScript.steps.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onExit) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.tutorial_exit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = stringResource(current.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(current.messageRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (current.showSettingsToggles) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingToggle(
                        title = stringResource(R.string.settings_highlight_free),
                        checked = settings.highlightFreeTiles,
                        onCheckedChange = { onSettingsChanged(settings.copy(highlightFreeTiles = it)) }
                    )
                    SettingToggle(
                        title = stringResource(R.string.settings_corner_index),
                        checked = settings.showCornerIndex,
                        onCheckedChange = { onSettingsChanged(settings.copy(showCornerIndex = it)) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (current.action == TutorialAction.CONTINUE) {
                    Button(
                        onClick = onContinue,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(stringResource(current.continueLabelRes), fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = stringResource(
                            if (current.action == TutorialAction.TAP_BLOCKED) {
                                R.string.tutorial_prompt_tap_blocked
                            } else {
                                R.string.tutorial_prompt_match
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
