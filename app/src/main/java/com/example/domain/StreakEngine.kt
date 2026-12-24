package com.example.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object StreakEngine {

    const val MAX_RING_TICKS = 90

    fun today(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate = LocalDate.now(zoneId)

    fun localDateFromEpochMillis(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Günaydın"
        in 12..17 -> "İyi günler"
        in 18..21 -> "İyi akşamlar"
        else -> "İyi geceler"
    }

    /**
     * Calculates current consecutive clean days in local time.
     * - Future dates are ignored.
     * - If today has a relapse recorded (relapseDates or streakResetAt on today), streak is 0.
     * - If today is not yet checked in, streak does NOT reset; counting starts from yesterday.
     * - Counting stops at the first missing day or any date present in relapseDates.
     */
    fun calculateCurrentStreak(
        cleanDates: Collection<String>,
        relapseDates: Collection<String>,
        streakResetAt: Long? = null,
        today: LocalDate = today(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val effectiveRelapses = effectiveRelapseDateSet(relapseDates, streakResetAt, zoneId)
        val todayIso = today.toString()
        if (todayIso in effectiveRelapses) return 0

        val validCleanDates = parseValidDates(cleanDates)
            .filter { !it.isAfter(today) && it.toString() !in effectiveRelapses }
            .toSet()

        if (validCleanDates.isEmpty()) return 0

        var cursor = if (today in validCleanDates) today else today.minusDays(1)
        var streak = 0
        while (cursor in validCleanDates && cursor.toString() !in effectiveRelapses) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /**
     * Computes longest historical consecutive clean run without discarding records after a relapse.
     */
    fun calculateLongestStreak(
        cleanDates: Collection<String>,
        relapseDates: Collection<String>,
        existingLongest: Int = 0,
        streakResetAt: Long? = null,
        today: LocalDate = today(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val effectiveRelapses = effectiveRelapseDateSet(relapseDates, streakResetAt, zoneId)
        val sortedDates = parseValidDates(cleanDates)
            .filter { !it.isAfter(today) && it.toString() !in effectiveRelapses }
            .distinct()
            .sorted()

        var best = existingLongest.coerceAtLeast(0)
        var run = 0
        var prev: LocalDate? = null
        for (date in sortedDates) {
            run = if (prev != null && prev.plusDays(1) == date) {
                run + 1
            } else {
                1
            }
            if (run > best) best = run
            prev = date
        }
        return best
    }

    fun isRelapsedOnDate(
        date: LocalDate,
        relapseDates: Collection<String>,
        streakResetAt: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean = date.toString() in effectiveRelapseDateSet(relapseDates, streakResetAt, zoneId)

    /**
     * Calendar display priority: if a date has both a clean record and a relapse/reset,
     * relapse wins so the UI never displays a contradictory golden completed box.
     */
    fun isEffectivelyCleanOnDate(
        date: LocalDate,
        cleanDates: Collection<String>,
        relapseDates: Collection<String>,
        streakResetAt: Long? = null,
        today: LocalDate = today(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (date.isAfter(today)) return false
        if (isRelapsedOnDate(date, relapseDates, streakResetAt, zoneId)) return false
        return date.toString() in cleanDates
    }

    fun canCheckInDate(
        targetDate: LocalDate,
        cleanDates: Collection<String>,
        relapseDates: Collection<String>,
        streakResetAt: Long? = null,
        today: LocalDate = today(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (targetDate.isAfter(today)) return false
        if (targetDate != today) return false
        if (isRelapsedOnDate(targetDate, relapseDates, streakResetAt, zoneId)) return false
        return targetDate.toString() !in cleanDates
    }

    /**
     * Capped at 90 radial ticks so 180/365-day goals never overlap.
     */
    fun ringTickCount(goalDays: Int): Int {
        return goalDays.coerceIn(1, MAX_RING_TICKS)
    }

    /**
     * Returns progress ratio clamped strictly to [0f, 1f] so exceeding the goal stays 100% full.
     */
    fun ringFillFraction(currentStreak: Int, goalDays: Int): Float {
        if (goalDays <= 0 || currentStreak <= 0) return 0f
        return (currentStreak.toFloat() / goalDays.toFloat()).coerceIn(0f, 1f)
    }

    fun filledTickCount(currentStreak: Int, goalDays: Int): Int {
        val totalTicks = ringTickCount(goalDays)
        val fraction = ringFillFraction(currentStreak, goalDays)
        if (fraction >= 1f) return totalTicks
        if (fraction <= 0f) return 0
        return (fraction * totalTicks).toInt().coerceIn(0, totalTicks)
    }

    private fun effectiveRelapseDateSet(
        relapseDates: Collection<String>,
        streakResetAt: Long?,
        zoneId: ZoneId
    ): Set<String> {
        val set = relapseDates.toMutableSet()
        if (streakResetAt != null && streakResetAt > 0L) {
            set.add(localDateFromEpochMillis(streakResetAt, zoneId).toString())
        }
        return set
    }

    private fun parseValidDates(dates: Collection<String>): List<LocalDate> {
        return dates.mapNotNull { raw ->
            try {
                LocalDate.parse(raw)
            } catch (_: Exception) {
                null
            }
        }
    }
}
