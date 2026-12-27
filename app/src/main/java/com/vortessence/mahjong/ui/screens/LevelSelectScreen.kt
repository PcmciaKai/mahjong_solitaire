package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.Chapter
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.ContinueInfo
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.ui.components.GroupHeader
import com.vortessence.mahjong.ui.components.MahjongTopBar
import com.vortessence.mahjong.ui.components.MaxListWidth
import com.vortessence.mahjong.ui.components.formatTime
import com.vortessence.mahjong.ui.components.groupItemColors
import com.vortessence.mahjong.ui.components.groupItemContainerColor
import com.vortessence.mahjong.ui.components.groupItemShapes
import com.vortessence.mahjong.ui.theme.GoldAccent
import com.vortessence.mahjong.ui.theme.TomorrowMedium

/** Where a level stands, which decides its badge. */
private enum class LevelStatus { COMPLETED, NEXT, OPEN, LOCKED }

private data class LevelEntry(val levelIndex: Int, val constellation: Constellation)

private data class ChapterSection(
    val chapter: Chapter,
    val firstLevelIndex: Int,
    val difficultyGroups: List<List<LevelEntry>>,
    val completedCount: Int,
) {
    val totalCount: Int get() = chapter.constellations.size
}

/**
 * The tutorial followed by progressive level chapters, grouped by difficulty inside each chapter.
 * Each level has a badge in an Expressive shape: a soft scalloped one with a tick when completed,
 * a bold sunburst for the level to play next, and a plain circle with a lock when locked. Opens
 * scrolled to the next level.
 */
@Composable
fun LevelSelectScreen(
    stats: GameStats,
    isTablet: Boolean = false,
    chapters: List<Chapter> = ConstellationRepository.getChapters(isTablet),
    tutorial: Constellation = ConstellationRepository.tutorialConstellation,
    regularContinueInfo: ContinueInfo? = null,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val highestUnlocked = stats.highestLevel(isTablet).coerceAtLeast(1)
    val tutorialEntry = LevelEntry(ConstellationRepository.TUTORIAL_LEVEL, tutorial)

    val chapterSections = buildList {
        var nextLevelIndex = 1
        for (chapter in chapters) {
            val firstIdx = nextLevelIndex
            val entries = chapter.constellations.map { constellation ->
                LevelEntry(nextLevelIndex++, constellation)
            }
            add(
                ChapterSection(
                    chapter = chapter,
                    firstLevelIndex = firstIdx,
                    difficultyGroups = entries.runsBy { it.constellation.difficulty },
                    completedCount = chapter.constellations.count { it.id in stats.completedConstellations },
                ),
            )
        }
    }

    fun statusOf(entry: LevelEntry): LevelStatus {
        val completed = entry.constellation.id in stats.completedConstellations
        return when {
            completed -> LevelStatus.COMPLETED
            entry.levelIndex == highestUnlocked -> LevelStatus.NEXT
            entry.levelIndex <= highestUnlocked -> LevelStatus.OPEN
            else -> LevelStatus.LOCKED
        }
    }

    // Count items in exact LazyColumn order: tutorial row, then each chapter's banner + difficulty headers + levels
    val nextRow = run {
        var row = 1 // tutorial item
        for (section in chapterSections) {
            row++ // chapter banner
            for (group in section.difficultyGroups) {
                row++ // difficulty header
                for (entry in group) {
                    if (statusOf(entry) == LevelStatus.NEXT) return@run row
                    row++
                }
            }
        }
        0
    }
    // Keep the tutorial visible for new players; otherwise show the next level with its chapter/difficulty header
    val initialScrollIndex = if (highestUnlocked <= 1) 0 else (nextRow - 2).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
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
                    top = paddingValues.calculateTopPadding() + 8.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier
                    .widthIn(max = MaxListWidth)
                    .fillMaxSize(),
            ) {
                item(key = tutorialEntry.constellation.id) {
                    val inProgressRemaining = regularContinueInfo
                        ?.takeIf { it.levelIndex == tutorialEntry.levelIndex && it.constellationId == tutorialEntry.constellation.id }
                        ?.remainingTiles
                    LevelRow(
                        entry = tutorialEntry,
                        status = statusOf(tutorialEntry),
                        bestTime = null,
                        isBestTimeAssisted = false,
                        inProgressRemaining = inProgressRemaining,
                        index = 0,
                        count = 1,
                        onClick = { onLevelSelected(tutorialEntry.levelIndex) },
                    )
                }

                chapterSections.forEachIndexed { chapterIndex, section ->
                    val chapter = section.chapter
                    val isUnlocked = section.firstLevelIndex <= highestUnlocked || section.completedCount > 0
                    item(key = "chapter-${chapter.number}") {
                        ChapterBanner(
                            chapter = chapter,
                            completedCount = section.completedCount,
                            totalCount = section.totalCount,
                            isUnlocked = isUnlocked,
                            modifier = Modifier.padding(top = if (chapterIndex == 0) 16.dp else 28.dp),
                        )
                    }

                    section.difficultyGroups.forEachIndexed { groupIndex, group ->
                        difficultyHeader(
                            key = "chapter-${chapter.number}-header-$groupIndex",
                            difficulty = group.first().constellation.difficulty,
                        )
                        itemsIndexed(group, key = { _, entry -> entry.constellation.id }) { index, entry ->
                            val status = statusOf(entry)
                            val inProgressRemaining = regularContinueInfo
                                ?.takeIf { it.levelIndex == entry.levelIndex && it.constellationId == entry.constellation.id }
                                ?.remainingTiles
                            LevelRow(
                                entry = entry,
                                status = status,
                                bestTime = stats.bestTimes[entry.constellation.id],
                                isBestTimeAssisted = entry.constellation.id in stats.assistedBestTimes,
                                inProgressRemaining = inProgressRemaining,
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
}

/** Banner introducing a chapter of levels, with its completion count and progress bar. */
@Composable
private fun ChapterBanner(
    chapter: Chapter,
    completedCount: Int,
    totalCount: Int,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isCompleted = totalCount > 0 && completedCount >= totalCount
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
    val containerColor = if (isUnlocked) {
        groupItemContainerColor()
    } else {
        colors.surfaceContainerHighest.copy(alpha = 0.6f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.chapter_label, chapter.number),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isUnlocked) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (!isUnlocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.locked),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                } else if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.completed),
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = stringResource(R.string.chapter_progress, completedCount, totalCount),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCompleted) colors.primary else colors.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(chapter.titleRes),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = TomorrowMedium,
                color = if (isUnlocked) colors.onSurface else colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(chapter.subtitleRes),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (isUnlocked) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearWavyProgressIndicator(
                    progress = { progress },
                    color = colors.primary,
                    trackColor = colors.onSurface.copy(alpha = 0.14f),
                    waveSpeed = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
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
    inProgressRemaining: Int?,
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
            if (inProgressRemaining != null) {
                Text(
                    text = stringResource(
                        R.string.menu_daily_in_progress,
                        pluralStringResource(R.plurals.tiles_remaining, inProgressRemaining, inProgressRemaining),
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Text(pluralStringResource(R.plurals.tile_count, constellation.tileCount, constellation.tileCount))
            }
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
