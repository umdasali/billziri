package com.billziri.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import com.billziri.ui.theme.InfoTile
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.billZiri
import com.billziri.util.GstStates

/** Fields in a form: one column, one gap. Use inside a card or a dialog so every form is spaced the same. */
@Composable
fun FormColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.FieldGap), content = content)
}

/** Two or more fields side by side, equal height and gap. Give each field `Modifier.weight(1f)`. */
@Composable
fun FormRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.FieldGap), verticalAlignment = Alignment.Top, content = content)
}

/**
 * The one text input for the whole app. Fixed 56dp tall (taller only when [singleLine] is false), full width
 * unless given a weight, rounded like every control, with a one-line label, optional ₹ / % affixes, and
 * a single helper-or-error line underneath. Dialogs, forms and settings all use this, so they match.
 */
@Composable
fun FormField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    isError: Boolean = error != null,
    help: String? = null,
    singleLine: Boolean = true,
    keyboard: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    prefix: String? = null,
    suffix: String? = null,
    password: Boolean = false,
    enabled: Boolean = true,
    minLines: Int = 3,
    imeAction: ImeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
) {
    OutlinedTextField(
        value, onChange,
        modifier.then(if (singleLine) Modifier.heightIn(min = Spacing.FieldHeight) else Modifier).fillMaxWidth(),
        enabled = enabled,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        prefix = prefix?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        singleLine = singleLine, minLines = if (singleLine) 1 else minLines,
        isError = isError,
        supportingText = (error ?: help)?.let { { Text(it) } },
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else keyboard,
            capitalization = capitalization, imeAction = imeAction,
        ),
        shape = RoundedCornerShape(Radius.Control),
        colors = fieldColors(),
    )
}

/**
 * A field that opens a picker when tapped (a state list, a calendar). It looks exactly like a text field,
 * with an icon on the right, so pickers and typed fields sit together without looking different.
 */
@Composable
fun PickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.ArrowDropDown,
    warning: String? = null,
) {
    Box(modifier.clickable(onClick = onClick)) {
        OutlinedTextField(
            value = value,
            onValueChange = {}, readOnly = true, enabled = false, label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            textStyle = MaterialTheme.typography.bodyLarge,
            singleLine = true,
            trailingIcon = { Icon(icon, null, tint = MaterialTheme.billZiri.textMuted) },
            modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.FieldHeight),
            isError = warning != null,
            supportingText = warning?.let { { Text(it) } },
            shape = RoundedCornerShape(Radius.Control),
            colors = OutlinedTextFieldDefaults.colors(
                disabledContainerColor = MaterialTheme.billZiri.card,
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.billZiri.fieldBorder,
                disabledLabelColor = MaterialTheme.billZiri.textSecondary,
                disabledTrailingIconColor = MaterialTheme.billZiri.textMuted,
                disabledSupportingTextColor = MaterialTheme.colorScheme.error,
            ),
        )
    }
}

/** "27 · Maharashtra"; opens [StatePickerDialog] when tapped. */
@Composable
fun StateField(stateCode: String, onClick: () -> Unit, warning: String? = null, modifier: Modifier = Modifier) {
    PickerField("State", GstStates.name(stateCode)?.let { "$stateCode · $it" } ?: stateCode, onClick, modifier.fillMaxWidth(), warning = warning)
}

/** A two-or-three way switch the same height as a field (₹ / %, for instance). */
@Composable
fun SegmentedToggle(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Radius.Control)
    Row(
        modifier.height(Spacing.FieldHeight).clip(shape).background(MaterialTheme.billZiri.card)
            .border(1.dp, MaterialTheme.billZiri.fieldBorder, shape),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.widthIn(min = 52.dp).fillMaxHeight()
                    .background(if (on) InfoTile else Color.Transparent)
                    .clickable { onSelect(i) }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, style = MaterialTheme.typography.titleSmall,
                    color = if (on) MaterialTheme.billZiri.accentText else MaterialTheme.billZiri.textSecondary,
                )
            }
        }
    }
}

@Composable
fun StatePickerDialog(selected: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select state") },
        text = {
            LazyColumn(Modifier.height(360.dp)) {
                items(GstStates.all) { (code, name) ->
                    Text(
                        "$code · $name",
                        Modifier.fillMaxWidth().clickable { onPick(code) }.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (code == selected) BrandBlue else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onDismiss) { Text("Close") } },
    )
}
