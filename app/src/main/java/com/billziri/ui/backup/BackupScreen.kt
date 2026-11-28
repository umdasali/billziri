package com.billziri.ui.backup

import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import com.billziri.ui.components.IconTile
import com.billziri.ui.components.screenPadding
import com.billziri.ui.components.appBackground
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.net.Uri
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormField
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.billZiri
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val MIN_PASSWORD = 8
private val StampFmt = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a")

@Composable
fun BackupScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: BackupViewModel = viewModel()) {
    var askNewPassword by remember { mutableStateOf(false) }
    var createPassword by remember { mutableStateOf<CharArray?>(null) }
    var restoreSource by remember { mutableStateOf<Uri?>(null) }
    val busy = vm.busy
    BackHandler(enabled = busy != null) { /* ignore back while encrypting or restoring */ }

    // Step 2 of a backup: the user chose where to save it.
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pw = createPassword
        createPassword = null
        if (uri != null && pw != null) vm.createBackup(uri, pw) else pw?.fill('\u0000')
    }
    // Step 1 of a restore: the user chose a file.
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoreSource = uri }

    Column(
        modifier.fillMaxSize().appBackground()
            .verticalScroll(rememberScrollState())
            .screenPadding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.CardGap),
    ) {
        ScreenHeader("Backup & Restore", onBack, subtitle = "Keep your data safe", brush = com.billziri.ui.theme.GradientGreen)
        Spacer(Modifier.height(16.dp))

        SoftCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    IconTile(androidx.compose.material.icons.Icons.Default.Lock, com.billziri.ui.theme.SuccessFg, com.billziri.ui.theme.SuccessTile)
                    Spacer(Modifier.width(12.dp))
                    Text("Back up your data", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    "Saves your invoices, customers, items, business profile, logo and signature into one file, " +
                        "encrypted with a password you choose. Keep the file somewhere safe, such as Google Drive or a USB drive.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.billZiri.textSecondary,
                )
                Text(
                    vm.lastBackupMs?.let { "Last backup: ${Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(StampFmt)}" }
                        ?: "You have not made a backup yet.",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted,
                )
                GradientButton("Create backup", { askNewPassword = true }, Modifier.fillMaxWidth(), enabled = busy == null)
            }
        }

        SoftCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    IconTile(androidx.compose.material.icons.Icons.Default.Refresh, com.billziri.ui.theme.InfoFg, com.billziri.ui.theme.InfoTile)
                    Spacer(Modifier.width(12.dp))
                    Text("Restore from a backup", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    "Pick a BillZiri backup file and enter its password. You will see what it contains before anything is replaced. " +
                        "Restoring replaces everything currently in the app.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.billZiri.textSecondary,
                )
                SubtleButton("Choose backup file", { if (busy == null) openLauncher.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
            }
        }

        if (busy != null) {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.padding(end = 12.dp), strokeWidth = 2.dp)
                Text(busy, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
            }
        }
        vm.message?.let {
            Text(
                it.text, style = MaterialTheme.typography.labelLarge,
                color = if (it.isError) MaterialTheme.colorScheme.error else com.billziri.ui.theme.SuccessFg,
            )
        }
        Text(
            "There is no way to recover a backup if you forget its password.",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted,
        )
    }

    if (askNewPassword) NewPasswordDialog(
        onDismiss = { askNewPassword = false },
        onConfirm = { pw ->
            askNewPassword = false
            createPassword = pw
            saveLauncher.launch("billziri-backup-${LocalDate.now()}.bzbak")
        },
    )
    restoreSource?.let { source ->
        EnterPasswordDialog(
            onDismiss = { restoreSource = null },
            onConfirm = { pw -> restoreSource = null; vm.prepareRestore(source, pw) },
        )
    }
    vm.pending?.let { prepared ->
        AlertDialog(
            onDismissRequest = { vm.cancelRestore() },
            title = { Text("Replace your data?") },
            text = {
                val i = prepared.info
                Text(
                    "This backup was made on ${Instant.ofEpochMilli(i.createdAtEpochMs).atZone(ZoneId.systemDefault()).format(StampFmt)} " +
                        "and contains ${i.invoices} invoice${if (i.invoices == 1) "" else "s"} and " +
                        "${i.customers} customer${if (i.customers == 1) "" else "s"}.\n\n" +
                        "Restoring replaces everything currently in the app, and cannot be undone. The app will restart.",
                )
            },
            confirmButton = { TextButton({ vm.confirmRestore() }) { Text("Restore", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ vm.cancelRestore() }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NewPasswordDialog(onDismiss: () -> Unit, onConfirm: (CharArray) -> Unit) {
    var pw by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val tooShort = pw.isNotEmpty() && pw.length < MIN_PASSWORD
    val mismatch = again.isNotEmpty() && again != pw
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a password") },
        text = {
            FormColumn {
                Text("You will need it to restore. It cannot be reset.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                FormField(pw, { pw = it }, "Password", isError = tooShort, help = "At least $MIN_PASSWORD characters", password = true)
                FormField(
                    again, { again = it }, "Repeat password", error = if (mismatch) "Passwords do not match" else null, password = true,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                )
            }
        },
        confirmButton = {
            TextButton({ onConfirm(pw.toCharArray()) }, enabled = pw.length >= MIN_PASSWORD && pw == again) { Text("Continue") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun EnterPasswordDialog(onDismiss: () -> Unit, onConfirm: (CharArray) -> Unit) {
    var pw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Backup password") },
        text = {
            FormField(pw, { pw = it }, "Password", password = true, imeAction = androidx.compose.ui.text.input.ImeAction.Done)
        },
        confirmButton = { TextButton({ onConfirm(pw.toCharArray()) }, enabled = pw.isNotEmpty()) { Text("Open") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
