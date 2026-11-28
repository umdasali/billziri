package com.billziri.ui.backup

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billziri.backup.BackupManager
import com.billziri.backup.PreparedRestore
import kotlinx.coroutines.launch
import java.io.IOException

data class StatusMessage(val text: String, val isError: Boolean)

class BackupViewModel(private val app: Application) : AndroidViewModel(app) {
    /** Non-null while work is in progress; the text says what is happening. */
    var busy by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<StatusMessage?>(null)
    var lastBackupMs by mutableStateOf(BackupManager.lastBackupMs(app))
        private set
    /** A decrypted, validated backup waiting for the user to confirm the restore. */
    var pending by mutableStateOf<PreparedRestore?>(null)
        private set

    fun createBackup(target: Uri, password: CharArray) {
        busy = "Encrypting backup…"; message = null
        viewModelScope.launch {
            try {
                val info = BackupManager.createBackup(app, target, password)
                lastBackupMs = info.createdAtEpochMs
                message = StatusMessage("Backup saved: ${plural(info.invoices, "invoice")}, ${plural(info.customers, "customer")}.", false)
            } catch (e: Exception) {
                message = StatusMessage(describe(e, "Could not create the backup"), true)
            } finally {
                busy = null
            }
        }
    }

    fun prepareRestore(source: Uri, password: CharArray) {
        busy = "Decrypting and checking backup…"; message = null
        viewModelScope.launch {
            try {
                pending = BackupManager.prepareRestore(app, source, password)
            } catch (e: Exception) {
                message = StatusMessage(describe(e, "Could not read the backup"), true)
            } finally {
                busy = null
            }
        }
    }

    fun cancelRestore() {
        pending?.let(BackupManager::discard)
        pending = null
    }

    fun confirmRestore() {
        val prepared = pending ?: return
        busy = "Restoring…"
        viewModelScope.launch {
            try {
                BackupManager.applyRestore(app, prepared)
                pending = null
                restartApp()
            } catch (e: Exception) {
                pending = null
                busy = null
                message = StatusMessage(describe(e, "Restore failed. Your existing data was not changed unless the app restarts."), true)
            }
        }
    }

    /** View models still hold the old database, so the cleanest way to a consistent state is a fresh process. */
    private fun restartApp() {
        val intent = app.packageManager.getLaunchIntentForPackage(app.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        app.startActivity(intent)
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    private fun plural(n: Int, word: String) = "$n $word${if (n == 1) "" else "s"}"

    private fun describe(e: Exception, fallback: String): String =
        if (e is IOException && !e.message.isNullOrBlank()) e.message!! else "$fallback (${e.javaClass.simpleName})"
}
