package com.example.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class ElapsedDuration(
    val days: Int,
    val hours: Int,
    val minutes: Int,
    val seconds: Int
)

data class AutoSyncResult(
    val progress: UserProgress,
    val needsPersist: Boolean,
    val newlyUnlockedBadges: List<BadgeDefinition>
)

data class ManualDayResult(
    val progress: UserProgress,
    val newlyUnlockedBadges: List<BadgeDefinition>,
    val startDate: LocalDate
)

object StreakEngine {

    const val DAY_MILLIS = 86_400_000L
    const val HOUR_MILLIS = 3_600_000L
    const val MINUTE_MILLIS = 60_000L
    const val SECOND_MILLIS = 1_000L
    const val MAX_RING_TICKS = 90

    private val TurkishLocale: Locale = Locale.forLanguageTag("tr-TR")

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

    fun formatTurkishDayMonth(date: LocalDate): String {
        val month = date.month.getDisplayName(TextStyle.FULL, TurkishLocale)
            .replaceFirstChar { it.titlecase(TurkishLocale) }
        return "${date.dayOfMonth} $month"
    }

    fun formatTurkishFullDate(date: LocalDate): String {
        val month = date.month.getDisplayName(TextStyle.FULL, TurkishLocale)
            .replaceFirstChar { it.titlecase(TurkishLocale) }
        return "${date.dayOfMonth} $month ${date.year}"
    }

    fun formatIsoToTurkishDayMonth(isoDate: String): String {
        return try {
            formatTurkishDayMonth(LocalDate.parse(isoDate))
        } catch (_: Exception) {
            isoDate
        }
    }

    /**
     * Exact elapsed duration since [streakStartAt] epoch milliseconds.
     * Never drifts or relies on incrementing seconds++ state.
     */
    fun elapsedFromStart(
        streakStartAt: Long,
        nowMs: Long = System.currentTimeMillis()
    ): ElapsedDuration {
        val elapsedMillis = (nowMs - streakStartAt).coerceAtLeast(0L)
        val days = (elapsedMillis / DAY_MILLIS).toInt().coerceAtLeast(0)
        val remAfterDays = elapsedMillis % DAY_MILLIS
        val hours = (remAfterDays / HOUR_MILLIS).toInt()
        val remAfterHours = remAfterDays % HOUR_MILLIS
        val minutes = (remAfterHours / MINUTE_MILLIS).toInt()
        val seconds = ((remAfterHours % MINUTE_MILLIS) / SECOND_MILLIS).toInt()
        return ElapsedDuration(days = days, hours = hours, minutes = minutes, seconds = seconds)
    }

    /**
     * Backward-compatible migration: resolves [streakStartAt] for existing v1.1.0 users
     * without losing any historical progress or current streak.
     */
    fun resolveStreakStartAt(
        progress: UserProgress,
        today: LocalDate = today(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val existing = progress.streakStartAt
        if (existing != null && existing >= 0L) return existing

        val legacyStreak = calculateCurrentStreak(
            cleanDates = progress.cleanDates,
            relapseDates = progress.relapseDates,
            streakResetAt = progress.streakResetAt,
            today = today,
            zoneId = zoneId
        )
        return when {
            legacyStreak > 0 -> (nowMs - legacyStreak.toLong() * DAY_MILLIS).coerceAtLeast(0L)
            progress.streakResetAt != null && progress.streakResetAt >= 0L -> progress.streakResetAt
            else -> nowMs
        }
    }

    /**
     * Automatically syncs elapsed full days from [streakStartAt] into calendar cleanDates,
     * updates longestStreak & badges, and reports whether Firestore needs persistence.
     */
    fun syncAutoCleanDates(
        progress: UserProgress,
        today: LocalDate = today(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMs: Long = System.currentTimeMillis()
    ): AutoSyncResult {
        val wasMissingStartAt = progress.streakStartAt == null || progress.streakStartAt < 0L
        val startAt = resolveStreakStartAt(progress, today, zoneId, nowMs)
        val elapsedDays = elapsedFromStart(startAt, nowMs).days

        val cleanSet = progress.cleanDates.toMutableSet()
        val relapseSet = effectiveRelapseDateSet(progress.relapseDates, progress.streakResetAt, zoneId)
        var addedCleanDate = false

        // Mark completed full days [today - elapsedDays .. today - 1] automatically
        if (elapsedDays > 0) {
            val maxBackfill = elapsedDays.coerceAtMost(UserProgress.MAX_MANUAL_DAYS)
            for (i in 1L..maxBackfill.toLong()) {
                val dateIso = today.minusDays(i).toString()
                if (dateIso !in relapseSet && cleanSet.add(dateIso)) {
                    addedCleanDate = true
                }
            }
        }

        val updatedClean = if (addedCleanDate) {
            cleanSet.toList().sorted().takeLast(UserProgress.MAX_CLEAN_DATES)
        } else {
            progress.cleanDates
        }

        val updatedLongest = maxOf(
            progress.longestStreak,
            elapsedDays,
            calculateLongestStreak(
                cleanDates = updatedClean,
                relapseDates = progress.relapseDates,
                existingLongest = progress.longestStreak,
                streakResetAt = progress.streakResetAt,
                today = today,
                zoneId = zoneId
            )
        )

        val (updatedBadges, newlyUnlocked) = BadgesAndPhases.evaluateNewBadges(
            currentStreak = elapsedDays,
            urgesOvercomeCount = progress.urgesOvercomeCount,
            existingUnlocked = progress.unlockedBadges,
            todayIso = today.toString()
        )

        val changed = wasMissingStartAt ||
            addedCleanDate ||
            progress.currentStreak != elapsedDays ||
            progress.longestStreak != updatedLongest ||
            newlyUnlocked.isNotEmpty()

        return AutoSyncResult(
            progress = progress.copy(
                streakStartAt = startAt,
                cleanDates = updatedClean,
                currentStreak = elapsedDays,
                longestStreak = updatedLongest,
                unlockedBadges = updatedBadges
            ),
            needsPersist = changed,
            newlyUnlockedBadges = newlyUnlocked
        )
    }

    /**
     * Calculates current consecutive clean days in local time (used for legacy v1.1.0 migration).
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

    /**
     * Resets the live timer to 0 : 00 : 00 : 00 immediately while preserving past calendar history,
     * longestStreak, unlockedBadges, and favoriteTipIds.
     */
    fun applyReset(
        progress: UserProgress,
        note: String = "",
        today: LocalDate = today(),
        nowMs: Long = System.currentTimeMillis()
    ): UserProgress {
        val todayIso = today.toString()
        val cleanNote = note.trim().take(UserProgress.MAX_RELAPSE_NOTE_LENGTH)
        val entry = RelapseEntry(
            date = todayIso,
            timestamp = nowMs,
            note = cleanNote,
            previousStreak = progress.currentStreak.toLong()
        )
        return progress.copy(
            cleanDates = progress.cleanDates.filterNot { it == todayIso },
            relapseDates = (progress.relapseDates + todayIso).distinct().sorted(),
            streakResetAt = nowMs,
            streakStartAt = nowMs,
            relapseHistory = (progress.relapseHistory + entry).takeLast(UserProgress.MAX_RELAPSE_HISTORY),
            currentStreak = 0,
            longestStreak = progress.longestStreak
        )
    }

    /**
     * Sets the active streak to exactly [selectedDays] (clamped 0..3650).
     * Sets [streakStartAt] = nowMs - N * 86_400_000L so the live timer starts cleanly at N : 00 : 00 : 00,
     * backfills [today - N .. today - 1] clean days, clears overlapping relapseDates & streakResetAt,
     * updates longestStreak, and unlocks matching milestone badges.
     */
    fun applyManualStartDay(
        progress: UserProgress,
        selectedDays: Int,
        today: LocalDate = today(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMs: Long = System.currentTimeMillis()
    ): ManualDayResult {
        val safeDays = selectedDays.coerceIn(0, UserProgress.MAX_MANUAL_DAYS)
        val startAt = (nowMs - safeDays.toLong() * DAY_MILLIS).coerceAtLeast(0L)
        val startDate = today.minusDays(safeDays.toLong())
        val todayIso = today.toString()
        val boundaryIso = today.minusDays(safeDays.toLong() + 1L).toString()

        val backfillSet = HashSet<String>(safeDays)
        for (i in 1L..safeDays.toLong()) {
            backfillSet.add(today.minusDays(i).toString())
        }

        val updatedClean = progress.cleanDates
            .filterNot { it == todayIso || it == boundaryIso }
            .toMutableSet()
            .apply { addAll(backfillSet) }
            .toList()
            .sorted()
            .takeLast(UserProgress.MAX_CLEAN_DATES)

        val updatedRelapses = progress.relapseDates.filterNot { raw ->
            val parsed = try {
                LocalDate.parse(raw)
            } catch (_: Exception) {
                null
            }
            parsed != null && !parsed.isBefore(startDate) && !parsed.isAfter(today)
        }

        val computedLongest = maxOf(
            progress.longestStreak,
            safeDays,
            calculateLongestStreak(
                cleanDates = updatedClean,
                relapseDates = updatedRelapses,
                existingLongest = progress.longestStreak,
                streakResetAt = null,
                today = today,
                zoneId = zoneId
            )
        )

        val (updatedBadges, newlyUnlocked) = BadgesAndPhases.evaluateNewBadges(
            currentStreak = safeDays,
            urgesOvercomeCount = progress.urgesOvercomeCount,
            existingUnlocked = progress.unlockedBadges,
            todayIso = todayIso
        )

        return ManualDayResult(
            progress = progress.copy(
                cleanDates = updatedClean,
                relapseDates = updatedRelapses,
                streakResetAt = null,
                streakStartAt = startAt,
                currentStreak = safeDays,
                longestStreak = computedLongest,
                unlockedBadges = updatedBadges
            ),
            newlyUnlockedBadges = newlyUnlocked,
            startDate = startDate
        )
    }

    fun toggleFavoriteTip(progress: UserProgress, tipId: Int): UserProgress {
        val safeId = tipId.coerceIn(0, UserProgress.MAX_TIP_ID)
        val updated = if (safeId in progress.favoriteTipIds) {
            progress.favoriteTipIds.filterNot { it == safeId }
        } else {
            (progress.favoriteTipIds + safeId)
                .distinct()
                .sorted()
                .take(UserProgress.MAX_FAVORITE_TIPS)
        }
        return progress.copy(favoriteTipIds = updated)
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

    /**
     * Capped at 90 radial ticks so 180/365-day goals never overlap.
     */
    fun ringTickCount(goalDays: Int): Int = goalDays.coerceIn(1, MAX_RING_TICKS)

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
