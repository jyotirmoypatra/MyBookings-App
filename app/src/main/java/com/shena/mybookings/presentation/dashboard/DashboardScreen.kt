package com.shena.mybookings.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.TransactionType
import com.shena.mybookings.presentation.bookings.BookingRow
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.SectionCard
import com.shena.mybookings.presentation.components.SectionHeader
import com.shena.mybookings.presentation.components.StatCard
import com.shena.mybookings.ui.theme.Rose
import com.shena.mybookings.ui.theme.StatusCompleted
import com.shena.mybookings.ui.theme.StatusConfirmed
import com.shena.mybookings.ui.theme.StatusPending
import com.shena.mybookings.ui.theme.Success
import com.shena.mybookings.util.formatDate
import com.shena.mybookings.util.formatMoney
import com.shena.mybookings.util.formatTime

@Composable
fun DashboardScreen(
    onAddBooking: () -> Unit,
    onViewCalendar: () -> Unit,
    onViewEarnings: () -> Unit,
    onOpenBooking: (String) -> Unit,
    onCompleteProfile: () -> Unit,
    vm: DashboardViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val currency = LocalCurrencyCode.current

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Show the reminder only until the business profile is set up — either the setup flag is
        // set, or a business name has been entered.
        if (s.profile != null && !s.profile!!.isSetupCompleted && !s.profile!!.hasBusinessProfile) {
            item { SetupReminderBanner(onCompleteProfile) }
        }

        item {
            Text(
                "Welcome back${s.profile?.artistName?.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Stats grid (2 columns)
        val stats = listOf(
            Stat("Today's Bookings", s.todayCount.toString(), Icons.Default.Today, Rose),
            Stat("Upcoming", s.upcomingCount.toString(), Icons.Default.EventAvailable, StatusConfirmed),
            Stat("Pending", s.pendingCount.toString(), Icons.Default.HourglassEmpty, StatusPending),
            Stat("Confirmed", s.confirmedCount.toString(), Icons.Default.CheckCircle, StatusConfirmed),
            Stat("Completed", s.completedCount.toString(), Icons.Default.PendingActions, StatusCompleted),
            Stat("Total Earnings", formatMoney(s.totalEarnings, currency), Icons.Default.TrendingUp, Success),
            Stat("Pending Payments", formatMoney(s.pendingPayments, currency), Icons.Default.AccountBalanceWallet, StatusPending),
        )
        items2(stats) { a, b ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(a.label, a.value, a.icon, a.accent, Modifier.weight(1f))
                if (b != null) StatCard(b.label, b.value, b.icon, b.accent, Modifier.weight(1f))
                else Spacer(Modifier.weight(1f))
            }
        }

        item {
            SectionCard {
                SectionHeader("Quick actions")
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction("New Booking", Icons.AutoMirrored.Filled.ListAlt, onAddBooking, Modifier.weight(1f))
                    QuickAction("Calendar", Icons.Default.CalendarMonth, onViewCalendar, Modifier.weight(1f))
                    QuickAction("Earnings", Icons.Default.Payments, onViewEarnings, Modifier.weight(1f))
                }
            }
        }

        if (s.upcomingAppointments.isNotEmpty()) {
            item { SectionHeader("Upcoming appointments") }
            items(s.upcomingAppointments, key = { "up_${it.booking.id}" }) { bf ->
                BookingRow(bf = bf, onClick = { onOpenBooking(bf.booking.id) })
            }
        }

        if (s.recentBookings.isNotEmpty()) {
            item { SectionHeader("Recent bookings") }
            items(s.recentBookings, key = { "rb_${it.booking.id}" }) { bf ->
                BookingRow(bf = bf, onClick = { onOpenBooking(bf.booking.id) })
            }
        }

        if (s.recentTransactions.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader("Recent transactions")
                    Spacer(Modifier.height(6.dp))
                    s.recentTransactions.forEach { TransactionMini(it, currency) }
                }
            }
        }
    }
}

private data class Stat(val label: String, val value: String, val icon: ImageVector, val accent: androidx.compose.ui.graphics.Color)

private fun <T> androidx.compose.foundation.lazy.LazyListScope.items2(
    list: List<T>,
    row: @Composable (T, T?) -> Unit,
) {
    val pairs = list.chunked(2)
    items(pairs.size) { i ->
        val p = pairs[i]
        row(p[0], p.getOrNull(1))
    }
}

@Composable
private fun SetupReminderBanner(onComplete: () -> Unit) {
    SectionCard {
        Text("Complete your business profile", style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        Text("Add your business name and logo to personalise your invoices.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp))
        TextButton(onClick = onComplete) { Text("Complete Profile") }
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(40.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface)
    }
    // make the whole tile clickable
}

@Composable
private fun TransactionMini(txn: Transaction, currency: String) {
    val isRefund = txn.type == TransactionType.REFUND
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(txn.customerName.ifBlank { txn.type.label }, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium)
            Text("${txn.type.label} • ${formatDate(txn.transactionDate)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            (if (isRefund) "- " else "+ ") + formatMoney(txn.amount, currency),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
            color = if (isRefund) MaterialTheme.colorScheme.error else Success,
        )
    }
}
