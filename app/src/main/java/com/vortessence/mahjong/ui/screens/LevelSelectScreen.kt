package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.ui.components.GroupHeader
import com.vortessence.mahjong.ui.components.MahjongTopBar
import com.vortessence.mahjong.ui.components.formatTime
import com.vortessence.mahjong.ui.components.groupItemColors
import com.vortessence.mahjong.ui.components.groupItemShapes
import com.vortessence.mahjong.ui.theme.GoldAccent

/** Lists are capped at this width on tablets, centred, like the system settings. */
internal val MaxListWidth = 720.dp

/** Where a level stands, which decides its badge. */
private enum class LevelStatus { COMPLETED, NEXT, OPEN, LOCKED }

private data class LevelEntry(val levelIndex: Int, val constellation: Constellation)

/**
 * The levels in groups by difficulty, as in the system settings. Each level has a badge in an
 * Expressive shape: a soft scalloped one with a tick when completed, a bold sunburst for the
 * level to play next, and a plain circle with a lock when locked. Opens scrolled to the next level.
 */
@Composable
fun LevelSelectScreen(
    stats: GameStats,
    isTablet: Boolean = false,
    levels: List<Constellation> = ConstellationRepository.levelConstellations,
    tutorial: Constellation = ConstellationRepository.tutorialConstellation,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val highestUnlocked = stats.highestLevel(isTablet).coerceAtLeast(1)
    // The tutorial is always unlocked, independent of level progress
    val entries = listOf(LevelEntry(ConstellationRepository.TUTORIAL_LEVEL, tutorial)) +
        levels.mapIndexed { index, constellation -> LevelEntry(index + 1, constellation) }
    val groups = entries.runsBy { it.constellation.difficulty }

    fun statusOf(entry: LevelEntry): LevelStatus {
        val completed = entry.constellation.id in stats.completedConstellations
        return when {
            completed -> LevelStatus.COMPLETED
            entry.levelIndex == highestUnlocked -> LevelStatus.NEXT
            entry.levelIndex <= highestUnlocked -> LevelStatus.OPEN
            else -> LevelStatus.LOCKED
        }
    }

    // Each group is a header row followed by its levels
    val nextRow = run {
        var row = 0
        for (group in groups) {
            row++ // header
            for (entry in group) {
                if (statusOf(entry) == LevelStatus.NEXT) return@run row
                row++
            }
        }
        0
    }
    // A couple of rows above the next level, so it does not sit right under the title
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (nextRow - 2).coerceAtLeast(0))
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            MahjongTopBar(
                title = stringResource(R.string.levels_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { paddingValues ->
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier
                    .widthIn(max = MaxListWidth)
                    .fillMaxSize(),
            ) {
                groups.forEachIndexed { groupIndex, group ->
                    difficultyHeader(key = "header-$groupIndex", difficulty = group.first().constellation.difficulty)
                    itemsIndexed(group, key = { _, entry -> entry.constellation.id }) { index, entry ->
                        val status = statusOf(entry)
                        LevelRow(
                            entry = entry,
                            status = status,
                            bestTime = stats.bestTimes[entry.constellation.id]
                                .takeIf { entry.levelIndex != ConstellationRepository.TUTORIAL_LEVEL },
                            isBestTimeAssisted = entry.constellation.id in stats.assistedBestTimes,
                            index = index,
                            count = group.size,
                            onClick = { onLevelSelected(entry.levelIndex) },
                        )
                    }
                }
            }
        }
    }
}

/** The difficulty above a group, with its stars. */
internal fun LazyListScope.difficultyHeader(key: Any, difficulty: Difficulty) {
    item(key = key) {
        GroupHeader(title = stringResource(difficulty.labelRes)) {
            Row {
                repeat(difficulty.stars) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelRow(
    entry: LevelEntry,
    status: LevelStatus,
    bestTime: Long?,
    isBestTimeAssisted: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val isTutorial = entry.levelIndex == ConstellationRepository.TUTORIAL_LEVEL
    val constellation = entry.constellation
    SegmentedListItem(
        onClick = onClick,
        enabled = status != LevelStatus.LOCKED,
        shapes = groupItemShapes(index = index, count = count),
        colors = groupItemColors(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { LevelBadge(levelIndex = entry.levelIndex, status = status, isTutorial = isTutorial) },
        overlineContent = if (isTutorial) null else {
            { Text(stringResource(R.string.level_number, entry.levelIndex)) }
        },
        supportingContent = {
            Text(pluralStringResource(R.plurals.tile_count, constellation.tileCount, constellation.tileCount))
        },
        trailingContent = when {
            bestTime != null -> {
                { BestTime(seconds = bestTime, isAssisted = isBestTimeAssisted) }
            }
            status == LevelStatus.NEXT -> {
                {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            else -> null
        },
    ) {
        Text(constellation.name)
    }
}

/** A best time at the end of a row, with "assisted" under it when hints or undos were used. */
@Composable
internal fun BestTime(seconds: Long, isAssisted: Boolean) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = formatTime(seconds),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        if (isAssisted) {
            Text(
                text = stringResource(R.string.stats_assisted),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LevelBadge(levelIndex: Int, status: LevelStatus, isTutorial: Boolean) {
    val colors = MaterialTheme.colorScheme
    val soft = colors.primary.copy(alpha = 0.14f)
    val shape: Shape
    val container: Color
    val content: Color
    when (status) {
        LevelStatus.COMPLETED -> {
            shape = MaterialShapes.Cookie9Sided.toShape()
            container = soft
            content = colors.primary
        }
        LevelStatus.NEXT -> {
            shape = MaterialShapes.Sunny.toShape()
            container = colors.primary
            content = colors.onPrimary
        }
        LevelStatus.OPEN -> {
            shape = CircleShape
            container = soft
            content = colors.primary
        }
        LevelStatus.LOCKED -> {
            shape = CircleShape
            container = colors.surfaceContainerHighest
            content = colors.onSurfaceVariant
        }
    }
    val icon: ImageVector? = when {
        status == LevelStatus.COMPLETED -> Icons.Rounded.Check
        status == LevelStatus.LOCKED -> Icons.Rounded.Lock
        isTutorial -> Icons.Rounded.School
        else -> null
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .background(container, shape),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = when (status) {
                    LevelStatus.COMPLETED -> stringResource(R.string.completed)
                    LevelStatus.LOCKED -> stringResource(R.string.locked)
                    else -> null
                },
                tint = content,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Text(
                text = levelIndex.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = content,
            )
        }
    }
}

/** Splits a list into runs of neighbouring items that share a key, keeping their order. */
internal fun <T, K> List<T>.runsBy(key: (T) -> K): List<List<T>> {
    val runs = mutableListOf<MutableList<T>>()
    for (item in this) {
        val last = runs.lastOrNull()
        if (last != null && key(last.first()) == key(item)) last.add(item) else runs.add(mutableListOf(item))
    }
    return runs
}
