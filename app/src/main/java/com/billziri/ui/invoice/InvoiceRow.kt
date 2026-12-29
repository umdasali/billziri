package com.billziri.ui.invoice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.billziri.data.InvoiceEntity
import com.billziri.ui.components.Avatar
import com.billziri.ui.components.panel
import com.billziri.ui.theme.Radius
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import com.billziri.ui.components.bounceClick
import com.billziri.ui.dashboard.InvoiceStatusPill
import com.billziri.ui.theme.InfoFg
import com.billziri.ui.theme.InfoTile
import com.billziri.ui.theme.PurpleFg
import com.billziri.ui.theme.PurpleTile
import com.billziri.ui.theme.SuccessFg
import com.billziri.ui.theme.SuccessTile
import com.billziri.ui.theme.WarningFg
import com.billziri.ui.theme.WarningTile
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatPaise
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DueFmt = DateTimeFormatter.ofPattern("d MMM")

/** One invoice line: avatar, customer, number and due date, amount and status. No card of its own. */
@Composable
fun InvoiceRow(invoice: InvoiceEntity, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().bounceClick(onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(invoice.customerName, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(invoice.customerName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text("${invoice.number} · Due ${invoice.dueDate.format(DueFmt)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(formatPaise(invoice.grandTotalPaise), style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            InvoiceStatusPill(invoice, today)
        }
    }
}

/** Invoices grouped in ONE card with hairline dividers, which reads far cleaner than a stack of separate cards. */
@Composable
fun InvoiceGroup(invoices: List<InvoiceEntity>, today: LocalDate, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().panel(RoundedCornerShape(Radius.Card))) {
        invoices.forEachIndexed { i, inv ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 68.dp), thickness = 1.dp, color = MaterialTheme.billZiri.divider)
            InvoiceRow(inv, today, onClick = { onOpen(inv.id) })
        }
    }
}
