package com.example.reminders

import android.content.Context

object ReminderPrefs {
    private const val PREFS_NAME = "nofap_reminder_prefs"
    private const val KEY_TIME = "bedtime_reminder_time"

    fun saveTime(context: Context, hhMm: String?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (hhMm.isNullOrBlank()) {
                remove(KEY_TIME)
            } else {
                putString(KEY_TIME, hhMm)
            }
        }.apply()
    }

    fun getTime(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TIME, null)
    }
}
