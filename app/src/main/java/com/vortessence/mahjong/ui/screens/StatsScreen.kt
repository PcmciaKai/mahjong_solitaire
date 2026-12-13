package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.ui.components.GroupHeader
import com.vortessence.mahjong.ui.components.MahjongTopBar
import com.vortessence.mahjong.ui.components.MaxListWidth
import com.vortessence.mahjong.ui.components.groupItemColors
import com.vortessence.mahjong.ui.components.groupItemContainerColor
import com.vortessence.mahjong.ui.components.groupItemShapes
import java.time.LocalDate

/** Gap between the overview tiles, wider than between rows so each reads as its own tile. */
private val TileGap = 8.dp

/**
 * The overview as four tiles with large numbers, then the best times as a group of rows, under a
 * large title that collapses as the page scrolls.
 */
@Composable
fun StatsScreen(
    stats: GameStats,
    isTablet: Boolean = false,
    today: LocalDate = LocalDate.now(),
    onDailyArchive: (() -> Unit)? = null,
    onBack: () -> Unit,
) {
    val winRatePercent = if (stats.gamesPlayed > 0) {
        (stats.gamesCompleted * 100) / stats.gamesPlayed
    } else 0
    // The tutorial is untimed, so it never has a best time worth listing
    val timedConstellations = ConstellationRepository.constellations.filter {
        it.id != ConstellationRepository.TUTORIAL_ID && stats.bestTimes.containsKey(it.id)
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            MahjongTopBar(
                title = stringResource(R.string.stats_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { paddingValues ->
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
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
                item(key = "overview") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(TileGap),
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                            StatTile(
                                icon = Icons.Rounded.SportsEsports,
                                title = stringResource(R.string.stats_played),
                                value = stats.gamesPlayed.toString(),
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                icon = Icons.Rounded.Flag,
                                title = stringResource(R.string.stats_completed),
                                value = stats.gamesCompleted.toString(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                            StatTile(
                                icon = Icons.Rounded.Percent,
                                title = stringResource(R.string.stats_win_rate),
                                value = stringResource(R.string.stats_win_rate_value, winRatePercent),
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                icon = Icons.Rounded.EmojiEvents,
                                title = stringResource(R.string.stats_highest_level),
                                value = stats.highestLevel(isTablet).toString(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                item(key = "daily-header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            GroupHeader(title = stringResource(R.string.stats_daily_challenge))
                        }
                        if (onDailyArchive != null) {
                            TextButton(
                                onClick = onDailyArchive,
                                modifier = Modifier.padding(top = 12.dp),
                            ) {
                                Text(stringResource(R.string.stats_daily_archive))
                            }
                        }
                    }
                }

                item(key = "daily-overview") {
                    Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                        DailyStatTile(
                            icon = Icons.Rounded.CalendarToday,
                            title = stringResource(R.string.stats_daily_solved),
                            value = stats.dailyStats.totalCompleted.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        DailyStatTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            title = stringResource(R.string.stats_daily_streak),
                            value = stats.dailyStats.currentStreak(today).toString(),
                            modifier = Modifier.weight(1f),
                        )
                        DailyStatTile(
                            icon = Icons.Rounded.WorkspacePremium,
                            title = stringResource(R.string.stats_daily_best_streak),
                            value = stats.dailyStats.longestStreak.toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item(key = "best-times-header") {
                    GroupHeader(title = stringResource(R.string.stats_best_times))
                }

                if (timedConstellations.isEmpty()) {
                    item(key = "best-times-empty") {
                        SegmentedListItem(
                            shapes = groupItemShapes(index = 0, count = 1),
                            colors = groupItemColors(),
                        ) {
                            Text(
                                text = stringResource(R.string.stats_best_times_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    itemsIndexed(timedConstellations, key = { _, constellation -> constellation.id }) { index, constellation ->
                        val time = stats.bestTimes.getValue(constellation.id)
                        SegmentedListItem(
                            shapes = groupItemShapes(index = index, count = timedConstellations.size),
                            colors = groupItemColors(),
                            verticalAlignment = Alignment.CenterVertically,
                            supportingContent = { Text(stringResource(constellation.difficulty.labelRes)) },
                            trailingContent = {
                                BestTime(seconds = time, isAssisted = constellation.id in stats.assistedBestTimes)
                            },
                            // Read as one item: name, difficulty and time
                            modifier = Modifier.semantics(mergeDescendants = true) {},
                        ) {
                            Text(constellation.name)
                        }
                    }
                }
            }
        }
    }
}

/** One number of the overview, large, with an icon and its label. */
@Composable
private fun StatTile(
    icon: ImageVector,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = groupItemContainerColor(),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Compact metric tile for the three-column Daily Challenge summary row. */
@Composable
private fun DailyStatTile(
    icon: ImageVector,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = groupItemContainerColor(),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
