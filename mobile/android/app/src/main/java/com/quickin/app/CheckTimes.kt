package com.quickin.app

import java.text.DateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Check-in / check-out times a host sets on a listing — the Kotlin twin of the backend's
 * `check-times-core.ts`, iOS `CheckTimes.swift` and the web `check-times-core.ts`.
 *
 * Stored and sent as 24-hour `"HH:MM"` text; the backend defaults every listing to 14:00 / 12:00.
 * Pure (no Android imports), so the JVM unit tests cover it.
 */
object CheckTimes {
    const val DEFAULT_CHECK_IN = "14:00"
    const val DEFAULT_CHECK_OUT = "12:00"

    private val TIME_RE = Regex("""^(\d{1,2}):(\d{2})(?::(\d{2}))?$""")

    /** `"HH:MM"` (hour padded, seconds dropped), or null when not a valid 00:00–23:59 time. */
    fun normalize(raw: String?): String? {
        val m = TIME_RE.matchEntire(raw?.trim() ?: return null) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        val sec = m.groupValues[3].ifEmpty { "0" }.toInt()
        if (h > 23 || min > 59 || sec > 59) return null
        return value(h, min)
    }

    /** Hour and minute of a stored value, falling back to [fallback] when unreadable. */
    fun components(raw: String?, fallback: String): Pair<Int, Int> {
        val v = normalize(raw) ?: fallback
        val (h, m) = v.split(":").map { it.toInt() }
        return h to m
    }

    /** `"HH:MM"` from an hour and minute. */
    fun value(hour: Int, minute: Int): String =
        "%02d:%02d".format(Locale.ROOT, hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    /** The time in [locale] — "2:00 PM" in en-US, "14:00" in fr-FR. */
    fun display(raw: String?, fallback: String, locale: Locale): String {
        val (h, m) = components(raw, fallback)
        val utc = TimeZone.getTimeZone("UTC")
        val cal = Calendar.getInstance(utc, locale).apply {
            clear()
            set(2000, Calendar.JANUARY, 1, h, m, 0)
        }
        val f = DateFormat.getTimeInstance(DateFormat.SHORT, locale)
        f.timeZone = utc
        return f.format(cal.time)
    }
}
