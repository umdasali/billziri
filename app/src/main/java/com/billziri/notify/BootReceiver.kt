package com.billziri.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Alarms are lost on reboot and app update, so re-arm the daily reminder. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        OverdueScheduler.ensureScheduled(context)
    }
}
