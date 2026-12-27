package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.ContinueInfo
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.ui.components.ConstellationThumbnail
import com.vortessence.mahjong.ui.components.MahjongTopBar
import com.vortessence.mahjong.ui.components.MaxListWidth
import com.vortessence.mahjong.ui.components.groupItemColors
import com.vortessence.mahjong.ui.components.groupItemContainerColor
import com.vortessence.mahjong.ui.components.groupItemShapes
import com.vortessence.mahjong.ui.theme.TomorrowMedium

/**
 * Filters [constellations] by optional [difficultyFilter], [layoutFilter] (`true` for portrait
 * phone layouts, `false` for classic/tablet layouts), and [onlyUncompleted], then groups the
 * matches by [Difficulty] while keeping catalogue order within each group.
 */
internal fun filterConstellations(
    constellations: List<Constellation>,
    difficultyFilter: Difficulty?,
    layoutFilter: Boolean?,
    onlyUncompleted: Boolean,
    completedIds: Set<String>,
): List<List<Constellation>> =
    constellations
        .filter { constellation ->
            val isTutorial = constellation.id == ConstellationRepository.TUTORIAL_ID
            (difficultyFilter == null || constellation.difficulty == difficultyFilter) &&
                (isTutorial || layoutFilter == null || constellation.isPortraitOptimized == layoutFilter) &&
                (!onlyUncompleted || constellation.id !in completedIds)
        }
        .sortedBy { it.difficulty.ordinal }
        .runsBy { it.difficulty }

/**
 * Every constellation, in groups by difficulty, with filters for difficulty, completion status,
 * and the shape of screen it was made for. The filters scroll with the list, so the title can
 * collapse.
 */
@Composable
fun ConstellationSelectScreen(
    stats: GameStats,
    regularContinueInfo: ContinueInfo? = null,
    onConstellationSelected: (Constellation) -> Unit,
    onBack: () -> Unit,
    initialDifficultyFilter: Difficulty? = null,
    initialLayoutFilter: Boolean? = null,
    initialOnlyUncompleted: Boolean = false,
) {
    var difficultyFilter by rememberSaveable { mutableStateOf(initialDifficultyFilter) }
    // true: made for phones (portrait), false: for tablets and the classic wide layout
    var layoutFilter by rememberSaveable { mutableStateOf(initialLayoutFilter) }
    var onlyUncompleted by rememberSaveable { mutableStateOf(initialOnlyUncompleted) }

    val groups = remember(difficultyFilter, layoutFilter, onlyUncompleted, stats.completedConstellations) {
        filterConstellations(
            constellations = ConstellationRepository.constellations,
            difficultyFilter = difficultyFilter,
            layoutFilter = layoutFilter,
            onlyUncompleted = onlyUncompleted,
            completedIds = stats.completedConstellations,
        )
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            MahjongTopBar(
                title = stringResource(R.string.constellations_title),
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
                    start = ListMargin,
                    end = ListMargin,
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier
                    .widthIn(max = MaxListWidth)
                    .fillMaxSize(),
            ) {
                item(key = "filters") {
                    Filters(
                        difficulty = difficultyFilter,
                        layout = layoutFilter,
                        onlyUncompleted = onlyUncompleted,
                        onDifficultyChange = { difficultyFilter = it },
                        onLayoutChange = { layoutFilter = it },
                        onOnlyUncompletedChange = { onlyUncompleted = it },
                    )
                }
                if (groups.isEmpty()) {
                    item(key = "empty") {
                        EmptyConstellationsCard(
                            onlyUncompleted = onlyUncompleted,
                            onClearFilters = {
                                difficultyFilter = null
                                layoutFilter = null
                                onlyUncompleted = false
                            },
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                } else {
                    groups.forEach { group ->
                        val difficulty = group.first().difficulty
                        difficultyHeader(key = "header-${difficulty.name}", difficulty = difficulty)
                        itemsIndexed(group, key = { _, constellation -> constellation.id }) { index, constellation ->
                            val inProgressRemaining = regularContinueInfo
                                ?.takeIf { it.constellationId == constellation.id }
                                ?.remainingTiles
                            ConstellationRow(
                                constellation = constellation,
                                isCompleted = constellation.id in stats.completedConstellations,
                                // The tutorial is untimed
                                bestTime = stats.bestTimes[constellation.id]
                                    .takeIf { constellation.id != ConstellationRepository.TUTORIAL_ID },
                                isBestTimeAssisted = constellation.id in stats.assistedBestTimes,
                                inProgressRemaining = inProgressRemaining,
                                index = index,
                                count = group.size,
                                onClick = { onConstellationSelected(constellation) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Two rows of filter chips. A selected chip is tapped again to clear it; "All" clears too, and is
 * shown selected while nothing is filtered. The "Uncompleted" toggle is independent of both the
 * difficulty and layout groups.
 */
@Composable
private fun Filters(
    difficulty: Difficulty?,
    layout: Boolean?,
    onlyUncompleted: Boolean,
    onDifficultyChange: (Difficulty?) -> Unit,
    onLayoutChange: (Boolean?) -> Unit,
    onOnlyUncompletedChange: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        ChipRow {
            FilterOption(
                label = stringResource(R.string.filter_all_difficulties),
                selected = difficulty == null,
                onClick = { onDifficultyChange(null) },
            )
            Difficulty.entries.forEach { option ->
                FilterOption(
                    label = stringResource(option.labelRes),
                    selected = difficulty == option,
                    onClick = { onDifficultyChange(if (difficulty == option) null else option) },
                )
            }
        }
        ChipRow {
            FilterOption(
                label = stringResource(R.string.filter_uncompleted),
                icon = Icons.Rounded.RadioButtonUnchecked,
                selected = onlyUncompleted,
                onClick = { onOnlyUncompletedChange(!onlyUncompleted) },
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(1.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            FilterOption(
                label = stringResource(R.string.filter_all_layouts),
                selected = layout == null,
                onClick = { onLayoutChange(null) },
            )
            FilterOption(
                label = stringResource(R.string.filter_phone),
                icon = Icons.Rounded.Smartphone,
                selected = layout == true,
                onClick = { onLayoutChange(if (layout == true) null else true) },
            )
            FilterOption(
                label = stringResource(R.string.filter_tablet),
                icon = Icons.Rounded.TabletAndroid,
                selected = layout == false,
                onClick = { onLayoutChange(if (layout == false) null else false) },
            )
        }
    }
}

/**
 * A sideways-scrolling row of chips that runs to the edges of the screen, past the list's
 * margin, while its first chip still lines up with the list.
 */
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .bleedHorizontally(ListMargin)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ListMargin),
    ) {
        content()
    }
}

/** Widens the content by [amount] on both sides, beyond the padding of its parent. */
private fun Modifier.bleedHorizontally(amount: Dp): Modifier = layout { measurable, constraints ->
    val extra = amount.roundToPx() * 2
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.maxWidth + extra,
            maxWidth = constraints.maxWidth + extra,
        )
    )
    layout(constraints.maxWidth, placeable.height) {
        placeable.place(-amount.roundToPx(), 0)
    }
}

private val ListMargin = 16.dp

@Composable
private fun FilterOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = when {
            selected -> {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
            }
            icon != null -> {
                { Icon(icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
            }
            else -> null
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyConstellationsCard(
    onlyUncompleted: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = groupItemContainerColor(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        color = colors.primary.copy(alpha = 0.14f),
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                    ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoneAll,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(
                    if (onlyUncompleted) R.string.constellations_empty_completed_title
                    else R.string.constellations_empty_title,
                ),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = TomorrowMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (onlyUncompleted) R.string.constellations_empty_completed_message
                    else R.string.constellations_empty_message,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            FilledTonalButton(onClick = onClearFilters) {
                Text(stringResource(R.string.constellations_clear_filters))
            }
        }
    }
}

@Composable
private fun ConstellationRow(
    constellation: Constellation,
    isCompleted: Boolean,
    bestTime: Long?,
    isBestTimeAssisted: Boolean,
    inProgressRemaining: Int?,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val isTutorial = constellation.id == ConstellationRepository.TUTORIAL_ID
    SegmentedListItem(
        onClick = onClick,
        shapes = groupItemShapes(index = index, count = count),
        colors = groupItemColors(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            ConstellationThumbnail(
                constellation = constellation,
                isCompleted = isCompleted,
            )
        },
        overlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        isTutorial -> Icons.Rounded.School
                        constellation.isPortraitOptimized -> Icons.Rounded.Smartphone
                        else -> Icons.Rounded.TabletAndroid
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(14.dp),
                )
                Text(
                    stringResource(
                        R.string.details_separator,
                        stringResource(layoutLabelRes(constellation)),
                        pluralStringResource(R.plurals.tile_count, constellation.tileCount, constellation.tileCount),
                    )
                )
            }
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
                Text(constellation.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        },
        trailingContent = bestTime?.let { seconds ->
            { BestTime(seconds = seconds, isAssisted = isBestTimeAssisted) }
        },
    ) {
        Text(constellation.name)
    }
}

private fun layoutLabelRes(constellation: Constellation): Int = when {
    constellation.id == ConstellationRepository.TUTORIAL_ID -> R.string.layout_tutorial
    constellation.isPortraitOptimized -> R.string.layout_phone
    else -> R.string.layout_tablet
}
