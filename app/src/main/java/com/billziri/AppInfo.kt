package com.billziri

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** App-wide contact and store details used by the drawer's Write Us and Rate Us. */
object AppInfo {
    const val SUPPORT_EMAIL = "ziriverse@gmail.com"

    fun writeToUs(context: Context) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, "BillZiri feedback")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No email app found. Write to $SUPPORT_EMAIL", Toast.LENGTH_LONG).show()
        }
    }

    fun rateUs(context: Context) {
        val pkg = context.packageName
        fun view(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(view("market://details?id=$pkg"))
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(view("https://play.google.com/store/apps/details?id=$pkg"))
            } catch (e2: ActivityNotFoundException) {
                Toast.makeText(context, "Couldn't open the Play Store", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
