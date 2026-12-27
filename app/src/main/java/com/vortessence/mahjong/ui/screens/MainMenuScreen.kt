package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.ContinueInfo
import com.vortessence.mahjong.data.model.DailyChallengeInfo
import com.vortessence.mahjong.data.model.DailyCompletion
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import com.vortessence.mahjong.ui.components.ConstellationThumbnail
import com.vortessence.mahjong.ui.components.formatDailyDate
import com.vortessence.mahjong.ui.components.formatTime
import com.vortessence.mahjong.ui.components.groupItemContainerColor
import com.vortessence.mahjong.ui.components.tileset.MahjongTiles
import com.vortessence.mahjong.ui.components.tileset.`03RedDragon`
import com.vortessence.mahjong.ui.theme.MahjongTheme
import com.vortessence.mahjong.ui.theme.TomorrowBold
import java.time.LocalDate

private val ActionSpacing = 12.dp
private val CompactActionSpacing = 8.dp
private val CompactButtonHeight = 48.dp

// Tomorrow at every button size, so the menu keeps its character
private val ButtonTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleMedium
private val MaxActionsWidth = 440.dp

/** The title on the red poster, in the warm white of the light theme's surfaces. */
private val OnPoster = Color(0xFFF4EFEA)

/** How deep the poster's curved edge bows out, as a share of the poster's height or width. */
private const val POSTER_CURVE = 0.09f

/**
 * The main menu as a poster: a field of the dragon's red across the top (or down the side, in
 * landscape) with a curved edge, the title on it and the dragon zoomed in behind the title as a
 * darker red, cropped like on the app icon; then the game in progress and the ways to start one
 * on the calm background below.
 */
@Composable
fun MainMenuScreen(
    continueInfo: ContinueInfo? = null,
    dailyContinueInfo: ContinueInfo? = null,
    dailyInfo: DailyChallengeInfo? = null,
    onContinue: () -> Unit = {},
    onDailyChallenge: () -> Unit = {},
    onDailyArchive: () -> Unit = {},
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
        val isLandscape = maxWidth > maxHeight
        // A phone on its side, or a small one, has little height to spare
        val compact = isLandscape || (maxHeight < 720.dp)
        val actions = @Composable {
            MenuActions(
                continueInfo = continueInfo,
                dailyContinueInfo = dailyContinueInfo,
                dailyInfo = dailyInfo,
                compact = compact,
                onContinue = onContinue,
                onDailyChallenge = onDailyChallenge,
                onDailyArchive = onDailyArchive,
                onPlayLevels = onPlayLevels,
                onChooseConstellation = onChooseConstellation,
                onStats = onStats,
                onSettings = onSettings,
            )
        }

        if (isLandscape) {
            // The poster down the start side, the actions beside it
            Row(modifier = Modifier.fillMaxSize()) {
                Poster(
                    edge = PosterEdge.End,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                ActionsPane(
                    insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    content = actions,
                )
            }
        } else {
            // The poster across the top; give extra room to the actions when both Continue and
            // Daily Challenge cards are shown, or on compact screens
            val hasBothCards = continueInfo != null && dailyInfo != null
            val posterFraction = when {
                compact && hasBothCards -> 0.32f
                compact -> 0.38f
                hasBothCards -> 0.38f
                else -> 0.44f
            }
            val posterHeight = (maxHeight * posterFraction).coerceIn(196.dp, 460.dp)
            Column(modifier = Modifier.fillMaxSize()) {
                Poster(
                    edge = PosterEdge.Bottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(posterHeight),
                )
                ActionsPane(
                    insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    content = actions,
                )
            }
        }
    }
}

/** The actions centred in the space left by the poster, scrolling only if they don't fit. */
@Composable
private fun ActionsPane(
    insets: WindowInsets,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.windowInsetsPadding(insets),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 20.dp)
                .widthIn(max = MaxActionsWidth)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

/** Which side of the poster is curved: the one facing the actions. */
private enum class PosterEdge { Bottom, End }

/**
 * The red field with the title, clear of the system bars and of its own curve. It runs under the
 * status bar (and, in landscape, the navigation bar on its side), edge to edge.
 */
@Composable
private fun Poster(edge: PosterEdge, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    // The dragon's cinnabar, or at night the deep red the dragon had behind the old menu
    val red = if (isDark) colors.primaryContainer else colors.primary
    val ink = if (isDark) Color(0xFF66221F) else Color(0xFFA33333)
    val titleInsets = when (edge) {
        PosterEdge.Bottom -> WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        PosterEdge.End -> WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(PosterShape(edge))
            .background(red),
    ) {
        DragonInk(ink = ink)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(titleInsets)
                // Keep the title off the curve, where the poster is narrower
                .padding(
                    start = 28.dp,
                    end = if (edge == PosterEdge.End) 56.dp else 28.dp,
                    bottom = if (edge == PosterEdge.Bottom) 32.dp else 0.dp,
                ),
        ) {
            MenuTitle(color = OnPoster, modifier = Modifier.widthIn(max = MaxActionsWidth))
        }
    }
}

/**
 * The dragon zoomed in far enough that the poster crops it on all sides, as on the app icon:
 * mostly its tall stroke and the hook on the right show, behind the title.
 */
@Composable
private fun DragonInk(ink: Color) {
    Image(
        imageVector = MahjongTiles.`03RedDragon`,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.Center,
        colorFilter = ColorFilter.tint(ink),
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = 1.9f
                scaleY = 1.9f
                // Relative to the poster, so it sits the same on every size
                translationX = size.width * 0.12f
                translationY = size.height * 0.16f
            },
    )
}

/** A rectangle whose [edge] bows outwards in a wide, gentle curve. */
private class PosterShape(private val edge: PosterEdge) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val path = Path()
        when (edge) {
            PosterEdge.Bottom -> {
                val curve = h * POSTER_CURVE
                path.moveTo(0f, 0f)
                path.lineTo(w, 0f)
                path.lineTo(w, h - curve)
                path.quadraticTo(w / 2f, h + curve, 0f, h - curve)
            }
            PosterEdge.End -> {
                val curve = w * POSTER_CURVE
                if (layoutDirection == LayoutDirection.Ltr) {
                    path.moveTo(0f, 0f)
                    path.lineTo(w - curve, 0f)
                    path.quadraticTo(w + curve, h / 2f, w - curve, h)
                    path.lineTo(0f, h)
                } else {
                    path.moveTo(w, 0f)
                    path.lineTo(curve, 0f)
                    path.quadraticTo(-curve, h / 2f, curve, h)
                    path.lineTo(w, h)
                }
            }
        }
        path.close()
        return Outline.Generic(path)
    }
}

@Composable
private fun MenuTitle(color: Color, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        FitWidthText(
            text = stringResource(R.string.menu_title_mahjong),
            fontFamily = TomorrowBold,
            color = color,
            letterSpacing = 2.sp,
        )
        FitWidthText(
            text = stringResource(R.string.menu_title_solitaire),
            fontFamily = TomorrowBold,
            color = color,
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
    dailyContinueInfo: ContinueInfo?,
    dailyInfo: DailyChallengeInfo?,
    compact: Boolean,
    onContinue: () -> Unit,
    onDailyChallenge: () -> Unit,
    onDailyArchive: () -> Unit,
    onPlayLevels: () -> Unit,
    onChooseConstellation: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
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

        // In charcoal (beige at night): the poster above is the red, so the main button stands
        // apart from it instead of repeating it
        Button(
            onClick = onPlayLevels,
            shapes = ButtonDefaults.shapesFor(height),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface,
            ),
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

        if (dailyInfo != null) {
            val activeDaily = dailyContinueInfo ?: continueInfo
            DailyChallengeCard(
                info = dailyInfo,
                inProgressRemaining = activeDaily?.takeIf { it.dailyDate == dailyInfo.date }?.remainingTiles,
                compact = compact,
                onClick = onDailyChallenge,
                onArchiveClick = onDailyArchive,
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

/** Today's procedurally generated daily board, with its silhouette, date, streak, and archive button. */
@Composable
private fun DailyChallengeCard(
    info: DailyChallengeInfo,
    inProgressRemaining: Int?,
    compact: Boolean,
    onClick: () -> Unit,
    onArchiveClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val subtitle = when {
        inProgressRemaining != null -> stringResource(
            R.string.menu_daily_in_progress,
            pluralStringResource(R.plurals.tiles_remaining, inProgressRemaining, inProgressRemaining),
        )
        info.completion != null -> stringResource(
            R.string.menu_daily_completed,
            formatTime(info.completion.timeSeconds),
        )
        else -> stringResource(
            R.string.details_separator,
            stringResource(info.constellation.difficulty.labelRes),
            pluralStringResource(R.plurals.tile_count, info.constellation.tileCount, info.constellation.tileCount),
        )
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = groupItemContainerColor(),
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .padding(
                        start = 14.dp,
                        end = 8.dp,
                        top = if (compact) 10.dp else 12.dp,
                        bottom = if (compact) 10.dp else 12.dp,
                    ),
            ) {
                ConstellationThumbnail(
                    constellation = info.constellation,
                    isCompleted = info.isCompleted,
                    size = if (compact) 46.dp else 52.dp,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.menu_daily_header, formatDailyDate(info.date)),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (info.currentStreak > 0) {
                            val streakDescription = pluralStringResource(
                                R.plurals.daily_streak_days,
                                info.currentStreak,
                                info.currentStreak,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(colors.primaryContainer, CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                    .clearAndSetSemantics { contentDescription = streakDescription },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = info.currentStreak.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    Text(
                        text = info.constellation.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FilledTonalIconButton(
                onClick = onArchiveClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = colors.onSurfaceVariant,
                ),
                modifier = Modifier.padding(end = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = stringResource(R.string.menu_daily_archive),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Outlined, filled with the surface colour. */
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

/** The game that can be continued, with how far along it is, on a light card. */
@Composable
private fun ContinueCard(info: ContinueInfo, compact: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val title = info.levelIndex?.let {
        stringResource(R.string.level_title, it, info.constellationName)
    } ?: info.constellationName

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = if (isDark) colors.surfaceContainerHigh else colors.surfaceBright,
        contentColor = colors.onSurface,
        shadowElevation = 3.dp,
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
                    text = info.dailyDate?.let {
                        stringResource(R.string.menu_continue_daily, formatDailyDate(it))
                    } ?: stringResource(R.string.menu_continue),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                )
                // Constellation names can be long: a second line rather than cutting them off
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
                LinearWavyProgressIndicator(
                    progress = { info.progress },
                    color = colors.primary,
                    trackColor = colors.onSurface.copy(alpha = 0.16f),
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
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .background(colors.primary, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = colors.onPrimary,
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
internal fun FitWidthText(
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
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val PreviewContinueInfo = ContinueInfo(
    levelIndex = 6,
    constellationName = "Celadon Hourglass",
    remainingTiles = 32,
    totalTiles = 80,
)

private val PreviewDailyDate = LocalDate.of(2026, 12, 13)

private val PreviewDailyInfo = DailyChallengeInfo(
    date = PreviewDailyDate,
    constellation = DailyChallengeGenerator.generateConstellation(PreviewDailyDate),
    completion = null,
    currentStreak = 4,
)

private val PreviewDailyCompletedInfo = PreviewDailyInfo.copy(
    completion = DailyCompletion(
        date = PreviewDailyDate,
        timeSeconds = 195L,
        movesCount = 50,
        isAssisted = false,
    ),
    currentStreak = 5,
)

@Preview(widthDp = 412, heightDp = 915)
@Composable
fun MainMenuPreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = null,
            dailyInfo = PreviewDailyInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
fun MainMenuWithContinuePreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            dailyInfo = PreviewDailyCompletedInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
fun MainMenuDarkPreview() {
    MahjongTheme(darkMode = DarkMode.DARK) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            dailyInfo = PreviewDailyInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 640)
@Composable
fun MainMenuSmallPhonePreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            dailyInfo = PreviewDailyInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {},
        )
    }
}

@Preview(widthDp = 915, heightDp = 412)
@Composable
fun MainMenuLandscapePreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) {
        MainMenuScreen(
            continueInfo = PreviewContinueInfo,
            dailyInfo = PreviewDailyInfo,
            onPlayLevels = {},
            onChooseConstellation = {},
            onStats = {},
            onSettings = {},
        )
    }
}
