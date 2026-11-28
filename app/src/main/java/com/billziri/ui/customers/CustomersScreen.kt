package com.billziri.ui.customers

import androidx.compose.ui.Alignment
import androidx.compose.material.icons.filled.Person
import com.billziri.ui.components.bounceClick
import com.billziri.ui.components.SearchField
import com.billziri.ui.components.EmptyState
import com.billziri.ui.components.Avatar
import com.billziri.ui.components.screenPadding
import com.billziri.ui.components.appBackground
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.billziri.data.CustomerEntity
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormField
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.HeaderTile
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.panel
import com.billziri.ui.components.StateField
import com.billziri.ui.components.StatePickerDialog
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.billZiri
import com.billziri.util.Gstin
import com.billziri.util.GstStates

private const val NONE = -1L
private const val NEW = 0L

@Composable
fun CustomersScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: CustomersViewModel = viewModel()) {
    // NONE = list, NEW = blank form, otherwise the id being edited.
    var editingId by rememberSaveable { mutableLongStateOf(NONE) }
    val customers by vm.customers.collectAsState()
    BackHandler(enabled = editingId != NONE) { editingId = NONE }

    if (editingId != NONE) {
        val existing = customers.firstOrNull { it.id == editingId }
        CustomerForm(
            initial = existing,
            defaultState = vm.defaultState,
            onSave = { vm.save(it) { editingId = NONE } },
            onDelete = existing?.let { c -> { vm.delete(c.id) { editingId = NONE } } },
            onCancel = { editingId = NONE },
            modifier = modifier,
        )
        return
    }

    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(customers, query) {
        val q = query.trim()
        if (q.isEmpty()) customers
        else customers.filter { listOf(it.name, it.gstin, it.phone, it.email).any { f -> f.contains(q, ignoreCase = true) } }
    }

    Column(
        modifier.fillMaxSize().appBackground()
            .screenPadding(bottom = 0.dp),
    ) {
        ScreenHeader("Customers", onBack, subtitle = "${customers.size} total", brush = com.billziri.ui.theme.GradientPurple, trailing = { HeaderTile(Icons.Default.Add, "Add customer", { editingId = NEW }) })
        Spacer(Modifier.height(16.dp))
        if (customers.isNotEmpty()) {
            SearchField(query, { query = it }, "Search name, GSTIN, phone")
            Spacer(Modifier.height(12.dp))
        }
        if (customers.isEmpty()) {
            EmptyState(Icons.Default.Person, "No customers yet", "Add the people and businesses you bill.", "Add customer", { editingId = NEW }, brush = com.billziri.ui.theme.GradientPurple)
        } else if (shown.isEmpty()) {
            Text("No matches", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.CardGap - 4.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                item {
                    Column(Modifier.fillMaxWidth().panel(androidx.compose.foundation.shape.RoundedCornerShape(com.billziri.ui.theme.Radius.Card))) {
                        shown.forEachIndexed { idx, c ->
                            if (idx > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.billZiri.divider)
                            Box(Modifier.fillMaxWidth().bounceClick { editingId = c.id }.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(c.name)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            fun clean(vararg v: String) = v.map { it.trim() }.filter { s -> s.any { it.isLetterOrDigit() } }.joinToString(" · ")
                            val line1 = clean(GstStates.name(c.stateCode) ?: c.stateCode, c.gstin)
                            val line2 = clean(c.phone)
                            for (line in listOf(line1, line2)) if (line.isNotEmpty()) {
                                Text(line, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                    }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerForm(
    initial: CustomerEntity?,
    defaultState: String,
    onSave: (CustomerEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var phone by rememberSaveable { mutableStateOf(initial?.phone ?: "") }
    var email by rememberSaveable { mutableStateOf(initial?.email ?: "") }
    var gstin by rememberSaveable { mutableStateOf(initial?.gstin ?: "") }
    var address by rememberSaveable { mutableStateOf(initial?.address ?: "") }
    var state by rememberSaveable { mutableStateOf(initial?.stateCode ?: defaultState) }
    var pickingState by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val gstinError = when {
        gstin.isEmpty() -> null
        gstin.length < 15 -> "GSTIN is 15 characters"
        !Gstin.isValid(gstin) -> "Not a valid GSTIN"
        else -> null
    }
    val emailError = if (email.isEmpty() || android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) null else "Invalid email"
    val mismatch = Gstin.isValid(gstin) && gstin.take(2) != state
    val valid = name.isNotBlank() && gstinError == null && emailError == null

    Column(
        modifier.fillMaxSize().appBackground()
            .verticalScroll(rememberScrollState())
            .screenPadding(bottom = 24.dp),
    ) {
        ScreenHeader(if (initial == null) "New Customer" else "Edit Customer", onCancel, brush = com.billziri.ui.theme.GradientPurple)
        Spacer(Modifier.height(20.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(name, { name = it }, "Name *", capitalization = KeyboardCapitalization.Words)
                FormField(gstin, {
                    gstin = it.uppercase().filter(Char::isLetterOrDigit).take(15)
                    if (Gstin.isValid(gstin)) state = gstin.take(2) // a valid GSTIN names the state
                }, "GSTIN (optional)", error = gstinError, capitalization = KeyboardCapitalization.Characters,
                    help = "Leave empty for customers without GST registration")
                StateField(state, { pickingState = true }, warning = if (mismatch) "Differs from the state in the GSTIN" else null)
                FormField(address, { address = it }, "Address", singleLine = false, capitalization = KeyboardCapitalization.Sentences)
                FormField(phone, { phone = it.take(15) }, "Phone", keyboard = KeyboardType.Phone)
                FormField(email, { email = it.trim() }, "Email", error = emailError, keyboard = KeyboardType.Email)
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) {
            SubtleButton("Cancel", onCancel, Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.CardGap))
            GradientButton("Save", {
                onSave(CustomerEntity(initial?.id ?: 0, name.trim(), email.trim(), phone.trim(), gstin, address.trim(), state))
            }, Modifier.weight(1f), enabled = valid)
        }
        if (onDelete != null) TextButton({ confirmDelete = true }, Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally).padding(top = 8.dp)) {
            Text("Delete customer", color = MaterialTheme.colorScheme.error)
        }
    }

    if (pickingState) StatePickerDialog(state, { pickingState = false }, { state = it; pickingState = false })
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${initial?.name}?") },
        text = { Text("Invoices already issued keep their own copy of this customer's details.") },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
}
