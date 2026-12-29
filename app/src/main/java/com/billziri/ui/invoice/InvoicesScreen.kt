package com.billziri.ui.invoice

import androidx.compose.material.icons.automirrored.filled.List
import com.billziri.ui.components.SearchField
import com.billziri.ui.components.EmptyState
import com.billziri.ui.components.screenPadding
import com.billziri.ui.components.appBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import com.billziri.data.InvoiceEntity
import com.billziri.ui.components.HeaderTile
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatPaise
import java.time.LocalDate

@Composable
fun InvoicesScreen(
    invoices: List<InvoiceEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    filter: InvoiceFilter,
    onFilterChange: (InvoiceFilter) -> Unit,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val counts = remember(invoices, today) { filterCounts(invoices, today) }
    val shown = remember(invoices, query, filter, today) { filterInvoices(invoices, query, filter, today) }

    Column(
        modifier.fillMaxSize().appBackground()
            .screenPadding(bottom = 0.dp),
    ) {
        ScreenHeader("Invoices", onBack, subtitle = "${invoices.size} total", trailing = { HeaderTile(Icons.Default.Add, "New invoice", onCreate) })
        Spacer(Modifier.height(16.dp))

        if (invoices.isEmpty()) {
            EmptyState(Icons.AutoMirrored.Filled.List, "No invoices yet", "Invoices you create will show up here.", "Create invoice", onCreate)
            return@Column
        }

        SearchField(query, onQueryChange, "Search number, customer, amount")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InvoiceFilter.entries.forEach { f ->
                FilterChip(
                    selected = f == filter,
                    onClick = { onFilterChange(f) },
                    label = { Text("${f.label} ${counts[f] ?: 0}", maxLines = 1, softWrap = false) },
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        if (shown.isEmpty() && filter == InvoiceFilter.Late && query.isBlank()) {
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxWidth().padding(top = 48.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            ) {
                com.billziri.ui.components.IconTile(
                    Icons.Default.Check, com.billziri.ui.theme.SuccessFg, com.billziri.ui.theme.SuccessTile,
                    Modifier.size(72.dp).clip(androidx.compose.foundation.shape.CircleShape),
                )
                Spacer(Modifier.height(16.dp))
                Text("Nothing overdue", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(6.dp))
                Text("Every invoice is paid or still within its due date.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.billZiri.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else if (shown.isEmpty()) {
            Text(
                if (query.isBlank()) "No ${filter.label.lowercase()} invoices." else "No invoices match \"${query.trim()}\".",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary,
            )
        } else {
            Text(
                "${shown.size} invoice${if (shown.size == 1) "" else "s"} · ${formatPaise(shown.sumOf { it.grandTotalPaise })}",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Spacing.CardGap - 4.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item { InvoiceGroup(shown, today, onOpen) }
            }
        }
    }
}
