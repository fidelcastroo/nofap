package com.example

import com.example.domain.BadgesAndPhases
import com.example.domain.DailyTips
import com.example.domain.PeakHourAnalyzer
import com.example.domain.RankSystem
import com.example.domain.StreakEngine
import com.example.domain.UserProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class FilizDomainTest {

    private val istanbulZone = ZoneId.of("Europe/Istanbul")

    @Test
    fun dailyTips_has365UniqueNonEmptyEntriesAndCorrectBoundaryMapping() {
        assertEquals(365, DailyTips.TIPS.size)
        assertTrue(DailyTips.TIPS.all { it.isNotBlank() })
        assertEquals(365, DailyTips.TIPS.toSet().size)

        // Day 0
        assertEquals(0, DailyTips.tipIdForElapsedDays(0))
        assertEquals(
            "Dürtüler dalga gibidir: yükselir, zirve yapar ve beklediğinde genellikle hafifler.",
            DailyTips.tipTextById(0)
        )
        assertEquals("Başlangıç", DailyTips.tipLabelById(0))

        // Day 1, 60, 365
        assertEquals(1, DailyTips.tipIdForElapsedDays(1))
        assertEquals("Dürtü bir emir değil, bir histir; hissedip uymamayı seçebilirsin.", DailyTips.tipTextById(1))
        assertEquals("1. Gün", DailyTips.tipLabelById(1))

        assertEquals(60, DailyTips.tipIdForElapsedDays(60))
        assertEquals("Kendine, zorlanan bir dostuna konuşacağın sesle konuş.", DailyTips.tipTextById(60))
        assertEquals("60. Gün", DailyTips.tipLabelById(60))

        assertEquals(365, DailyTips.tipIdForElapsedDays(365))
        assertEquals("Bir yıl: gün gün seçtin, emek verdin, kendine yer açtın. Yolun açık olsun.", DailyTips.tipTextById(365))
        assertEquals("365. Gün", DailyTips.tipLabelById(365))

        // Wrap-around after Day 365
        assertEquals(1, DailyTips.tipIdForElapsedDays(366))
        assertEquals(60, DailyTips.tipIdForElapsedDays(365 + 60))
    }

    @Test
    fun rankSystem_has365UniqueNonEmptyTitlesAndExactBoundaryMapping() {
        assertEquals(365, RankSystem.RANK_TITLES.size)
        assertTrue(RankSystem.RANK_TITLES.all { it.isNotBlank() })
        assertEquals(365, RankSystem.RANK_TITLES.toSet().size)

        assertEquals("Yeni Tohum", RankSystem.rankTitleForStreak(0))
        assertEquals("Yeni Tohum", RankSystem.rankTitleForStreak(-5))
        assertEquals("Cesur Başlangıç", RankSystem.rankTitleForStreak(1))
        assertEquals("İki Ayın Galibi", RankSystem.rankTitleForStreak(60))
        assertEquals("Bir Yılın Efsanesi", RankSystem.rankTitleForStreak(365))
        assertEquals("Bir Yılın Efsanesi", RankSystem.rankTitleForStreak(366))
        assertEquals("Bir Yılın Efsanesi", RankSystem.rankTitleForStreak(999))
    }

    @Test
    fun elapsedFromStart_computesExactDHMSAndClampsNegative() {
        val start = 1_700_000_000_000L
        val now = start + (3L * 86_400_000L) + (5L * 3_600_000L) + (12L * 60_000L) + 49_500L
        val elapsed = StreakEngine.elapsedFromStart(start, now)
        assertEquals(3, elapsed.days)
        assertEquals(5, elapsed.hours)
        assertEquals(12, elapsed.minutes)
        assertEquals(49, elapsed.seconds)

        val negative = StreakEngine.elapsedFromStart(start + 5_000L, start)
        assertEquals(0, negative.days)
        assertEquals(0, negative.hours)
        assertEquals(0, negative.minutes)
        assertEquals(0, negative.seconds)
    }

    @Test
    fun resolveStreakStartAt_migratesLegacyV110ProgressWithoutLoss() {
        val today = LocalDate.of(2026, 12, 26)
        val nowMs = ZonedDateTime.of(today, LocalTime.of(15, 0), istanbulZone).toInstant().toEpochMilli()

        // Existing streakStartAt takes precedence
        val explicit = UserProgress(streakStartAt = 1_700_000_000_000L)
        assertEquals(1_700_000_000_000L, StreakEngine.resolveStreakStartAt(explicit, today, istanbulZone, nowMs))

        // Legacy v1.1.0 doc with 3 clean days and no streakStartAt
        val legacy = UserProgress(
            streakStartAt = null,
            cleanDates = listOf("2026-12-23", "2026-12-24", "2026-12-25")
        )
        val resolved = StreakEngine.resolveStreakStartAt(legacy, today, istanbulZone, nowMs)
        assertEquals(nowMs - 3L * StreakEngine.DAY_MILLIS, resolved)

        // Legacy reset doc with 0 streak preserves reset timestamp
        val resetTs = nowMs - 3_600_000L
        val afterReset = UserProgress(streakStartAt = null, streakResetAt = resetTs)
        assertEquals(resetTs, StreakEngine.resolveStreakStartAt(afterReset, today, istanbulZone, nowMs))

        // Brand new doc uses nowMs
        assertEquals(nowMs, StreakEngine.resolveStreakStartAt(UserProgress(), today, istanbulZone, nowMs))
    }

    @Test
    fun syncAutoCleanDates_marksElapsedDaysUpdatesLongestAndBadges() {
        val today = LocalDate.of(2026, 12, 26)
        val nowMs = ZonedDateTime.of(today, LocalTime.of(12, 0), istanbulZone).toInstant().toEpochMilli()
        val startAt = nowMs - (7L * StreakEngine.DAY_MILLIS) - 60_000L

        val res = StreakEngine.syncAutoCleanDates(
            progress = UserProgress(streakStartAt = startAt, currentStreak = 2, longestStreak = 3),
            today = today,
            zoneId = istanbulZone,
            nowMs = nowMs
        )
        assertTrue(res.needsPersist)
        assertEquals(7, res.progress.currentStreak)
        assertEquals(7, res.progress.longestStreak)
        assertTrue("2026-12-19" in res.progress.cleanDates)
        assertTrue("2026-12-25" in res.progress.cleanDates)
        assertFalse("2026-12-26" in res.progress.cleanDates)
        assertTrue(res.newlyUnlockedBadges.any { it.id == "streak_7" })
    }

    @Test
    fun streak_keepsCountWhenTodayNotCheckedInYet() {
        val today = LocalDate.of(2026, 12, 23)
        val clean = listOf("2026-12-20", "2026-12-21", "2026-12-22")
        val streak = StreakEngine.calculateCurrentStreak(clean, emptyList(), today = today, zoneId = istanbulZone)
        assertEquals(3, streak)

        val checkedToday = clean + "2026-12-23"
        assertEquals(4, StreakEngine.calculateCurrentStreak(checkedToday, emptyList(), today = today, zoneId = istanbulZone))
    }

    @Test
    fun streak_ignoresFutureDatesAndStopsAtGap() {
        val today = LocalDate.of(2026, 12, 23)
        val clean = listOf("2026-12-19", "2026-12-21", "2026-12-22", "2026-12-23", "2026-12-24")
        assertEquals(3, StreakEngine.calculateCurrentStreak(clean, emptyList(), today = today, zoneId = istanbulZone))
    }

    @Test
    fun streak_localMidnightIstanbulDoesNotShiftToPreviousDay() {
        val zdt = ZonedDateTime.of(LocalDate.of(2026, 12, 23), LocalTime.of(1, 15), istanbulZone)
        val localDate = StreakEngine.localDateFromEpochMillis(zdt.toInstant().toEpochMilli(), istanbulZone)
        assertEquals(LocalDate.of(2026, 12, 23), localDate)
    }

    @Test
    fun applyReset_resetsStartAtAndPreservesPastHistoryLongestAndFavorites() {
        val today = LocalDate.of(2026, 12, 24)
        val progress = UserProgress(
            cleanDates = listOf("2026-12-20", "2026-12-21", "2026-12-22", "2026-12-23", "2026-12-24"),
            currentStreak = 5,
            longestStreak = 12,
            streakStartAt = 1_700_000_000_000L,
            favoriteTipIds = listOf(0, 1, 60),
            unlockedBadges = mapOf("streak_1" to "2026-12-20", "streak_3" to "2026-12-22")
        )
        val resetInstant = ZonedDateTime.of(today, LocalTime.of(14, 0), istanbulZone).toInstant().toEpochMilli()
        val updated = StreakEngine.applyReset(progress, note = "test", today = today, nowMs = resetInstant)

        assertEquals(0, updated.currentStreak)
        assertEquals(12, updated.longestStreak)
        assertEquals(resetInstant, updated.streakStartAt)
        assertEquals(resetInstant, updated.streakResetAt)
        assertFalse(today.toString() in updated.cleanDates)
        assertTrue(today.toString() in updated.relapseDates)
        assertTrue("2026-12-23" in updated.cleanDates)
        assertEquals(listOf(0, 1, 60), updated.favoriteTipIds)
        assertEquals(mapOf("streak_1" to "2026-12-20", "streak_3" to "2026-12-22"), updated.unlockedBadges)
    }

    @Test
    fun applyManualStartDay_setsStartAtBackfillsExactDaysAndUnlocksBadges() {
        val today = LocalDate.of(2026, 12, 24)
        val nowMs = ZonedDateTime.of(today, LocalTime.of(18, 0), istanbulZone).toInstant().toEpochMilli()
        val progress = UserProgress(
            cleanDates = listOf("2026-09-01"),
            relapseDates = listOf("2026-12-24", "2026-12-01"),
            streakResetAt = 1766550000000L,
            currentStreak = 0,
            longestStreak = 10
        )

        val res = StreakEngine.applyManualStartDay(
            progress = progress,
            selectedDays = 60,
            today = today,
            zoneId = istanbulZone,
            nowMs = nowMs
        )
        assertEquals(LocalDate.of(2026, 10, 25), res.startDate)
        assertEquals(nowMs - 60L * StreakEngine.DAY_MILLIS, res.progress.streakStartAt)
        assertEquals(60, res.progress.currentStreak)
        assertEquals(60, res.progress.longestStreak)
        assertNull(res.progress.streakResetAt)
        assertFalse(today.toString() in res.progress.relapseDates)
        assertFalse("2026-12-01" in res.progress.relapseDates)
        assertFalse(today.toString() in res.progress.cleanDates)
        assertTrue("2026-10-25" in res.progress.cleanDates)
        assertTrue("2026-12-23" in res.progress.cleanDates)
        assertTrue("2026-09-01" in res.progress.cleanDates)
        assertTrue(res.newlyUnlockedBadges.any { it.id == "streak_60" })
        assertEquals("İki Ayın Galibi", RankSystem.rankTitleForStreak(res.progress.currentStreak))
    }

    @Test
    fun applyManualStartDay_clampsUpperBoundAndBreaksBoundaryOnShorterStreak() {
        val today = LocalDate.of(2026, 12, 24)
        val initialClean = (1L..10L).map { today.minusDays(it).toString() }
        val progress = UserProgress(cleanDates = initialClean, currentStreak = 10, longestStreak = 10)

        val shortened = StreakEngine.applyManualStartDay(progress, selectedDays = 5, today = today, zoneId = istanbulZone)
        assertEquals(5, shortened.progress.currentStreak)
        assertEquals(10, shortened.progress.longestStreak)

        val clamped = StreakEngine.applyManualStartDay(progress, selectedDays = 99999, today = today, zoneId = istanbulZone)
        assertEquals(UserProgress.MAX_MANUAL_DAYS, clamped.progress.currentStreak)
        assertTrue(clamped.progress.cleanDates.size <= UserProgress.MAX_CLEAN_DATES)
    }

    @Test
    fun toggleFavoriteTip_addsRemovesDedupsAndClampsBounds() {
        var progress = UserProgress()
        progress = StreakEngine.toggleFavoriteTip(progress, 60)
        assertEquals(listOf(60), progress.favoriteTipIds)

        progress = StreakEngine.toggleFavoriteTip(progress, 0)
        assertEquals(listOf(0, 60), progress.favoriteTipIds)

        // Clamps above 365 -> 365, below 0 -> 0 (already present so removed)
        progress = StreakEngine.toggleFavoriteTip(progress, 999)
        assertEquals(listOf(0, 60, 365), progress.favoriteTipIds)

        progress = StreakEngine.toggleFavoriteTip(progress, 60)
        assertEquals(listOf(0, 365), progress.favoriteTipIds)
    }

    @Test
    fun turkishDateFormatting_formatsDayMonthAndFullDate() {
        val dec24 = LocalDate.of(2026, 12, 24)
        val oct25 = LocalDate.of(2026, 10, 25)
        assertEquals("24 Aralık", StreakEngine.formatTurkishDayMonth(dec24))
        assertEquals("25 Ekim 2026", StreakEngine.formatTurkishFullDate(oct25))
    }

    @Test
    fun radialRing_capsTicksAt90AndClampsGoalOverflow() {
        assertEquals(90, StreakEngine.ringTickCount(90))
        assertEquals(90, StreakEngine.ringTickCount(180))
        assertEquals(90, StreakEngine.ringTickCount(365))
        assertEquals(30, StreakEngine.ringTickCount(30))

        assertEquals(0f, StreakEngine.ringFillFraction(0, 90), 0.0001f)
        assertEquals(1f, StreakEngine.ringFillFraction(120, 90), 0.0001f)
        assertEquals(90, StreakEngine.filledTickCount(120, 90))
        assertEquals(60, StreakEngine.filledTickCount(60, 90))
    }

    @Test
    fun peakHourAnalyzer_detectsMidnightWrapAround23To01AndRecommends2230() {
        val t1 = ZonedDateTime.of(2026, 12, 20, 23, 15, 0, 0, istanbulZone).toInstant().toEpochMilli()
        val t2 = ZonedDateTime.of(2026, 12, 21, 0, 10, 0, 0, istanbulZone).toInstant().toEpochMilli()
        val t3 = ZonedDateTime.of(2026, 12, 22, 0, 45, 0, 0, istanbulZone).toInstant().toEpochMilli()
        val t4 = ZonedDateTime.of(2026, 12, 22, 15, 0, 0, 0, istanbulZone).toInstant().toEpochMilli()

        val result = PeakHourAnalyzer.analyze(listOf(t1, t2, t3, t4), istanbulZone)
        assertNotNull(result)
        assertEquals(23, result!!.startHour)
        assertEquals(1, result.endHour)
        assertEquals("23.00", result.startFormatted)
        assertEquals("01.00", result.endFormatted)
        assertEquals("22.30", result.reminderFormattedTurkish)
        assertEquals("22:30", result.reminderStorageValue)
    }

    @Test
    fun peakHourAnalyzer_tieBreaksByMostRecentTimestamp() {
        val old1 = ZonedDateTime.of(2026, 12, 1, 14, 5, 0, 0, istanbulZone).toInstant().toEpochMilli()
        val old2 = ZonedDateTime.of(2026, 12, 2, 14, 30, 0, 0, istanbulZone).toInstant().toEpochMilli()
        val new1 = ZonedDateTime.of(2026, 12, 10, 20, 10, 0, 0, istanbulZone).toInstant().toEpochMilli()
        val new2 = ZonedDateTime.of(2026, 12, 12, 20, 45, 0, 0, istanbulZone).toInstant().toEpochMilli()

        val result = PeakHourAnalyzer.analyze(listOf(old1, old2, new1, new2), istanbulZone)
        assertNotNull(result)
        assertEquals(2, result!!.count)
        assertTrue(result.startHour in listOf(19, 20))
    }

    @Test
    fun badgesAndPhases_exactCountsAndDay0And365Plus() {
        assertEquals(11, BadgesAndPhases.STREAK_BADGES.size)
        assertEquals(4, BadgesAndPhases.URGE_BADGES.size)
        assertEquals(0, BadgesAndPhases.currentPhase(0).index)
        assertEquals(5, BadgesAndPhases.currentPhase(400).index)
    }
}
