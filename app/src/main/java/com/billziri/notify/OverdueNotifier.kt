package com.billziri.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.billziri.MainActivity
import com.billziri.R
import com.billziri.data.AppDatabase
import com.billziri.data.InvoiceEntity
import java.time.LocalDate

object OverdueNotifier {
    private const val CHANNEL = "overdue"
    private const val ID = 1001

    /** Invoices unpaid and past their due date as of today. */
    suspend fun loadOverdue(context: Context): List<InvoiceEntity> =
        AppDatabase.get(context).invoices().openOverdue(LocalDate.now().toEpochDay())

    /** Shows the daily summary; nothing at all when there is nothing overdue. */
    fun post(context: Context, overdue: List<InvoiceEntity>) {
        val summary = overdueSummary(overdue) ?: return
        show(context, summary)
    }

    /** For the "send a test" button: always shows something so the person can see it works. */
    fun postTest(context: Context, overdue: List<InvoiceEntity>) {
        show(context, overdueSummary(overdue) ?: OverdueSummary("No overdue invoices", "You're all caught up. You'll only hear from BillZiri when something is overdue."))
    }

    private fun show(context: Context, summary: OverdueSummary) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
            NotificationChannel(CHANNEL, "Overdue invoices", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A daily summary of invoices past their due date"
            },
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_OVERDUE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(summary.title)
            .setContentText(summary.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary.text))
            .setColor(0xFF3B7CF5.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // areNotificationsEnabled() above covers the Android 13 permission
        manager.notify(ID, notification)
    }
}
