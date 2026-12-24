package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class RelapseEntry(
    val date: String = "",
    val timestamp: Long = 0L,
    val note: String = "",
    val previousStreak: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "date" to date,
        "timestamp" to timestamp,
        "note" to note.take(500),
        "previousStreak" to previousStreak.coerceIn(0L, 50000L)
    )
}

@Keep
@IgnoreExtraProperties
data class UserProgress(
    val cleanDates: List<String> = emptyList(),
    val relapseDates: List<String> = emptyList(),
    val streakResetAt: Long? = null,
    val relapseHistory: List<RelapseEntry> = emptyList(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val goalDays: Int = 90,
    val dailyIntention: String = "",
    val intentionDate: String = "",
    val urgeTimestamps: List<Long> = emptyList(),
    val urgesOvercomeCount: Int = 0,
    val unlockedBadges: Map<String, String> = emptyMap(),
    val trustedContactName: String = "",
    val trustedContactPhone: String = "",
    val bedtimeReminderTime: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFirestorePayload(): Map<String, Any?> {
        val payload = linkedMapOf<String, Any?>(
            "cleanDates" to cleanDates.distinct().sorted().takeLast(MAX_CLEAN_DATES),
            "relapseDates" to relapseDates.distinct().sorted().takeLast(MAX_RELAPSE_DATES),
            "relapseHistory" to relapseHistory.takeLast(MAX_RELAPSE_HISTORY).map { it.toMap() },
            "currentStreak" to currentStreak.coerceIn(0, 50000),
            "longestStreak" to longestStreak.coerceIn(0, 50000),
            "goalDays" to goalDays.coerceIn(1, 3650),
            "dailyIntention" to dailyIntention.take(MAX_INTENTION_LENGTH),
            "intentionDate" to intentionDate.take(20),
            "urgeTimestamps" to urgeTimestamps.takeLast(MAX_URGE_TIMESTAMPS),
            "urgesOvercomeCount" to urgesOvercomeCount.coerceIn(0, 100000),
            "unlockedBadges" to unlockedBadges.entries.take(MAX_BADGES).associate { it.key to it.value },
            "trustedContactName" to trustedContactName.take(MAX_CONTACT_NAME_LENGTH),
            "trustedContactPhone" to trustedContactPhone.take(MAX_CONTACT_PHONE_LENGTH),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (streakResetAt != null && streakResetAt >= 0L) {
            payload["streakResetAt"] = streakResetAt
        }
        payload["bedtimeReminderTime"] = bedtimeReminderTime
        return payload
    }

    companion object {
        const val DEFAULT_GOAL_DAYS = 90
        const val MAX_CLEAN_DATES = 5000
        const val MAX_RELAPSE_DATES = 2000
        const val MAX_RELAPSE_HISTORY = 500
        const val MAX_URGE_TIMESTAMPS = 10000
        const val MAX_BADGES = 50
        const val MAX_INTENTION_LENGTH = 500
        const val MAX_CONTACT_NAME_LENGTH = 100
        const val MAX_CONTACT_PHONE_LENGTH = 40
        const val MAX_RELAPSE_NOTE_LENGTH = 500
    }
}

data class UndoCheckInSnapshot(
    val addedDate: String,
    val previousLongestStreak: Int,
    val previousCurrentStreak: Int,
    val newlyUnlockedBadgeIds: Set<String>
)
