package com.example.domain

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class PeakUrgeWindow(
    val startHour: Int,
    val endHour: Int,
    val count: Int,
    val recommendedReminderHour: Int,
    val recommendedReminderMinute: Int
) {
    val startFormatted: String get() = PeakHourAnalyzer.formatTurkishTime(startHour, 0)
    val endFormatted: String get() = PeakHourAnalyzer.formatTurkishTime(endHour, 0)
    val reminderFormattedTurkish: String
        get() = PeakHourAnalyzer.formatTurkishTime(recommendedReminderHour, recommendedReminderMinute)
    val reminderStorageValue: String
        get() = String.format(Locale.ROOT, "%02d:%02d", recommendedReminderHour, recommendedReminderMinute)
}

object PeakHourAnalyzer {

    const val MIN_URGES_FOR_INSIGHT = 3

    /**
     * Analyzes urge timestamps in local time using a 2-hour wrap-around sliding window {h, (h+1)%24}.
     * Tie-break rule:
     * 1. Highest count in {h, (h+1)%24}
     * 2. Window containing the most recent urge timestamp
     * 3. Later local start hour (h)
     */
    fun analyze(
        urgeTimestamps: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeakUrgeWindow? {
        if (urgeTimestamps.size < MIN_URGES_FOR_INSIGHT) return null

        val countsByHour = IntArray(24)
        val latestTimestampByHour = LongArray(24) { Long.MIN_VALUE }

        for (ts in urgeTimestamps) {
            val localHour = Instant.ofEpochMilli(ts).atZone(zoneId).hour
            countsByHour[localHour] += 1
            if (ts > latestTimestampByHour[localHour]) {
                latestTimestampByHour[localHour] = ts
            }
        }

        var bestStartHour = 0
        var bestCount = -1
        var bestLatestTs = Long.MIN_VALUE

        for (h in 0..23) {
            val nextHour = (h + 1) % 24
            val windowCount = countsByHour[h] + countsByHour[nextHour]
            val windowLatest = maxOf(latestTimestampByHour[h], latestTimestampByHour[nextHour])

            val isBetter = when {
                windowCount > bestCount -> true
                windowCount < bestCount -> false
                windowLatest > bestLatestTs -> true
                windowLatest < bestLatestTs -> false
                h > bestStartHour -> true
                else -> false
            }

            if (isBetter) {
                bestStartHour = h
                bestCount = windowCount
                bestLatestTs = windowLatest
            }
        }

        if (bestCount <= 0) return null

        val endHour = (bestStartHour + 2) % 24
        val reminderTotalMinutes = ((bestStartHour * 60) - 30 + 24 * 60) % (24 * 60)
        val reminderHour = reminderTotalMinutes / 60
        val reminderMinute = reminderTotalMinutes % 60

        return PeakUrgeWindow(
            startHour = bestStartHour,
            endHour = endHour,
            count = bestCount,
            recommendedReminderHour = reminderHour,
            recommendedReminderMinute = reminderMinute
        )
    }

    fun formatTurkishTime(hour: Int, minute: Int): String {
        return String.format(Locale.ROOT, "%02d.%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    fun formatStorageTimeToTurkish(hhMm: String): String {
        val parts = hhMm.split(":")
        if (parts.size != 2) return hhMm.replace(":", ".")
        val h = parts[0].toIntOrNull() ?: return hhMm.replace(":", ".")
        val m = parts[1].toIntOrNull() ?: return hhMm.replace(":", ".")
        return formatTurkishTime(h, m)
    }
}
