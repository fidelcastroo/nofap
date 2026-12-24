package com.example.reminders

import android.content.Context

object ReminderPrefs {
    private const val PREFS_NAME = "filiz_reminder_prefs"
    private const val LEGACY_PREFS_NAME = "nofap_reminder_prefs"
    private const val KEY_TIME = "bedtime_reminder_time"
    private const val KEY_MIGRATED = "migrated_from_legacy"

    /**
     * Migrates saved reminder time from the legacy prefs file once, returning the migrated time if any.
     */
    fun migrateLegacyIfNeeded(context: Context): String? {
        val appContext = context.applicationContext
        val currentPrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (currentPrefs.getBoolean(KEY_MIGRATED, false)) return null

        val legacyPrefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        val legacyTime = legacyPrefs.getString(KEY_TIME, null)
        val existingNewTime = currentPrefs.getString(KEY_TIME, null)
        val resolved = existingNewTime ?: legacyTime

        currentPrefs.edit().apply {
            if (!resolved.isNullOrBlank()) {
                putString(KEY_TIME, resolved)
            }
            putBoolean(KEY_MIGRATED, true)
        }.apply()

        if (legacyPrefs.all.isNotEmpty()) {
            legacyPrefs.edit().clear().apply()
        }
        return legacyTime
    }

    fun saveTime(context: Context, hhMm: String?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (hhMm.isNullOrBlank()) {
                remove(KEY_TIME)
            } else {
                putString(KEY_TIME, hhMm)
            }
            putBoolean(KEY_MIGRATED, true)
        }.apply()
    }

    fun getTime(context: Context): String? {
        val appContext = context.applicationContext
        migrateLegacyIfNeeded(appContext)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TIME, null)
    }
}
