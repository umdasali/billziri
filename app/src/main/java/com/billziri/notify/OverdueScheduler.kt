package com.billziri.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/**
 * Daily 9 AM overdue reminder. One inexact alarm at a time; it re-arms itself each time it fires and
 * again after a reboot or app update. (Inexact alarms need no special permission, and a few minutes of
 * drift doesn't matter for a morning nudge.)
 */
object OverdueScheduler {
    private const val PREFS = "billziri_prefs"
    private const val KEY_ENABLED = "overdue_daily"
    private const val HOUR = 9

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) schedule(context) else cancel(context)
    }

    /** Arms the next alarm if the reminder is on; safe to call as often as you like. */
    fun ensureScheduled(context: Context) {
        if (isEnabled(context)) schedule(context)
    }

    fun schedule(context: Context) {
        val at = nextTrigger(ZonedDateTime.now(), HOUR).toInstant().toEpochMilli()
        alarms(context).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context))
    }

    private fun cancel(context: Context) = alarms(context).cancel(pending(context))

    private fun alarms(context: Context) = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, OverdueAlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
