package com.vortessence.mahjong

import com.vortessence.mahjong.data.model.DailyCompletion
import com.vortessence.mahjong.data.model.DailyStats
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.data.model.SavedGameState
import com.vortessence.mahjong.data.repository.ConstellationRepository
import com.vortessence.mahjong.engine.DailyChallengeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyChallengePersistenceTest {

    @Test
    fun parseAndFormatRoundTripPreservesOrderAndAssistFlag() {
        val d1 = LocalDate.of(2026, 12, 10)
        val d2 = LocalDate.of(2026, 12, 13)
        val d3 = LocalDate.of(2026, 12, 11)
        val original = mapOf(
            d2 to DailyCompletion(d2, timeSeconds = 142L, movesCount = 50, isAssisted = false),
            d1 to DailyCompletion(d1, timeSeconds = 215L, movesCount = 44, isAssisted = true),
            d3 to DailyCompletion(d3, timeSeconds = 180L, movesCount = 48, isAssisted = false),
        )

        val formatted = DailyStats.format(original)
        assertEquals("2026-12-10:215:44:a,2026-12-11:180:48,2026-12-13:142:50", formatted)

        val parsed = DailyStats.parse(formatted)
        assertEquals(original, parsed)
    }

    @Test
    fun parseIgnoresBlankAndMalformedEntries() {
        val raw = ",not-a-date:10:20,2026-12-13:-5:40,2026-12-13:100:-1,2026-12-13:100,2026-12-13:120:42:a:extra,2026-12-12:95:44"
        val parsed = DailyStats.parse(raw)
        assertEquals(1, parsed.size)
        assertEquals(
            DailyCompletion(LocalDate.of(2026, 12, 12), 95L, 44, isAssisted = false),
            parsed[LocalDate.of(2026, 12, 12)],
        )
        assertTrue(DailyStats.parse("").isEmpty())
        assertTrue(DailyStats.parse("   ").isEmpty())
    }

    @Test
    fun recordFollowsUnassistedBeatsAssistedRule() {
        val date = LocalDate.of(2026, 12, 13)
        val first = DailyStats().record(DailyCompletion(date, timeSeconds = 120L, movesCount = 50, isAssisted = true))
        assertEquals(120L, first.completionFor(date)?.timeSeconds)
        assertTrue(first.completionFor(date)!!.isAssisted)

        // Faster assisted run replaces slower assisted run
        val fasterAssisted = first.record(DailyCompletion(date, timeSeconds = 90L, movesCount = 50, isAssisted = true))
        assertEquals(90L, fasterAssisted.completionFor(date)?.timeSeconds)

        // Slower UNASSISTED run still beats faster assisted run
        val unassisted = fasterAssisted.record(DailyCompletion(date, timeSeconds = 200L, movesCount = 50, isAssisted = false))
        assertEquals(200L, unassisted.completionFor(date)?.timeSeconds)
        assertFalse(unassisted.completionFor(date)!!.isAssisted)

        // Faster assisted run must NOT overwrite an unassisted record
        val rejectedAssisted = unassisted.record(DailyCompletion(date, timeSeconds = 60L, movesCount = 50, isAssisted = true))
        assertEquals(200L, rejectedAssisted.completionFor(date)?.timeSeconds)
        assertFalse(rejectedAssisted.completionFor(date)!!.isAssisted)

        // Faster unassisted run replaces slower unassisted run
        val fasterUnassisted = rejectedAssisted.record(DailyCompletion(date, timeSeconds = 175L, movesCount = 50, isAssisted = false))
        assertEquals(175L, fasterUnassisted.completionFor(date)?.timeSeconds)
    }

    @Test
    fun currentStreakStaysAliveUntilEndOfTodayAndResetsAfterMissedDay() {
        val today = LocalDate.of(2026, 12, 13)
        val threeDaysEndingYesterday = DailyStats(
            listOf(today.minusDays(1), today.minusDays(2), today.minusDays(3))
                .associateWith { DailyCompletion(it, 150L, 46, false) },
        )
        assertEquals("Streak stays alive before today is solved", 3, threeDaysEndingYesterday.currentStreak(today))
        assertEquals(3, threeDaysEndingYesterday.longestStreak)

        val withToday = threeDaysEndingYesterday.record(DailyCompletion(today, 140L, 50, false))
        assertTrue(withToday.isCompleted(today))
        assertFalse(withToday.isCompleted(today.plusDays(1)))
        assertEquals(4, withToday.currentStreak(today))
        assertEquals(4, withToday.longestStreak)

        // If tomorrow passes with no win on `today`, streak breaks on day+2
        assertEquals(0, threeDaysEndingYesterday.currentStreak(today.plusDays(1)))
    }

    @Test
    fun longestStreakTracksMaxRunAcrossGapsAndMonthBoundaries() {
        val dates = listOf(
            // 4-day run across leap-year Feb -> Mar
            LocalDate.of(2024, 2, 27),
            LocalDate.of(2024, 2, 28),
            LocalDate.of(2024, 2, 29),
            LocalDate.of(2024, 3, 1),
            // Gap, then 2-day run
            LocalDate.of(2024, 3, 5),
            LocalDate.of(2024, 3, 6),
        )
        val stats = DailyStats(dates.associateWith { DailyCompletion(it, 160L, 48, false) })
        assertEquals(6, stats.totalCompleted)
        assertEquals(4, stats.longestStreak)
        assertEquals(2, stats.currentStreak(LocalDate.of(2024, 3, 6)))
        assertEquals(0, stats.currentStreak(LocalDate.of(2024, 3, 8)))
    }

    @Test
    fun dailyWinSummaryComparesAgainstPreviousDailyCompletion() {
        val date = LocalDate.of(2026, 12, 13)
        val emptyStats = GameStats()
        val firstWin = emptyStats.dailyWinSummary(date, timeSeconds = 180L, isAssisted = false)
        assertEquals(180L, firstWin.timeSeconds)
        assertNull(firstWin.previousBestSeconds)
        assertFalse(firstWin.isNewBest)

        val withPrior = GameStats(
            dailyStats = DailyStats(
                mapOf(date to DailyCompletion(date, timeSeconds = 180L, movesCount = 50, isAssisted = false)),
            ),
        )
        val slower = withPrior.dailyWinSummary(date, timeSeconds = 210L, isAssisted = false)
        assertEquals(180L, slower.previousBestSeconds)
        assertFalse(slower.isNewBest)

        val faster = withPrior.dailyWinSummary(date, timeSeconds = 155L, isAssisted = false)
        assertEquals(180L, faster.previousBestSeconds)
        assertTrue(faster.isNewBest)
    }

    @Test
    fun repositoryAndSavedGameStateRestoreDailyConstellationExact() {
        val date = LocalDate.of(2026, 12, 13)
        val id = DailyChallengeGenerator.dailyId(date)
        val resolved = ConstellationRepository.getById(id)
        val generated = DailyChallengeGenerator.generateConstellation(date)
        assertEquals(generated, resolved)

        val live = DailyChallengeGenerator.startDailyGame(date)
        val saved = SavedGameState.fromGameState(live, levelIndex = null, timerSeconds = 73L)
        val raw = saved.serialize()
        val deserialized = SavedGameState.deserialize(raw)!!
        val restored = deserialized.toGameState()

        assertEquals(id, restored.constellation.id)
        assertEquals(live.constellation.name, restored.constellation.name)
        assertEquals(live.tiles.size, restored.tiles.size)
        assertEquals(
            live.tiles.map { Triple(it.id, it.tile, it.position) },
            restored.tiles.map { Triple(it.id, it.tile, it.position) },
        )
    }

    @Test
    fun nextUncompletedDateAfterSkipsCompletedAndStopsAtToday() {
        val today = LocalDate.of(2026, 12, 15)
        val dec10 = LocalDate.of(2026, 12, 10)
        val dec11 = LocalDate.of(2026, 12, 11)
        val dec12 = LocalDate.of(2026, 12, 12)
        val dec13 = LocalDate.of(2026, 12, 13)
        val dec14 = LocalDate.of(2026, 12, 14)

        val stats = DailyStats(
            listOf(dec11, dec12, dec14).associateWith { DailyCompletion(it, 150L, 48, false) },
        )

        assertEquals(dec13, stats.nextUncompletedDateAfter(dec10, today))
        assertEquals(today, stats.nextUncompletedDateAfter(dec13, today))
        assertNull(stats.nextUncompletedDateAfter(today, today))

        val allSolvedThroughToday = DailyStats(
            listOf(dec11, dec12, dec13, dec14, today).associateWith { DailyCompletion(it, 150L, 48, false) },
        )
        assertNull(allSolvedThroughToday.nextUncompletedDateAfter(dec10, today))
    }
}
