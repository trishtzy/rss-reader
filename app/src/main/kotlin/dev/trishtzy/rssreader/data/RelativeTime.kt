package dev.trishtzy.rssreader.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** "12m", "2h", "Yesterday", "3d", then a date. */
fun relativeTime(then: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val minutes = (now - then) / 60_000
    val thenDate = Instant.ofEpochMilli(then).atZone(zone).toLocalDate()
    val nowDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(thenDate, nowDate)
    return when {
        minutes < 1 -> "Now"
        minutes < 60 -> "${minutes}m"
        days == 0L || minutes < 6 * 60 -> "${minutes / 60}h"
        days == 1L -> "Yesterday"
        days < 7 -> "${days}d"
        thenDate.year == nowDate.year -> DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()).format(thenDate)
        else -> longDate(then, zone)
    }
}

fun longDate(then: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()).format(Instant.ofEpochMilli(then).atZone(zone))
