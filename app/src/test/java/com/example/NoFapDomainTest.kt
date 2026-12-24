package com.example

import com.example.domain.BadgesAndPhases
import com.example.domain.PeakHourAnalyzer
import com.example.domain.StreakEngine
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

class NoFapDomainTest {

    private val istanbulZone = ZoneId.of("Europe/Istanbul")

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
        // 01:15 Istanbul (UTC+3) is 22:15 UTC previous day
        val zdt = ZonedDateTime.of(LocalDate.of(2026, 12, 23), LocalTime.of(1, 15), istanbulZone)
        val localDate = StreakEngine.localDateFromEpochMillis(zdt.toInstant().toEpochMilli(), istanbulZone)
        assertEquals(LocalDate.of(2026, 12, 23), localDate)
    }

    @Test
    fun relapse_resetsCurrentStreakWhilePreservingLongestAndCalendarHistory() {
        val today = LocalDate.of(2026, 12, 23)
        val clean = listOf("2026-12-18", "2026-12-19", "2026-12-20", "2026-12-21", "2026-12-22", "2026-12-23")
        val relapse = listOf("2026-12-23")

        val resetInstant = ZonedDateTime.of(today, LocalTime.of(14, 0), istanbulZone).toInstant().toEpochMilli()

        assertEquals(0, StreakEngine.calculateCurrentStreak(clean, relapse, resetInstant, today, istanbulZone))
        assertEquals(5, StreakEngine.calculateLongestStreak(clean, relapse, existingLongest = 5, streakResetAt = resetInstant, today = today, zoneId = istanbulZone))
        // Relapse overrides clean date on calendar display for today
        assertFalse(StreakEngine.isEffectivelyCleanOnDate(today, clean, relapse, resetInstant, today, istanbulZone))
        // Previous clean days remain visible
        assertTrue(StreakEngine.isEffectivelyCleanOnDate(LocalDate.of(2026, 12, 22), clean, relapse, resetInstant, today, istanbulZone))
        // Same-day check-in blocked after relapse
        assertFalse(StreakEngine.canCheckInDate(today, clean, relapse, resetInstant, today, istanbulZone))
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
    fun peakHourAnalyzer_requiresMinimum3Urges() {
        val t1 = ZonedDateTime.of(2026, 12, 20, 23, 10, 0, 0, istanbulZone).toInstant().toEpochMilli()
        val t2 = ZonedDateTime.of(2026, 12, 21, 0, 20, 0, 0, istanbulZone).toInstant().toEpochMilli()
        assertNull(PeakHourAnalyzer.analyze(listOf(t1, t2), istanbulZone))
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
        // Two urges in 14..15 window (older), two urges in 20..21 window (newer)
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

        // Day 0 -> next milestone is 1. gün / 1 gün kaldı
        val zeroNext = BadgesAndPhases.nextStreakMilestone(0)
        assertNotNull(zeroNext)
        assertEquals(1, zeroNext!!.first.threshold)
        assertEquals(1, zeroNext.second)
        assertEquals(0, BadgesAndPhases.currentPhase(0).index)

        // Day 365+ -> all milestones completed
        assertNull(BadgesAndPhases.nextStreakMilestone(365))
        assertNull(BadgesAndPhases.nextStreakMilestone(400))
        assertEquals(5, BadgesAndPhases.currentPhase(400).index)

        // Unlocked badges remain unlocked even when currentStreak resets to 0
        val (firstUnlock, newly1) = BadgesAndPhases.evaluateNewBadges(7, 1, emptyMap(), "2026-12-23")
        assertTrue(newly1.any { it.id == "streak_1" })
        assertTrue(newly1.any { it.id == "streak_3" })
        assertTrue(newly1.any { it.id == "streak_7" })
        assertTrue(newly1.any { it.id == "urge_1" })

        val (afterRelapse, newly2) = BadgesAndPhases.evaluateNewBadges(0, 1, firstUnlock, "2026-12-24")
        assertTrue(newly2.isEmpty())
        assertEquals("2026-12-23", afterRelapse["streak_7"])
    }
}
