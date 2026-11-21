package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.ContinueInfo
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.ui.components.tileset.MahjongTiles
import com.vortessence.mahjong.ui.components.tileset.`03RedDragon`
import com.vortessence.mahjong.ui.theme.MahjongTheme
import com.vortessence.mahjong.ui.theme.TomorrowBold

private val ActionSpacing = 12.dp
private val CompactActionSpacing = 8.dp
private val CompactButtonHeight = 48.dp

// Tomorrow at every button size, so the menu keeps its character
private val ButtonTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleMedium
private val MaxActionsWidth = 440.dp

@Composable
fun MainMenuScreen(
    continueInfo: ContinueInfo? = null,
    onContinue: () -> Unit = {},
    onPlayLevels: () -> Unit,
    onChooseConstellation: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        DragonBackdrop()

        val isLandscape = maxWidth > maxHeight
        val actions = @Composable {
            MenuActions(
                continueInfo = continueInfo,
                // A phone on its side has little height to spare
                compact = isLandscape,
                onContinue = onContinue,
                onPlayLevels = onPlayLevels,
                onChooseConstellation = onChooseConstellation,
                onStats = onStats,
                onSettings = onSettings,
            )
        }

        if (isLandscape) {
            // Title on the left, actions on the right, so nothing has to scroll on a phone
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp),
            ) {
                MenuTitle(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(40.dp))
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    // At least as tall as the pane, so short content is centred and long content scrolls
                    val paneHeight = maxHeight
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = paneHeight)
                            .padding(vertical = 12.dp),
                    ) {
                        actions()
                    }
                }
            }
        } else {
            val minHeight = maxHeight
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minHeight)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp, vertical = 24.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = MaxActionsWidth)
                        .fillMaxWidth(),
                ) {
                    MenuTitle()
                    Spacer(modifier = Modifier.height(40.dp))
                    actions()
                }
            }
        }
    }
}

/**
 * The red of the dragon, shared with the Play Levels button so the two belong together: cinnabar
 * in the light theme, deep and muted in the dark theme (the dark theme's own primary is a light
 * salmon, which would be far too loud behind the menu).
 */
private data class DragonRed(val container: Color, val content: Color)

@Composable
private fun dragonRed(): DragonRed {
    val colors = MaterialTheme.colorScheme
    return if (colors.background.luminance() < 0.5f) {
        DragonRed(colors.primaryContainer, colors.onPrimaryContainer)
    } else {
        DragonRed(colors.primary, colors.onPrimary)
    }
}

/** The red dragon, large and cropped behind the menu. */
@Composable
private fun DragonBackdrop() {
    Image(
        imageVector = MahjongTiles.`03RedDragon`,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.Center,
        colorFilter = ColorFilter.tint(dragonRed().container),
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(
                scaleX = 1.5f,
                scaleY = 1.5f,
                translationX = 300f,
                translationY = 200f,
            ),
    )
}

@Composable
private fun MenuTitle(modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        FitWidthText(
            text = stringResource(R.string.menu_title_mahjong),
            fontFamily = TomorrowBold,
            color = MaterialTheme.colorScheme.onBackground,
            letterSpacing = 2.sp,
        )
        FitWidthText(
            text = stringResource(R.string.menu_title_solitaire),
            fontFamily = TomorrowBold,
            color = MaterialTheme.colorScheme.onBackground,
            letterSpacing = 2.sp,
            maxWidthFraction = 0.70f,
            modifier = Modifier.offset(y = (-16).dp),
        )
    }
}

/**
 * The game in progress as a large card, then Play Levels as the main button, and the rest in
 * decreasing emphasis.
 */
@Composable
private fun MenuActions(
    continueInfo: ContinueInfo?,
    compact: Boolean,
    onContinue: () -> Unit,
    onPlayLevels: () -> Unit,
    onChooseConstellation: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
) {
    val spacing = if (compact) CompactActionSpacing else ActionSpacing
    val height = if (compact) CompactButtonHeight else ButtonDefaults.MediumContainerHeight
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (continueInfo != null) {
            ContinueCard(info = continueInfo, compact = compact, onClick = onContinue)
            Spacer(modifier = Modifier.height(4.dp))
        }

        Button(
            onClick = onPlayLevels,
            shapes = ButtonDefaults.shapesFor(height),
            // A soft shadow keeps its edge visible where it crosses the red dragon
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp),
            colors = dragonRed().let { red ->
                ButtonDefaults.buttonColors(containerColor = red.container, contentColor = red.content)
            },
            contentPadding = ButtonDefaults.contentPaddingFor(height),
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            Text(
                text = stringResource(R.string.menu_play_levels),
                style = ButtonTextStyle,
            )
        }

        MenuOutlinedButton(
            text = stringResource(R.string.menu_choose_constellation),
            onClick = onChooseConstellation,
            height = height,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            MenuOutlinedButton(
                text = stringResource(R.string.menu_statistics),
                icon = Icons.Rounded.BarChart,
                onClick = onStats,
                height = height,
                modifier = Modifier.weight(1f),
            )
            MenuOutlinedButton(
                text = stringResource(R.string.menu_settings),
                icon = Icons.Rounded.Settings,
                onClick = onSettings,
                height = height,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Outlined, but filled with the surface colour so it stays readable over the dragon. */
@Composable
private fun MenuOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp,
) {
    OutlinedButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(height),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = icon != null),
        modifier = modifier.height(height),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        }
        Text(
            text = text,
            style = ButtonTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The game that can be continued, with how far along it is. */
@Composable
private fun ContinueCard(info: ContinueInfo, compact: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val red = dragonRed()
    val title = info.levelIndex?.let {
        stringResource(R.string.level_title, it, info.constellationName)
    } ?: info.constellationName

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                start = 24.dp,
                end = 20.dp,
                top = if (compact) 14.dp else 20.dp,
                bottom = if (compact) 14.dp else 20.dp,
            ),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.menu_continue),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.inverseOnSurface.copy(alpha = 0.75f),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
                LinearWavyProgressIndicator(
                    progress = { info.progress },
                    color = red.container,
                    trackColor = colors.inverseOnSurface.copy(alpha = 0.24f),
                    // A still wave: the menu should feel calm
                    waveSpeed = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.tiles_remaining,
                        info.remainingTiles,
                        info.remainingTiles,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inverseOnSurface.copy(alpha = 0.75f),
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .background(red.container, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = red.content,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

/**
 * A text component that automatically scales its font size to exactly fill the available width.
 */
@Composable
private fun FitWidthText(
    text: String,
    fontFamily: FontFamily,
    color: Color,
    modifier: Modifier = Modifier,
    letterSpacing: TextUnit = 0.sp,
    maxWidthFraction: Float = 1.0f,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = with(LocalDensity.current) { this@BoxWithConstraints.maxWidth.toPx() } * maxWidthFraction
        val textMeasurer = rememberTextMeasurer()

        // Measure with a base size to calculate the scaling factor
        val baseFontSize = 100.sp
        val textLayoutResult = textMeasurer.measure(
            text = text,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = baseFontSize,
                letterSpacing = letterSpacing,
            ),
            softWrap = false,
        )

        val measuredWidth = textLayoutResult.size.width.toFloat()
        val factor = if (measuredWidth > 0) maxWidthPx / measuredWidth else 1f
        val calculatedFontSize = (baseFontSize.value * factor).sp

        Text(
            text = text,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = calculatedFontSize,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center,
                letterSpacing = letterSpacing,
            ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private val PreviewContinueInfo = ContinueInfo(
    levelIndex = 6,
    constellationName = "Celadon Hourglass",
    remainingTiles = 32,
    totalTiles = 80,
)

@Preview(widthDp = 360, heightDp = 800)
@Composable
fun MainMenuPreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = null,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
fun MainMenuWithContinuePreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
fun MainMenuDarkPreview() {
    MahjongTheme(darkMode = DarkMode.DARK) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {}
        )
    }
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
fun MainMenuLandscapePreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {}
        )
    }
}

@Preview(widthDp = 600, heightDp = 1024)
@Composable
fun MainMenuWidePortraitPreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {}
        )
    }
}
