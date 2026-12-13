package com.vortessence.mahjong.ui.components

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Compact localized month + day label, e.g. `"Dec 13"`. */
fun formatDailyDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofPattern("MMM d", locale))

/** Full medium-style localized date, e.g. `"Dec 13, 2026"`. */
fun formatDailyDateFull(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

/** Full localized month + year header for the calendar archive, e.g. `"December 2026"`. */
fun formatDailyMonthYear(month: YearMonth, locale: Locale = Locale.getDefault()): String =
    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
