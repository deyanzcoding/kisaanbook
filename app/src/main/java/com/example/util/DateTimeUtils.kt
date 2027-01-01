package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small date helpers for labels shown in the app.
 *
 * A new [SimpleDateFormat] is created for each call because that class is
 * not thread-safe and must not be shared between threads.
 */
object DateTimeUtils {

    private const val DATE_PATTERN = "dd MMM yyyy"

    /** Label used for mandi prices refreshed today. */
    fun getUpdatedTodayText(): String = "Updated Today"

    /** Formats [date] as, for example, "01 Jan 2027". */
    fun formatDate(date: Date, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat(DATE_PATTERN, locale).format(date)

    /** Today's date in the same format as [formatDate]. */
    fun todayLabel(
        locale: Locale = Locale.getDefault(),
        now: Date = Date()
    ): String = formatDate(now, locale)

    /** Human-readable label for a whole number of days in the past. */
    fun daysAgoLabel(daysAgo: Int): String {
        require(daysAgo >= 0) { "daysAgo must not be negative" }
        return when (daysAgo) {
            0 -> "Today"
            1 -> "Yesterday"
            else -> "$daysAgo days ago"
        }
    }
}
