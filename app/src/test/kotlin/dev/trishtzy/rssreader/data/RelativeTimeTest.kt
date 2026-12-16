package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class RelativeTimeTest {
    private fun at(text: String) = Instant.parse(text).toEpochMilli()

    @Test fun matchesTheDesignsLabels() {
        val now = at("2026-12-16T12:00:00Z")
        mapOf(
            "2026-12-16T11:59:30Z" to "Now", "2026-12-16T11:48:00Z" to "12m", "2026-12-16T07:00:00Z" to "5h",
            "2026-12-15T09:00:00Z" to "Yesterday", "2026-12-13T09:00:00Z" to "3d", "2026-11-02T09:00:00Z" to "2 Nov",
            "2025-11-02T09:00:00Z" to "2 Nov 2025",
        ).forEach { (then, label) -> assertEquals(label, relativeTime(at(then), now, ZoneOffset.UTC)) }
    }

    @Test fun staysInHoursJustAfterMidnight() =
        assertEquals("2h", relativeTime(at("2026-12-15T23:00:00Z"), at("2026-12-16T01:00:00Z"), ZoneOffset.UTC))
}
