package com.billziri.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Fires at 9 AM: posts the overdue summary (if any), then arms tomorrow's alarm. */
class OverdueAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (OverdueScheduler.isEnabled(context)) OverdueNotifier.post(context, OverdueNotifier.loadOverdue(context))
            } finally {
                OverdueScheduler.ensureScheduled(context)
                result.finish()
            }
        }
    }
}
