package com.example

import com.example.domain.BadgesAndPhases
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
    fun rankSystem_mapsAllKeyFilizTiersCorrectly() {
        assertEquals("Yeni Tohum", RankSystem.rankTitleForStreak(0))
        assertEquals("İlk Kıvılcım", RankSystem.rankTitleForStreak(1))
        assertEquals("İlk Kıvılcım", RankSystem.rankTitleForStreak(2))
        assertEquals("Uyanan Filiz", RankSystem.rankTitleForStreak(3))
        assertEquals("Genç Dal", RankSystem.rankTitleForStreak(7))
        assertEquals("Kök Salan", RankSystem.rankTitleForStreak(14))
        assertEquals("Çelik Gövde", RankSystem.rankTitleForStreak(30))
        assertEquals("Güçlü Çınar", RankSystem.rankTitleForStreak(45))
        assertEquals("Yıkılmaz Titan", RankSystem.rankTitleForStreak(60))
        assertEquals("Yıkılmaz Titan", RankSystem.rankTitleForStreak(89))
        assertEquals("Zirve Muhafızı", RankSystem.rankTitleForStreak(90))
        assertEquals("Efsanevi Meşe", RankSystem.rankTitleForStreak(180))
        assertEquals("Ölümsüz Çınar", RankSystem.rankTitleForStreak(365))
        assertEquals("Ölümsüz Çınar", RankSystem.rankTitleForStreak(500))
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
        assertFalse(StreakEngine.canCheckInDate(LocalDate.of(2026, 12, 24), clean, emptyList(), today = today, zoneId = istanbulZone))
    }

    @Test
    fun streak_localMidnightIstanbulDoesNotShiftToPreviousDay() {
        val zdt = ZonedDateTime.of(LocalDate.of(2026, 12, 23), LocalTime.of(1, 15), istanbulZone)
        val localDate = StreakEngine.localDateFromEpochMillis(zdt.toInstant().toEpochMilli(), istanbulZone)
        assertEquals(LocalDate.of(2026, 12, 23), localDate)
    }

    @Test
    fun applyReset_removesTodayFromCleanDatesAndPreservesPastHistoryAndLongest() {
        val today = LocalDate.of(2026, 12, 24)
        val progress = UserProgress(
            cleanDates = listOf("2026-12-20", "2026-12-21", "2026-12-22", "2026-12-23", "2026-12-24"),
            currentStreak = 5,
            longestStreak = 12,
            unlockedBadges = mapOf("streak_1" to "2026-12-20", "streak_3" to "2026-12-22")
        )
        val resetInstant = ZonedDateTime.of(today, LocalTime.of(14, 0), istanbulZone).toInstant().toEpochMilli()
        val updated = StreakEngine.applyReset(progress, note = "test", today = today, nowMs = resetInstant)

        assertEquals(0, updated.currentStreak)
        assertEquals(12, updated.longestStreak)
        assertFalse(today.toString() in updated.cleanDates)
        assertTrue(today.toString() in updated.relapseDates)
        assertTrue("2026-12-23" in updated.cleanDates)
        assertEquals(mapOf("streak_1" to "2026-12-20", "streak_3" to "2026-12-22"), updated.unlockedBadges)
    }

    @Test
    fun applyManualStartDay_backfillsExactDaysClearsResetAndUnlocksBadges() {
        val today = LocalDate.of(2026, 12, 24)
        val progress = UserProgress(
            cleanDates = listOf("2026-09-01"),
            relapseDates = listOf("2026-12-24", "2026-12-01"),
            streakResetAt = 1766550000000L,
            currentStreak = 0,
            longestStreak = 10
        )

        val res = StreakEngine.applyManualStartDay(progress, selectedDays = 60, today = today, zoneId = istanbulZone)
        assertEquals(LocalDate.of(2026, 10, 25), res.startDate)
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
        assertEquals("Yıkılmaz Titan", RankSystem.rankTitleForStreak(res.progress.currentStreak))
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
    fun badgesAndMilestones_exactCountsAndDay0And365Plus() {
        assertEquals(11, BadgesAndPhases.STREAK_BADGES.size)
        assertEquals(4, BadgesAndPhases.URGE_BADGES.size)

        val zeroNext = BadgesAndPhases.nextStreakMilestone(0)
        assertNotNull(zeroNext)
        assertEquals(1, zeroNext!!.first.threshold)
        assertEquals(1, zeroNext.second)
        assertEquals(0, BadgesAndPhases.currentPhase(0).index)

        assertNull(BadgesAndPhases.nextStreakMilestone(365))
        assertNull(BadgesAndPhases.nextStreakMilestone(400))
        assertEquals(5, BadgesAndPhases.currentPhase(400).index)
    }
}
