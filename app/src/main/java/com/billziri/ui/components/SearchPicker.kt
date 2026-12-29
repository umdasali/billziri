package com.billziri.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.billziri.ui.theme.InfoTile
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.billZiri

/** One row in a [SearchPickerDialog]: a [badge] tile on the left, [title] and [subtitle], and a [trailing] note (a price, say). */
data class PickerItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val badge: String? = null,
    val trailing: String? = null,
)

/**
 * A list to choose one thing from, with a search box on top. Used for states and for saved items so both
 * look and behave the same. Search matches the title, subtitle and badge, ignoring case.
 */
@Composable
fun SearchPickerDialog(
    title: String,
    searchHint: String,
    items: List<PickerItem>,
    onDismiss: () -> Unit,
    onPick: (PickerItem) -> Unit,
    selectedId: String? = null,
    emptyText: String = "Nothing matches your search",
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(items, query) {
        val q = query.trim()
        if (q.isEmpty()) items else items.filter {
            it.title.contains(q, true) || it.subtitle?.contains(q, true) == true || it.badge?.contains(q, true) == true
        }
    }
    val focus = remember { FocusRequester() }
    // Long lists (states) are searched far more often than scrolled, so the keyboard opens at once; short ones don't need it.
    LaunchedEffect(Unit) { if (items.size > 8) runCatching { focus.requestFocus() } }

    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(Radius.Card),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.padding(top = 8.dp).heightIn(max = 640.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    IconButton(onDismiss) { Icon(Icons.Default.Close, "Close", tint = MaterialTheme.billZiri.textMuted) }
                }
                OutlinedTextField(
                    query, { query = it },
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
                    placeholder = { Text(searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.billZiri.textMuted) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Default.Close, "Clear search", tint = MaterialTheme.billZiri.textMuted) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = RoundedCornerShape(Radius.Control),
                    colors = fieldColors(),
                )
                Text(
                    if (shown.size == items.size) "${items.size} ${if (items.size == 1) "option" else "options"}" else "${shown.size} of ${items.size}",
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted,
                )
                HorizontalDivider(color = MaterialTheme.billZiri.fieldBorder)
                if (shown.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.billZiri.textSecondary)
                    }
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp).weight(1f, fill = false)) {
                        items(shown, key = { it.id }) { item ->
                            val on = item.id == selectedId
                            Row(
                                Modifier.fillMaxWidth().background(if (on) InfoTile else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable { onPick(item) }.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                item.badge?.let {
                                    Box(
                                        Modifier.widthIn(min = 40.dp).size(width = 40.dp, height = 36.dp)
                                            .background(InfoTile, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.accentText) }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    item.subtitle?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.billZiri.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                item.trailing?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                                if (on) Icon(Icons.Default.Check, "Selected", tint = MaterialTheme.billZiri.accentText)
                            }
                            HorizontalDivider(Modifier.padding(start = 20.dp), color = MaterialTheme.billZiri.fieldBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}
