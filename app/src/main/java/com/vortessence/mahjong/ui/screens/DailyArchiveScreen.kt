package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.ContinueInfo
import com.vortessence.mahjong.data.model.DailyCompletion
import com.vortessence.mahjong.data.model.DailyStats
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import com.vortessence.mahjong.ui.components.ConstellationThumbnail
import com.vortessence.mahjong.ui.components.MahjongTopBar
import com.vortessence.mahjong.ui.components.MaxListWidth
import com.vortessence.mahjong.ui.components.formatDailyDateFull
import com.vortessence.mahjong.ui.components.formatDailyMonthYear
import com.vortessence.mahjong.ui.components.formatDailyShareText
import com.vortessence.mahjong.ui.components.formatTime
import com.vortessence.mahjong.ui.components.groupItemContainerColor
import com.vortessence.mahjong.ui.components.shareDailyResult
import com.vortessence.mahjong.ui.theme.GoldAccent
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

internal val DEFAULT_EARLIEST_ARCHIVE_MONTH: YearMonth = YearMonth.of(2024, 1)

private val YearMonthSaver: Saver<YearMonth, String> = Saver(
    save = { it.toString() },
    restore = { YearMonth.parse(it) },
)

private val LocalDateSaver: Saver<LocalDate, String> = Saver(
    save = { it.toString() },
    restore = { LocalDate.parse(it) },
)

/** Earliest month reachable in the archive: at least [DEFAULT_EARLIEST_ARCHIVE_MONTH], or earlier if completions/today precede it. */
internal fun earliestArchiveMonth(dailyStats: DailyStats, today: LocalDate): YearMonth {
    var earliest = minOf(DEFAULT_EARLIEST_ARCHIVE_MONTH, YearMonth.from(today))
    dailyStats.completions.keys.minOrNull()?.let { oldest ->
        val oldestMonth = YearMonth.from(oldest)
        if (oldestMonth < earliest) earliest = oldestMonth
    }
    return earliest
}

/** Seven weekday columns ordered starting from [firstDayOfWeek]. */
internal fun weekdayOrder(firstDayOfWeek: DayOfWeek): List<DayOfWeek> =
    List(7) { offset -> firstDayOfWeek.plus(offset.toLong()) }

/**
 * Builds a rectangular 7-column calendar grid for [month] with leading and trailing `null`
 * placeholders so every week row has exactly 7 entries.
 */
internal fun buildCalendarCells(month: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate?> {
    val firstOfMonth = month.atDay(1)
    val leadingBlanks = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
    val totalDays = month.lengthOfMonth()
    val rawCount = leadingBlanks + totalDays
    val trailingBlanks = (7 - (rawCount % 7)) % 7

    return buildList(rawCount + trailingBlanks) {
        repeat(leadingBlanks) { add(null) }
        for (day in 1..totalDays) {
            add(month.atDay(day))
        }
        repeat(trailingBlanks) { add(null) }
    }
}

/** Number of playable days in [month] up through [today]. */
internal fun availableDaysInMonth(month: YearMonth, today: LocalDate): Int {
    val currentMonth = YearMonth.from(today)
    return when {
        month > currentMonth -> 0
        month == currentMonth -> today.dayOfMonth
        else -> month.lengthOfMonth()
    }
}

/** Number of completed daily challenges in [month] on or before [today]. */
internal fun completedCountInMonth(month: YearMonth, dailyStats: DailyStats, today: LocalDate): Int =
    dailyStats.completions.keys.count { date ->
        YearMonth.from(date) == month && !date.isAfter(today)
    }

/** Picks a sensible date to highlight when switching months: [today] for the current month, or the month's last day for past months. */
internal fun defaultSelectedDateForMonth(month: YearMonth, today: LocalDate): LocalDate {
    val currentMonth = YearMonth.from(today)
    return if (month >= currentMonth) today else month.atEndOfMonth()
}

/**
 * Monthly calendar archive allowing players to browse past Daily Challenges, inspect their
 * silhouettes and records, play or replay any past day, and share completed results offline.
 */
@Composable
fun DailyArchiveScreen(
    dailyStats: DailyStats,
    today: LocalDate,
    continueInfo: ContinueInfo? = null,
    initialDate: LocalDate = today,
    onPlayDate: (LocalDate) -> Unit,
    onBack: () -> Unit,
) {
    val currentMonth = YearMonth.from(today)
    val minMonth = remember(dailyStats, today) { earliestArchiveMonth(dailyStats, today) }
    val clampedInitial = if (initialDate.isAfter(today)) today else initialDate
    val initialMonth = YearMonth.from(clampedInitial).let { if (it < minMonth) minMonth else it }
    var displayedMonth by rememberSaveable(stateSaver = YearMonthSaver) { mutableStateOf(initialMonth) }
    var selectedDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(clampedInitial) }

    LaunchedEffect(today) {
        if (displayedMonth > currentMonth) {
            displayedMonth = currentMonth
        }
        if (selectedDate.isAfter(today)) {
            selectedDate = today
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val inProgressDate = continueInfo?.dailyDate
    val inProgressRemaining = continueInfo?.takeIf { it.dailyDate == selectedDate }?.remainingTiles

    Scaffold(
        topBar = {
            MahjongTopBar(
                title = stringResource(R.string.daily_archive_title),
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
                    top = paddingValues.calculateTopPadding() + 4.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = MaxListWidth)
                    .fillMaxSize(),
            ) {
                item(key = "summary-strip") {
                    ArchiveSummaryStrip(
                        totalSolved = dailyStats.totalCompleted,
                        currentStreak = dailyStats.currentStreak(today),
                        longestStreak = dailyStats.longestStreak,
                    )
                }

                item(key = "calendar") {
                    MonthlyCalendarCard(
                        month = displayedMonth,
                        today = today,
                        selectedDate = selectedDate,
                        dailyStats = dailyStats,
                        inProgressDate = inProgressDate,
                        canGoPrevious = displayedMonth > minMonth,
                        canGoNext = displayedMonth < currentMonth,
                        onPreviousMonth = {
                            val prev = displayedMonth.minusMonths(1)
                            displayedMonth = prev
                            selectedDate = defaultSelectedDateForMonth(prev, today)
                        },
                        onNextMonth = {
                            val next = displayedMonth.plusMonths(1)
                            if (next <= currentMonth) {
                                displayedMonth = next
                                selectedDate = defaultSelectedDateForMonth(next, today)
                            }
                        },
                        onSelectDate = { selectedDate = it },
                    )
                }

                item(key = "selected-day") {
                    SelectedDayCard(
                        date = selectedDate,
                        today = today,
                        completion = dailyStats.completionFor(selectedDate),
                        currentStreak = dailyStats.currentStreak(today),
                        inProgressRemaining = inProgressRemaining,
                        onPlay = { onPlayDate(selectedDate) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveSummaryStrip(
    totalSolved: Int,
    currentStreak: Int,
    longestStreak: Int,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ArchiveMetricPill(
            icon = Icons.Rounded.CalendarToday,
            value = totalSolved.toString(),
            label = stringResource(R.string.stats_daily_solved),
            modifier = Modifier.weight(1f),
        )
        ArchiveMetricPill(
            icon = Icons.Rounded.LocalFireDepartment,
            value = currentStreak.toString(),
            label = stringResource(R.string.stats_daily_streak),
            modifier = Modifier.weight(1f),
        )
        ArchiveMetricPill(
            icon = Icons.Rounded.WorkspacePremium,
            value = longestStreak.toString(),
            label = stringResource(R.string.stats_daily_best_streak),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ArchiveMetricPill(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = groupItemContainerColor(),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MonthlyCalendarCard(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    dailyStats: DailyStats,
    inProgressDate: LocalDate?,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        if (configuration.locales.isEmpty) Locale.getDefault() else configuration.locales[0]
    }
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weekdays = remember(firstDayOfWeek) { weekdayOrder(firstDayOfWeek) }
    val cells = remember(month, firstDayOfWeek) { buildCalendarCells(month, firstDayOfWeek) }
    val monthSolved = remember(month, dailyStats, today) { completedCountInMonth(month, dailyStats, today) }
    val monthAvailable = remember(month, today) { availableDaysInMonth(month, today) }
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = groupItemContainerColor(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onPreviousMonth, enabled = canGoPrevious) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.daily_archive_prev_month),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = formatDailyMonthYear(month, locale),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.daily_archive_month_progress, monthSolved, monthAvailable),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onNextMonth, enabled = canGoNext) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.daily_archive_next_month),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                for (dayOfWeek in weekdays) {
                    Text(
                        text = dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            for (week in cells.chunked(7)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (date in week) {
                        if (date == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            )
                        } else {
                            CalendarDayCell(
                                date = date,
                                isToday = date == today,
                                isFuture = date.isAfter(today),
                                isSelected = date == selectedDate,
                                completion = dailyStats.completionFor(date),
                                isInProgress = inProgressDate == date,
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isToday: Boolean,
    isFuture: Boolean,
    isSelected: Boolean,
    completion: DailyCompletion?,
    isInProgress: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isCompleted = completion != null
    val fullDate = formatDailyDateFull(date)
    val accessibilityLabel = when {
        isFuture -> stringResource(R.string.daily_archive_day_future, fullDate)
        completion != null -> stringResource(
            R.string.daily_archive_day_completed,
            fullDate,
            formatTime(completion.timeSeconds),
        )
        isInProgress -> stringResource(R.string.daily_archive_day_in_progress, fullDate)
        else -> stringResource(R.string.daily_archive_day_available, fullDate)
    }

    val innerFill = when {
        isCompleted -> colors.primary
        isSelected -> colors.secondaryContainer
        else -> colors.surface.copy(alpha = 0f)
    }
    val textColor = when {
        isFuture -> colors.onSurface.copy(alpha = 0.28f)
        isCompleted -> colors.onPrimary
        isSelected -> colors.onSecondaryContainer
        isToday -> colors.primary
        else -> colors.onSurface
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .semantics {
                contentDescription = accessibilityLabel
                selected = isSelected
            }
            .then(
                if (!isFuture) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            ),
    ) {
        val outerRingModifier = when {
            isSelected -> Modifier
                .size(42.dp)
                .border(2.dp, colors.primary, CircleShape)
            isToday && !isCompleted -> Modifier
                .size(36.dp)
                .border(1.5.dp, colors.primary, CircleShape)
            else -> Modifier.size(36.dp)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = outerRingModifier,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (isSelected && isCompleted) 34.dp else 36.dp)
                    .background(innerFill, CircleShape),
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCompleted || isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = textColor,
                )
                if (isInProgress && !isCompleted) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .size(4.dp)
                            .background(colors.primary, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayCard(
    date: LocalDate,
    today: LocalDate,
    completion: DailyCompletion?,
    currentStreak: Int,
    inProgressRemaining: Int?,
    onPlay: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val constellation = remember(date) { DailyChallengeGenerator.generateConstellation(date) }
    val isCompleted = completion != null
    val isToday = date == today

    val primaryButtonText = when {
        inProgressRemaining != null -> stringResource(R.string.daily_archive_continue)
        isCompleted -> stringResource(R.string.daily_archive_replay)
        else -> stringResource(R.string.daily_archive_play)
    }
    val primaryButtonIcon = if (inProgressRemaining == null && isCompleted) {
        Icons.Rounded.Replay
    } else {
        Icons.Rounded.PlayArrow
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = groupItemContainerColor(),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ConstellationThumbnail(
                    constellation = constellation,
                    isCompleted = isCompleted,
                    size = 72.dp,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatDailyDateFull(date),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isToday) {
                            Text(
                                text = stringResource(R.string.daily_archive_today),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier
                                    .background(colors.primaryContainer, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = constellation.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(constellation.difficulty.stars) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                R.string.details_separator,
                                stringResource(constellation.difficulty.labelRes),
                                pluralStringResource(
                                    R.plurals.tile_count,
                                    constellation.tileCount,
                                    constellation.tileCount,
                                ),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val statusText = when {
                        inProgressRemaining != null -> stringResource(
                            R.string.menu_daily_in_progress,
                            pluralStringResource(R.plurals.tiles_remaining, inProgressRemaining, inProgressRemaining),
                        )
                        completion != null -> {
                            val timePart = formatTime(completion.timeSeconds)
                            val movesPart = pluralStringResource(
                                R.plurals.won_moves,
                                completion.movesCount,
                                completion.movesCount,
                            )
                            val base = stringResource(R.string.details_separator, timePart, movesPart)
                            if (completion.isAssisted) {
                                stringResource(R.string.details_separator, base, stringResource(R.string.stats_assisted))
                            } else {
                                base
                            }
                        }
                        else -> stringResource(R.string.daily_archive_not_solved)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (inProgressRemaining != null || isCompleted) colors.onSurface else colors.onSurfaceVariant,
                        fontWeight = if (isCompleted) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val buttonHeight = 46.dp
                Button(
                    onClick = onPlay,
                    shapes = ButtonDefaults.shapesFor(buttonHeight),
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight),
                ) {
                    Icon(
                        imageVector = primaryButtonIcon,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(buttonHeight)))
                    Text(
                        text = primaryButtonText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (completion != null) {
                    FilledTonalButton(
                        onClick = {
                            val shareText = formatDailyShareText(
                                context = context,
                                date = date,
                                constellation = constellation,
                                timeSeconds = completion.timeSeconds,
                                movesCount = completion.movesCount,
                                isAssisted = completion.isAssisted,
                                streakDays = if (isToday) currentStreak else 0,
                            )
                            shareDailyResult(context, shareText)
                        },
                        shapes = ButtonDefaults.shapesFor(buttonHeight),
                        modifier = Modifier.height(buttonHeight),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                        )
                        Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(buttonHeight)))
                        Text(
                            text = stringResource(R.string.won_share_result),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
