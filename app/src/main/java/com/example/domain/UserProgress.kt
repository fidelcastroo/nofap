package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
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
        "note" to note.take(UserProgress.MAX_RELAPSE_NOTE_LENGTH),
        "previousStreak" to previousStreak.coerceIn(0L, 50000L)
    )
}

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val dateIso: String = "",
    val clientCreatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sortKeyMillis: Long
        get() = createdAt?.toDate()?.time ?: clientCreatedAtMs

    fun toCreatePayload(): Map<String, Any> = mapOf(
        "title" to title.trim().take(MAX_TITLE_LENGTH),
        "content" to content.trim().take(MAX_CONTENT_LENGTH),
        "dateIso" to dateIso,
        "clientCreatedAtMs" to clientCreatedAtMs.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdatePayload(): Map<String, Any> = mapOf(
        "title" to title.trim().take(MAX_TITLE_LENGTH),
        "content" to content.trim().take(MAX_CONTENT_LENGTH),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_CONTENT_LENGTH = 4000
    }
}

@Keep
@IgnoreExtraProperties
data class UserProgress(
    val cleanDates: List<String> = emptyList(),
    val relapseDates: List<String> = emptyList(),
    val streakResetAt: Long? = null,
    val streakStartAt: Long? = null,
    val relapseHistory: List<RelapseEntry> = emptyList(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val goalDays: Int = DEFAULT_GOAL_DAYS,
    val dailyIntention: String = "",
    val intentionDate: String = "",
    val urgeTimestamps: List<Long> = emptyList(),
    val urgesOvercomeCount: Int = 0,
    val unlockedBadges: Map<String, String> = emptyMap(),
    val favoriteTipIds: List<Int> = emptyList(),
    val bedtimeReminderTime: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFirestorePayload(): Map<String, Any?> {
        val safeFavorites = favoriteTipIds
            .asSequence()
            .filter { it in 0..MAX_TIP_ID }
            .distinct()
            .sorted()
            .take(MAX_FAVORITE_TIPS)
            .toList()
        return linkedMapOf(
            "cleanDates" to cleanDates.distinct().sorted().takeLast(MAX_CLEAN_DATES),
            "relapseDates" to relapseDates.distinct().sorted().takeLast(MAX_RELAPSE_DATES),
            "streakResetAt" to streakResetAt?.takeIf { it >= 0L },
            "streakStartAt" to streakStartAt?.takeIf { it >= 0L },
            "relapseHistory" to relapseHistory.takeLast(MAX_RELAPSE_HISTORY).map { it.toMap() },
            "currentStreak" to currentStreak.coerceIn(0, 50000),
            "longestStreak" to longestStreak.coerceIn(0, 50000),
            "goalDays" to goalDays.coerceIn(1, MAX_MANUAL_DAYS),
            "dailyIntention" to dailyIntention.take(MAX_INTENTION_LENGTH),
            "intentionDate" to intentionDate.take(20),
            "urgeTimestamps" to urgeTimestamps.takeLast(MAX_URGE_TIMESTAMPS),
            "urgesOvercomeCount" to urgesOvercomeCount.coerceIn(0, 100000),
            "unlockedBadges" to unlockedBadges.entries.take(MAX_BADGES).associate { it.key to it.value },
            "favoriteTipIds" to safeFavorites,
            "bedtimeReminderTime" to bedtimeReminderTime,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    companion object {
        const val DEFAULT_GOAL_DAYS = 90
        const val MAX_MANUAL_DAYS = 3650
        const val MAX_TIP_ID = 365
        const val MAX_FAVORITE_TIPS = 366
        const val MAX_CLEAN_DATES = 5000
        const val MAX_RELAPSE_DATES = 2000
        const val MAX_RELAPSE_HISTORY = 500
        const val MAX_URGE_TIMESTAMPS = 10000
        const val MAX_BADGES = 50
        const val MAX_INTENTION_LENGTH = 500
        const val MAX_RELAPSE_NOTE_LENGTH = 500
    }
}
