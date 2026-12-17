package com.shena.mybookings.presentation.earnings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.TransactionType
import com.shena.mybookings.presentation.components.BarChart
import com.shena.mybookings.presentation.components.DateField
import com.shena.mybookings.presentation.components.InfoRow
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.SectionCard
import com.shena.mybookings.presentation.components.SectionHeader
import com.shena.mybookings.ui.theme.Success
import com.shena.mybookings.util.formatDate
import com.shena.mybookings.util.formatMoney

@Composable
fun EarningsScreen(vm: EarningsViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val sel by vm.selection.collectAsStateWithLifecycle()
    val currency = LocalCurrencyCode.current

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 16.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EarningsPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = sel.period == p,
                        onClick = { vm.setPeriod(p) },
                        label = { Text(p.label) },
                    )
                }
            }
        }
        if (sel.period == EarningsPeriod.CUSTOM) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        DateField("From", sel.customStart, { vm.setCustomRange(it, sel.customEnd) })
                    }
                    Column(Modifier.weight(1f)) {
                        DateField("To", sel.customEnd, { vm.setCustomRange(sel.customStart, it) })
                    }
                }
            }
        }

        item {
            SectionCard {
                Text(state.rangeLabel, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMoney(state.collections, currency), style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold, color = Success)
                Text("Net collections", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                InfoRow("Total received", formatMoney(state.received, currency))
                InfoRow("Advance payments", formatMoney(state.advances, currency))
                InfoRow("Additional payments", formatMoney(state.additional, currency))
                InfoRow("Refunds", "- ${formatMoney(state.refunds, currency)}")
                InfoRow("Pending payments", formatMoney(state.pendingPayments, currency), emphasize = true)
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallStatCard("Today", formatMoney(state.todaysEarnings, currency), Modifier.weight(1f))
                SmallStatCard("This month", formatMoney(state.thisMonthEarnings, currency), Modifier.weight(1f))
            }
        }

        item {
            SectionCard {
                SectionHeader("Daily earnings (last 7 days)")
                Spacer(Modifier.height(12.dp))
                if (state.dailyChart.all { it.value == 0f }) {
                    Text("No earnings recorded in this period.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    BarChart(entries = state.dailyChart)
                }
            }
        }
        item {
            SectionCard {
                SectionHeader("Monthly earnings (last 6 months)")
                Spacer(Modifier.height(12.dp))
                if (state.monthlyChart.all { it.value == 0f }) {
                    Text("No earnings recorded yet.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    BarChart(entries = state.monthlyChart, barColor = MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        item { SectionHeader("Transaction statement") }
        if (state.statement.isEmpty()) {
            item {
                Text("No transactions in this period.", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
            }
        } else {
            items(state.statement, key = { it.id }) { txn -> StatementRow(txn, currency) }
        }
    }
}

@Composable
private fun SmallStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatementRow(txn: Transaction, currency: String) {
    val isRefund = txn.type == TransactionType.REFUND
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(txn.customerName.ifBlank { "—" }, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold)
                Text("${txn.type.label} • ${txn.paymentMethod.label}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatDate(txn.transactionDate), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                (if (isRefund) "- " else "+ ") + formatMoney(txn.amount, currency),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = if (isRefund) MaterialTheme.colorScheme.error else Success,
            )
        }
    }
}
