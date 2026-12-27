package com.vortessence.mahjong.data.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Best recorded completion for a single Daily Challenge calendar date.
 */
data class DailyCompletion(
    val date: LocalDate,
    val timeSeconds: Long,
    val movesCount: Int,
    val isAssisted: Boolean,
)

/**
 * Dedicated Daily Challenge history and streak calculations, kept separate from catalog
 * completions so daily boards do not clutter catalog filters or best-time lists.
 */
data class DailyStats(
    val completions: Map<LocalDate, DailyCompletion> = emptyMap(),
) {
    val totalCompleted: Int get() = completions.size

    fun isCompleted(date: LocalDate): Boolean = date in completions

    fun completionFor(date: LocalDate): DailyCompletion? = completions[date]

    /**
     * First calendar date strictly after [after] and on or before [today] that has not been
     * completed yet, or `null` when [after] is already on or after [today] or every subsequent
     * day through [today] is already completed.
     */
    fun nextUncompletedDateAfter(after: LocalDate, today: LocalDate): LocalDate? {
        var cursor = after.plusDays(1)
        while (!cursor.isAfter(today)) {
            if (cursor !in completions) return cursor
            cursor = cursor.plusDays(1)
        }
        return null
    }

    /**
     * Consecutive daily challenges solved ending on [today], or on yesterday if [today] has not
     * been played yet so an active streak stays alive until midnight passes without a win.
     */
    fun currentStreak(today: LocalDate): Int {
        var cursor = when {
            today in completions -> today
            today.minusDays(1) in completions -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in completions) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** Longest consecutive run of daily challenge dates ever completed. */
    val longestStreak: Int
        get() {
            if (completions.isEmpty()) return 0
            val sorted = completions.keys.sorted()
            var best = 1
            var run = 1
            for (i in 1 until sorted.size) {
                if (sorted[i - 1].plusDays(1) == sorted[i]) {
                    run++
                    if (run > best) best = run
                } else {
                    run = 1
                }
            }
            return best
        }

    /** Returns a copy with [candidate] recorded if it is the first win or beats the existing time. */
    fun record(candidate: DailyCompletion): DailyStats {
        val existing = completions[candidate.date]
        val shouldReplace = isBetterTime(
            seconds = candidate.timeSeconds,
            isAssisted = candidate.isAssisted,
            bestSeconds = existing?.timeSeconds,
            bestIsAssisted = existing?.isAssisted ?: false,
        )
        if (!shouldReplace) return this
        return copy(completions = completions + (candidate.date to candidate))
    }

    companion object {
        /**
         * Parses compact serialized daily completions of the form
         * `"2026-12-13:142:48,2026-12-12:195:52:a"`, ignoring any malformed entries.
         */
        fun parse(raw: String): Map<LocalDate, DailyCompletion> {
            if (raw.isBlank()) return emptyMap()
            val result = LinkedHashMap<LocalDate, DailyCompletion>()
            for (entry in raw.split(",")) {
                val parts = entry.split(":")
                if (parts.size !in 3..4) continue
                val date = try {
                    LocalDate.parse(parts[0], DateTimeFormatter.ISO_LOCAL_DATE)
                } catch (_: DateTimeParseException) {
                    continue
                }
                val seconds = parts[1].toLongOrNull()?.takeIf { it >= 0L } ?: continue
                val moves = parts[2].toIntOrNull()?.takeIf { it >= 0 } ?: continue
                val isAssisted = parts.getOrNull(3) == "a"
                result[date] = DailyCompletion(
                    date = date,
                    timeSeconds = seconds,
                    movesCount = moves,
                    isAssisted = isAssisted,
                )
            }
            return result
        }

        /** Formats [completions] in deterministic chronological order. */
        fun format(completions: Map<LocalDate, DailyCompletion>): String =
            completions.values
                .sortedBy { it.date }
                .joinToString(",") { c ->
                    val iso = c.date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                    if (c.isAssisted) "$iso:${c.timeSeconds}:${c.movesCount}:a"
                    else "$iso:${c.timeSeconds}:${c.movesCount}"
                }
    }
}

/**
 * Snapshot of today's Daily Challenge for the main menu card.
 */
data class DailyChallengeInfo(
    val date: LocalDate,
    val constellation: Constellation,
    val completion: DailyCompletion?,
    val currentStreak: Int,
) {
    val isCompleted: Boolean get() = completion != null
}
