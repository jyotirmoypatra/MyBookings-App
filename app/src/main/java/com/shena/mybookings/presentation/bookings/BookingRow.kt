package com.shena.mybookings.presentation.bookings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shena.mybookings.data.model.BookingWithFinancials
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.StatusChip
import com.shena.mybookings.util.formatDate
import com.shena.mybookings.util.formatTime
import com.shena.mybookings.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingRow(bf: BookingWithFinancials, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val b = bf.booking
    val currency = LocalCurrencyCode.current
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(b.customerName.ifBlank { "Customer" }, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text(
                        b.serviceLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("${formatDate(b.bookingDate)} • ${formatTime(b.bookingTimeMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusChip(b.status)
            }
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AmountCol("Total", formatMoney(b.totalPrice, currency), Modifier.weight(1f))
                AmountCol("Paid", formatMoney(bf.netReceived, currency), Modifier.weight(1f))
                AmountCol(
                    "Pending",
                    formatMoney(bf.pending, currency),
                    Modifier.weight(1f),
                    highlight = bf.pending > 0 && b.status != com.shena.mybookings.data.model.BookingStatus.CANCELLED,
                )
            }
        }
    }
}

@Composable
private fun AmountCol(label: String, value: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}
