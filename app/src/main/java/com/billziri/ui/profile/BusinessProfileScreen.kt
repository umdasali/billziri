package com.billziri.ui.profile

import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.screenPadding
import com.billziri.ui.components.appBackground
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormField
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.StateField
import com.billziri.ui.components.StatePickerDialog
import com.billziri.ui.components.SectionLabel
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.billZiri
import com.billziri.util.GstStates
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun BusinessProfileScreen(
    onBack: () -> Unit,
    onUpgrade: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    vm: ProfileViewModel = viewModel(),
) {
    var pickingState by remember { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .appBackground()
            .verticalScroll(rememberScrollState())
            .screenPadding(bottom = 24.dp),
    ) {
        ScreenHeader("Business Profile", onBack)
        Spacer(Modifier.height(20.dp))

        SectionLabel("Business")
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(vm.name, { vm.name = it }, "Business name *", isError = vm.loaded && vm.name.isBlank(),
                    capitalization = KeyboardCapitalization.Words)
                FormField(vm.gstin, vm::onGstinChange, "GSTIN (optional)", error = vm.gstinError,
                    capitalization = KeyboardCapitalization.Characters, help = "Leave empty if unregistered")
                StateField(
                    vm.stateCode, { pickingState = true },
                    warning = if (vm.stateMismatch) "Differs from the state in your GSTIN" else null,
                )
                FormField(vm.address, { vm.address = it }, "Address", singleLine = false, capitalization = KeyboardCapitalization.Sentences)
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Contact")
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(vm.email, { vm.email = it }, "Email", error = vm.emailError, keyboard = KeyboardType.Email)
                FormField(vm.phone, { vm.phone = it.take(15) }, "Phone", keyboard = KeyboardType.Phone)
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Payment details")
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(vm.bankDetails, { vm.bankDetails = it }, "Bank details", singleLine = false,
                    help = "Account name, number, IFSC, bank and branch")
                FormField(vm.upiId, { vm.upiId = it.trim() }, "UPI ID", error = vm.upiError, keyboard = KeyboardType.Email)
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Invoice defaults")
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(vm.defaultNotes, { vm.defaultNotes = it }, "Default notes", singleLine = false,
                    help = "e.g. Thank you for your business", capitalization = KeyboardCapitalization.Sentences)
                FormField(vm.defaultTerms, { vm.defaultTerms = it }, "Default terms & conditions", singleLine = false,
                    help = "Prefilled on every new invoice; you can change them per invoice", capitalization = KeyboardCapitalization.Sentences)
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Branding")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.CardGap)) {
            ImageCard("Logo", vm.logoPath, Modifier.weight(1f),
                onPicked = { vm.setImage(ImageKind.Logo, it) }, onClear = { vm.clearImage(ImageKind.Logo) })
            ImageCard("Signature", vm.signaturePath, Modifier.weight(1f),
                onPicked = { vm.setImage(ImageKind.Signature, it) }, onClear = { vm.clearImage(ImageKind.Signature) })
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Appearance")
        AppearanceCard()

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Security")
        AppLockCard(onUpgrade)

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Notifications")
        OverdueNotificationCard()

        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) {
            SubtleButton("Cancel", onBack, Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.CardGap))
            GradientButton(if (vm.saving) "Saving…" else "Save", { vm.save(onBack) }, Modifier.weight(1f), enabled = vm.canSave)
        }
    }

    if (pickingState) StatePickerDialog(
        selected = vm.stateCode,
        onDismiss = { pickingState = false },
        onPick = { vm.stateCode = it; pickingState = false },
    )
}

@Composable
private fun ImageCard(label: String, path: String?, modifier: Modifier, onPicked: (android.net.Uri) -> Unit, onClear: () -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onPicked) }
    // Re-decode when the path or file changes (same path is reused when a new image replaces the old one).
    val bitmap = remember(path, path?.let { File(it).lastModified() }) {
        path?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() }
    }
    SoftCard(modifier, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(Radius.Control))
                    .background(MaterialTheme.billZiri.subtle)
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) Image(bitmap, "$label preview", Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
                else Icon(Icons.Default.Add, "Add $label", tint = BrandBlue)
            }
            if (bitmap != null) {
                TextButton(onClear) {
                    Icon(Icons.Default.Delete, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Remove")
                }
            }
        }
    }
}

/** Turns the daily 9 AM overdue summary on or off; applies at once, independent of Save. */
@Composable
private fun OverdueNotificationCard() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var enabled by remember { mutableStateOf(com.billziri.notify.OverdueScheduler.isEnabled(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            com.billziri.notify.OverdueScheduler.setEnabled(context, true); enabled = true
        } else {
            android.widget.Toast.makeText(context, "Allow notifications for BillZiri in system settings to get reminders", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    fun turnOn() {
        val needsAsk = android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (needsAsk) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        else { com.billziri.notify.OverdueScheduler.setEnabled(context, true); enabled = true }
    }
    SoftCard(Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily overdue reminder", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "At 9 AM, a summary of invoices past their due date. Nothing is shown when none are overdue.",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                androidx.compose.material3.Switch(enabled, { if (it) turnOn() else { com.billziri.notify.OverdueScheduler.setEnabled(context, false); enabled = false } })
            }
            TextButton({
                scope.launch {
                    val overdue = withContext(kotlinx.coroutines.Dispatchers.IO) { com.billziri.notify.OverdueNotifier.loadOverdue(context) }
                    com.billziri.notify.OverdueNotifier.postTest(context, overdue)
                }
            }) { Text("Send a test notification") }
        }
    }
}

/** Light, dark, or follow the phone. Applies instantly and is remembered. */
@Composable
private fun AppearanceCard() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val current = com.billziri.ui.theme.ThemeSettings.mode
    SoftCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Theme", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.billziri.ui.theme.ThemeMode.entries.forEach { m ->
                    com.billziri.ui.components.AppFilterChip(m == current, { com.billziri.ui.theme.ThemeSettings.set(context, m) }, m.label)
                }
            }
            Text(
                if (current == com.billziri.ui.theme.ThemeMode.SYSTEM) "Matches your phone's light or dark setting." else "Always ${current.label.lowercase()}, whatever your phone is set to.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary,
            )
        }
    }
}

/** Turns the app lock on or off. Either way the phone's screen lock is asked for first, so nobody else can change it. */
@Composable
private fun AppLockCard(onUpgrade: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val enabled = com.billziri.security.AppLock.enabled
    var wantOn by remember { mutableStateOf(true) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        com.billziri.security.AppLock.authenticating = false
        if (result.resultCode == android.app.Activity.RESULT_OK) com.billziri.security.AppLock.setEnabled(context, wantOn)
    }
    fun change(on: Boolean) {
        if (on && !com.billziri.billing.Entitlements.allowsPro) { onUpgrade("App lock is part of BillZiri Pro"); return }
        if (on && !com.billziri.security.AppLock.isDeviceSecure(context)) {
            android.widget.Toast.makeText(context, "Set a screen lock (PIN, pattern or fingerprint) in your phone's settings first", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val intent = com.billziri.security.AppLock.authIntent(context, if (on) "Turn on app lock" else "Turn off app lock") ?: return
        wantOn = on
        com.billziri.security.AppLock.authenticating = true
        launcher.launch(intent)
    }
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Lock BillZiri", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "Ask for your phone's PIN, pattern or fingerprint when the app opens, or after it has been away for a while.",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            androidx.compose.material3.Switch(enabled, { change(it) })
        }
    }
}
