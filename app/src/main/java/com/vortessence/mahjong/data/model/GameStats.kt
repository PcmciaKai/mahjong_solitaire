package com.vortessence.mahjong.data.model

import java.time.LocalDate

data class GameStats(
    val gamesPlayed: Int = 0,
    val gamesCompleted: Int = 0,
    // Phone and tablet use different level sets, so their progress is tracked separately
    val highestLevelReached: Int = 1,
    val highestTabletLevelReached: Int = 1,
    val bestTimes: Map<String, Long> = emptyMap(),
    // Constellation ids whose best time was set with hints, undos or reshuffles
    val assistedBestTimes: Set<String> = emptySet(),
    val completedConstellations: Set<String> = emptySet(),
    val dailyStats: DailyStats = DailyStats(),
) {
    fun highestLevel(isTablet: Boolean): Int =
        if (isTablet) highestTabletLevelReached else highestLevelReached

    /** How a newly won game compares with the best time recorded before it. */
    fun winSummary(constellationId: String, timeSeconds: Long, isAssisted: Boolean): WinSummary {
        val previousBest = bestTimes[constellationId]
        return WinSummary(
            timeSeconds = timeSeconds,
            previousBestSeconds = previousBest,
            isNewBest = previousBest != null && isBetterTime(
                seconds = timeSeconds,
                isAssisted = isAssisted,
                bestSeconds = previousBest,
                bestIsAssisted = constellationId in assistedBestTimes,
            ),
        )
    }

    /** How a newly won Daily Challenge compares with any earlier completion for [date]. */
    fun dailyWinSummary(
        date: LocalDate,
        timeSeconds: Long,
        isAssisted: Boolean,
        movesCount: Int = 0,
        today: LocalDate = date,
    ): WinSummary {
        val existing = dailyStats.completionFor(date)
        val postWinStats = dailyStats.record(
            DailyCompletion(
                date = date,
                timeSeconds = timeSeconds,
                movesCount = movesCount,
                isAssisted = isAssisted,
            ),
        )
        return WinSummary(
            timeSeconds = timeSeconds,
            previousBestSeconds = existing?.timeSeconds,
            isNewBest = existing != null && isBetterTime(
                seconds = timeSeconds,
                isAssisted = isAssisted,
                bestSeconds = existing.timeSeconds,
                bestIsAssisted = existing.isAssisted,
            ),
            dailyStreak = if (date == today) postWinStats.currentStreak(today) else 0,
        )
    }
}

/**
 * The time of a won game for the win screen. [isNewBest] is only set when it beats an earlier
 * time; the first win of a constellation has no [previousBestSeconds] to compare with.
 */
data class WinSummary(
    val timeSeconds: Long,
    val previousBestSeconds: Long?,
    val isNewBest: Boolean,
    val dailyStreak: Int = 0,
) {
    val isFirstWin: Boolean get() = previousBestSeconds == null
}

/** Whether a time beats the best one: an unassisted time always beats an assisted one. */
fun isBetterTime(seconds: Long, isAssisted: Boolean, bestSeconds: Long?, bestIsAssisted: Boolean): Boolean =
    when {
        bestSeconds == null -> true
        bestIsAssisted != isAssisted -> !isAssisted
        else -> seconds < bestSeconds
    }
