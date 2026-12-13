package com.vortessence.mahjong

import com.vortessence.mahjong.data.model.DailyCompletion
import com.vortessence.mahjong.data.model.DailyStats
import com.vortessence.mahjong.data.model.Difficulty
import com.vortessence.mahjong.data.model.GameStats
import com.vortessence.mahjong.ui.components.DailyShareLabels
import com.vortessence.mahjong.ui.components.buildDailyShareText
import com.vortessence.mahjong.ui.screens.DEFAULT_EARLIEST_ARCHIVE_MONTH
import com.vortessence.mahjong.ui.screens.availableDaysInMonth
import com.vortessence.mahjong.ui.screens.buildCalendarCells
import com.vortessence.mahjong.ui.screens.completedCountInMonth
import com.vortessence.mahjong.ui.screens.defaultSelectedDateForMonth
import com.vortessence.mahjong.ui.screens.earliestArchiveMonth
import com.vortessence.mahjong.ui.screens.weekdayOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class DailyArchiveAndShareTest {

    @Test
    fun calendarCellsRespectMondayAndSundayFirstDayOfWeek() {
        // December 2026 starts on Tuesday (Dec 1 = Tuesday) and has 31 days
        val dec2026 = YearMonth.of(2026, 12)

        val mondayGrid = buildCalendarCells(dec2026, DayOfWeek.MONDAY)
        assertEquals(0, mondayGrid.size % 7)
        assertEquals(35, mondayGrid.size)
        assertNull(mondayGrid[0]) // Mon
        assertEquals(LocalDate.of(2026, 12, 1), mondayGrid[1]) // Tue
        assertEquals(LocalDate.of(2026, 12, 31), mondayGrid[31]) // Thu
        assertEquals(31, mondayGrid.count { it != null })

        val sundayGrid = buildCalendarCells(dec2026, DayOfWeek.SUNDAY)
        assertEquals(0, sundayGrid.size % 7)
        assertEquals(35, sundayGrid.size)
        assertNull(sundayGrid[0]) // Sun
        assertNull(sundayGrid[1]) // Mon
        assertEquals(LocalDate.of(2026, 12, 1), sundayGrid[2]) // Tue
        assertEquals(31, sundayGrid.count { it != null })
    }

    @Test
    fun calendarCellsHandleLeapAndNonLeapFebruary() {
        val feb2024 = buildCalendarCells(YearMonth.of(2024, 2), DayOfWeek.MONDAY)
        assertEquals(0, feb2024.size % 7)
        assertEquals(29, feb2024.count { it != null })
        assertTrue(feb2024.contains(LocalDate.of(2024, 2, 29)))

        val feb2026 = buildCalendarCells(YearMonth.of(2026, 2), DayOfWeek.SUNDAY)
        // Feb 1 2026 is Sunday and 28 days => exact 4 rows (28 cells)
        assertEquals(28, feb2026.size)
        assertEquals(LocalDate.of(2026, 2, 1), feb2026.first())
        assertEquals(LocalDate.of(2026, 2, 28), feb2026.last())
    }

    @Test
    fun weekdayOrderCyclesAllSevenDays() {
        assertEquals(
            listOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
            ),
            weekdayOrder(DayOfWeek.MONDAY),
        )
        assertEquals(
            listOf(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
            ),
            weekdayOrder(DayOfWeek.SUNDAY),
        )
    }

    @Test
    fun availableAndCompletedCountsClampFutureDates() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals(13, availableDaysInMonth(YearMonth.of(2026, 12), today))
        assertEquals(30, availableDaysInMonth(YearMonth.of(2026, 11), today))
        assertEquals(0, availableDaysInMonth(YearMonth.of(2027, 1), today))

        val stats = DailyStats(
            mapOf(
                LocalDate.of(2026, 12, 1) to DailyCompletion(LocalDate.of(2026, 12, 1), 120L, 44, false),
                LocalDate.of(2026, 12, 13) to DailyCompletion(LocalDate.of(2026, 12, 13), 184L, 61, false),
                // Future entry (e.g. after clock change) must not inflate December's solved count
                LocalDate.of(2026, 12, 20) to DailyCompletion(LocalDate.of(2026, 12, 20), 150L, 48, false),
                LocalDate.of(2026, 11, 30) to DailyCompletion(LocalDate.of(2026, 11, 30), 200L, 50, false),
            ),
        )
        assertEquals(2, completedCountInMonth(YearMonth.of(2026, 12), stats, today))
        assertEquals(1, completedCountInMonth(YearMonth.of(2026, 11), stats, today))
    }

    @Test
    fun defaultSelectedDateAndEarliestArchiveMonthBehaveSensibly() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals(today, defaultSelectedDateForMonth(YearMonth.of(2026, 12), today))
        assertEquals(LocalDate.of(2026, 11, 30), defaultSelectedDateForMonth(YearMonth.of(2026, 11), today))
        assertEquals(LocalDate.of(2024, 2, 29), defaultSelectedDateForMonth(YearMonth.of(2024, 2), today))

        assertEquals(DEFAULT_EARLIEST_ARCHIVE_MONTH, earliestArchiveMonth(DailyStats(), today))

        val olderStats = DailyStats(
            mapOf(LocalDate.of(2023, 6, 15) to DailyCompletion(LocalDate.of(2023, 6, 15), 140L, 48, false)),
        )
        assertEquals(YearMonth.of(2023, 6), earliestArchiveMonth(olderStats, today))
    }

    @Test
    fun shareTextFormatsUnassistedWinWithStreak() {
        val text = buildDailyShareText(
            date = LocalDate.of(2026, 12, 13),
            constellationName = "Imperial Lantern",
            difficulty = Difficulty.EXPERT,
            timeSeconds = 184L,
            isAssisted = false,
            labels = DailyShareLabels(
                header = "Mahjong Solitaire • Daily Challenge",
                difficultyLabel = "Expert",
                tileCountLabel = "122 tiles",
                movesLabel = "61 moves",
                unassistedLabel = "Unassisted",
                assistedLabel = "assisted",
                streakLabel = "5 day streak",
            ),
            locale = Locale.US,
        )

        val expected = """
            Mahjong Solitaire • Daily Challenge
            Dec 13, 2026 • Imperial Lantern
            ★★★★ Expert • 122 tiles
            ⏱ 03:04 • 61 moves • Unassisted
            🔥 5 day streak
        """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun shareTextFormatsAssistedWinWithoutStreakAndShowsStars() {
        val text = buildDailyShareText(
            date = LocalDate.of(2026, 12, 7),
            constellationName = "Jade Courtyard",
            difficulty = Difficulty.EASY,
            timeSeconds = 95L,
            isAssisted = true,
            labels = DailyShareLabels(
                header = "Mahjong Solitaire • Daily Challenge",
                difficultyLabel = "Easy",
                tileCountLabel = "68 tiles",
                movesLabel = "34 moves",
                unassistedLabel = "Unassisted",
                assistedLabel = "assisted",
                streakLabel = null,
            ),
            locale = Locale.US,
        )

        assertTrue(text.contains("★☆☆☆ Easy • 68 tiles"))
        assertTrue(text.contains("⏱ 01:35 • 34 moves • assisted"))
        assertFalse(text.contains("🔥"))
    }

    @Test
    fun dailyWinSummaryComputesPostWinStreakOnlyForToday() {
        val today = LocalDate.of(2026, 12, 13)
        val prior = GameStats(
            dailyStats = DailyStats(
                mapOf(
                    today.minusDays(1) to DailyCompletion(today.minusDays(1), 150L, 48, false),
                    today.minusDays(2) to DailyCompletion(today.minusDays(2), 160L, 48, false),
                ),
            ),
        )

        val todayWin = prior.dailyWinSummary(
            date = today,
            timeSeconds = 184L,
            isAssisted = false,
            movesCount = 61,
            today = today,
        )
        assertEquals(3, todayWin.dailyStreak)

        val archiveWin = prior.dailyWinSummary(
            date = today.minusDays(5),
            timeSeconds = 140L,
            isAssisted = false,
            movesCount = 46,
            today = today,
        )
        assertEquals(0, archiveWin.dailyStreak)
    }
}
