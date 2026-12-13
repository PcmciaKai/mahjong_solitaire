package com.vortessence.mahjong.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.Constellation
import com.vortessence.mahjong.data.model.Difficulty
import java.time.LocalDate
import java.util.Locale

/** Localized strings injected into [buildDailyShareText] so formatting remains pure and testable. */
data class DailyShareLabels(
    val header: String,
    val difficultyLabel: String,
    val tileCountLabel: String,
    val movesLabel: String,
    val unassistedLabel: String,
    val assistedLabel: String,
    val streakLabel: String?,
)

/**
 * Formats a spoiler-free, 100% offline plain-text summary of a Daily Challenge completion suitable
 * for messaging apps or clipboard sharing.
 */
fun buildDailyShareText(
    date: LocalDate,
    constellationName: String,
    difficulty: Difficulty,
    timeSeconds: Long,
    isAssisted: Boolean,
    labels: DailyShareLabels,
    locale: Locale = Locale.getDefault(),
): String = buildString {
    val stars = "★".repeat(difficulty.stars) + "☆".repeat((4 - difficulty.stars).coerceAtLeast(0))
    appendLine(labels.header)
    appendLine("${formatDailyDateFull(date, locale)} • $constellationName")
    appendLine("$stars ${labels.difficultyLabel} • ${labels.tileCountLabel}")
    val assistSummary = if (isAssisted) labels.assistedLabel else labels.unassistedLabel
    append("⏱ ${formatTime(timeSeconds)} • ${labels.movesLabel} • $assistSummary")
    if (!labels.streakLabel.isNullOrBlank()) {
        appendLine()
        append("🔥 ${labels.streakLabel}")
    }
}

/** Builds a localized offline share message from Android string resources. */
fun formatDailyShareText(
    context: Context,
    date: LocalDate,
    constellation: Constellation,
    timeSeconds: Long,
    movesCount: Int,
    isAssisted: Boolean,
    streakDays: Int = 0,
): String {
    val res = context.resources
    val labels = DailyShareLabels(
        header = res.getString(R.string.daily_share_header),
        difficultyLabel = res.getString(constellation.difficulty.labelRes),
        tileCountLabel = res.getQuantityString(R.plurals.tile_count, constellation.tileCount, constellation.tileCount),
        movesLabel = res.getQuantityString(R.plurals.won_moves, movesCount, movesCount),
        unassistedLabel = res.getString(R.string.daily_share_unassisted),
        assistedLabel = res.getString(R.string.stats_assisted),
        streakLabel = if (streakDays > 0) {
            res.getQuantityString(R.plurals.daily_streak_days, streakDays, streakDays)
        } else {
            null
        },
    )
    return buildDailyShareText(
        date = date,
        constellationName = constellation.name,
        difficulty = constellation.difficulty,
        timeSeconds = timeSeconds,
        isAssisted = isAssisted,
        labels = labels,
    )
}

/** Launches Android's standard offline text share sheet, failing silently if no receiver exists. */
fun shareDailyResult(context: Context, shareText: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(sendIntent, context.getString(R.string.daily_share_chooser))
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        // Minimal device without any share target installed
    }
}
