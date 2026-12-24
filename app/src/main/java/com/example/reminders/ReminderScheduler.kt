package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

object ReminderScheduler {

    const val CHANNEL_ID = "filiz_bedtime_reminder"
    private const val LEGACY_CHANNEL_ID = "nofap_bedtime_reminder"
    const val NOTIFICATION_ID = 2026
    private const val REQUEST_CODE = 2026

    fun ensureNotificationChannel(context: Context) {
        val appContext = context.applicationContext
        val migratedTime = ReminderPrefs.migrateLegacyIfNeeded(appContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
            // Remove legacy notification channel if it exists from v1.0
            try {
                if (manager.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
                    manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
                }
            } catch (_: Exception) {
                // Non-fatal cleanup
            }
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Uyku Hatırlatıcısı",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Zorlandığın saatlerden önce akşam rutini hatırlatmaları."
            }
            manager.createNotificationChannel(channel)
        }

        if (!migratedTime.isNullOrBlank()) {
            cancelPendingIntentOnly(appContext)
            scheduleDailyReminder(appContext, migratedTime)
        }
    }

    fun scheduleDailyReminder(context: Context, hhMm: String) {
        val parts = hhMm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: return

        val appContext = context.applicationContext
        val formatted = String.format(Locale.ROOT, "%02d:%02d", hour, minute)
        ReminderPrefs.saveTime(appContext, formatted)
        ensureChannelOnly(appContext)

        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(appContext)

        val zoneId = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zoneId)
        var target = ZonedDateTime.of(
            LocalDate.now(zoneId),
            LocalTime.of(hour, minute),
            zoneId
        )
        if (!target.isAfter(now.plusSeconds(5))) {
            target = target.plusDays(1)
        }

        val triggerAtMillis = target.toInstant().toEpochMilli()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (se: SecurityException) {
            Log.w("Reminder", "Falling back to inexact allowWhileIdle alarm: ${se.message}")
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context) {
        val appContext = context.applicationContext
        ReminderPrefs.saveTime(appContext, null)
        cancelPendingIntentOnly(appContext)
    }

    fun rescheduleIfEnabled(context: Context) {
        val saved = ReminderPrefs.getTime(context) ?: return
        scheduleDailyReminder(context, saved)
    }

    private fun ensureChannelOnly(appContext: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Uyku Hatırlatıcısı",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Zorlandığın saatlerden önce akşam rutini hatırlatmaları."
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun cancelPendingIntentOnly(appContext: Context) {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(buildPendingIntent(appContext))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
    }
}
