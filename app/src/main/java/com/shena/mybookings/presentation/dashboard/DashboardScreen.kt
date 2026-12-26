package com.shena.mybookings.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Add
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
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.PullRefresh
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
    onOpenBookings: (String) -> Unit,
    onCompleteProfile: () -> Unit,
    vm: DashboardViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val currency = LocalCurrencyCode.current

    PullRefresh(refreshing = refreshing, onRefresh = vm::refresh) {
      if (s.loading) {
        LoadingBox()
      } else LazyColumn(
        Modifier.fillMaxSize(),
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

        // Stats grid (2 columns) — each tile drills into the matching booking list.
        val stats = listOf(
            Stat("Today's Bookings", s.todayCount.toString(), Icons.Default.Today, Rose) { onOpenBookings("TODAY") },
            Stat("Upcoming", s.upcomingCount.toString(), Icons.Default.EventAvailable, StatusConfirmed) { onOpenBookings("UPCOMING") },
            Stat("Pending", s.pendingCount.toString(), Icons.Default.HourglassEmpty, StatusPending) { onOpenBookings("PENDING") },
            Stat("Confirmed", s.confirmedCount.toString(), Icons.Default.CheckCircle, StatusConfirmed) { onOpenBookings("CONFIRMED") },
            Stat("Completed", s.completedCount.toString(), Icons.Default.PendingActions, StatusCompleted) { onOpenBookings("COMPLETED") },
            Stat("Total Earnings", formatMoney(s.totalEarnings, currency), Icons.Default.TrendingUp, Success) { onViewEarnings() },
        )
        rows2(stats) { row ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { a ->
                    StatCard(a.label, a.value, a.icon, a.accent,
                        Modifier.weight(1f).fillMaxHeight(), onClick = a.onClick)
                }
                repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        // Pending payments paired with a quick "New Booking" action.
        item {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCard(
                    "Pending Payments", formatMoney(s.pendingPayments, currency),
                    Icons.Default.AccountBalanceWallet, StatusPending,
                    Modifier.weight(1f).fillMaxHeight(),
                    onClick = { onOpenBookings("PENDING_PAYMENT") },
                )
                ActionCard(
                    "New Booking", "Add a booking", Icons.Default.Add, onAddBooking,
                    Modifier.weight(1f).fillMaxHeight(),
                )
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
}

private data class Stat(
    val label: String,
    val value: String,
    val icon: ImageVector,
    val accent: androidx.compose.ui.graphics.Color,
    val onClick: (() -> Unit)? = null,
)

private fun <T> androidx.compose.foundation.lazy.LazyListScope.rows2(
    list: List<T>,
    row: @Composable (List<T>) -> Unit,
) {
    val chunks = list.chunked(2)
    items(chunks.size) { i -> row(chunks[i]) }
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

/** A colored action tile (maroon) that mirrors the StatCard layout. */
@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Box(
            Modifier
                .size(32.dp)
                .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1,
            modifier = Modifier.padding(top = 10.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
    }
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
