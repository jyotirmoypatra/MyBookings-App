package com.shena.mybookings.presentation.bookings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.CancelledBy
import com.shena.mybookings.data.model.PaymentMethod
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.TransactionType
import com.shena.mybookings.presentation.components.AppDropdownField
import com.shena.mybookings.presentation.components.AppTextField
import com.shena.mybookings.presentation.components.DateField
import com.shena.mybookings.presentation.components.InfoRow
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.Pill
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.presentation.components.SecondaryButton
import com.shena.mybookings.presentation.components.SectionCard
import com.shena.mybookings.presentation.components.SectionHeader
import com.shena.mybookings.presentation.components.StatusChip
import com.shena.mybookings.ui.theme.Danger
import com.shena.mybookings.ui.theme.Success
import com.shena.mybookings.util.Validators
import com.shena.mybookings.util.formatDate
import com.shena.mybookings.util.formatMoney
import com.shena.mybookings.util.formatTime

@Composable
fun BookingDetailScreen(
    onEdit: (String) -> Unit,
    onInvoice: (String) -> Unit,
    onBack: () -> Unit,
    vm: BookingDetailViewModel = hiltViewModel(),
) {
    val data by vm.data.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currency = LocalCurrencyCode.current

    androidx.compose.runtime.LaunchedEffect(message) {
        message?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
            vm.clearMessage()
        }
    }

    val d = data
    if (d == null) { LoadingBox(); return }
    val bf = d.financials
    val b = bf.booking

    var showPayment by remember { mutableStateOf(false) }
    var showCancel by remember { mutableStateOf(false) }
    var showStatus by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var editingTxn by remember { mutableStateOf<Transaction?>(null) }
    var deletingTxn by remember { mutableStateOf<Transaction?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionCard {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(b.customerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text(b.customerPhone, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusChip(b.status)
            }

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                MetaRow(Icons.Default.CalendarToday, formatDate(b.bookingDate), Modifier.weight(1f))
                MetaRow(Icons.Default.Schedule, formatTime(b.bookingTimeMinutes), Modifier.weight(1f))
            }
            if (b.customerAddress.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                MetaRow(Icons.Default.LocationOn, b.customerAddress)
            }

            HorizontalDivider(Modifier.padding(vertical = 14.dp))
            CardLabel("SERVICES")
            Spacer(Modifier.height(10.dp))
            b.serviceList.forEachIndexed { i, svc ->
                if (i > 0) Spacer(Modifier.height(12.dp))
                val name = svc.subcategoryName.ifBlank { svc.categoryName }.ifBlank { "Service" }
                val title = if (svc.subcategoryName.isNotBlank() && svc.categoryName.isNotBlank())
                    "${svc.categoryName} · $name" else name
                ServiceRow(title, svc.qty, svc.description, formatMoney(svc.lineTotal, currency))
            }

            if (b.notes.isNotBlank()) {
                HorizontalDivider(Modifier.padding(vertical = 14.dp))
                CardLabel("NOTES")
                Spacer(Modifier.height(6.dp))
                Text(b.notes, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard {
            SectionHeader("Payment summary")
            Spacer(Modifier.height(8.dp))
            InfoRow("Total price", formatMoney(b.totalPrice, currency), emphasize = true)
            InfoRow("Total received", formatMoney(bf.totalReceived, currency))
            if (bf.totalRefunded > 0) InfoRow("Refunded", "- ${formatMoney(bf.totalRefunded, currency)}")
            InfoRow("Net received", formatMoney(bf.netReceived, currency))
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Remaining balance", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold)
                Pill(
                    text = formatMoney(bf.pending, currency),
                    fg = Color.White,
                    bg = if (bf.pending > 0) MaterialTheme.colorScheme.error else Success,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }

        if (b.cancellationDetails != null) {
            Spacer(Modifier.height(16.dp))
            SectionCard {
                SectionHeader("Cancellation")
                Spacer(Modifier.height(6.dp))
                InfoRow("Cancelled by", b.cancellationDetails.cancelledBy.label)
                if (b.cancellationDetails.reason.isNotBlank()) InfoRow("Reason", b.cancellationDetails.reason)
                if (b.cancellationDetails.refunded)
                    InfoRow("Refund", "${formatMoney(b.cancellationDetails.refundAmount, currency)} • ${b.cancellationDetails.refundMethod.label}")
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard {
            SectionHeader("Payment history")
            Spacer(Modifier.height(6.dp))
            if (d.transactions.isEmpty()) {
                Text("No payments recorded yet.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            d.transactions.forEach { txn ->
                TransactionLine(txn, currency, onEdit = { editingTxn = txn }, onDelete = { deletingTxn = txn })
            }
        }

        Spacer(Modifier.height(20.dp))
        if (b.status != BookingStatus.CANCELLED) {
            // Hide "Add Payment" once the booking is fully paid (no remaining balance).
            if (bf.pending > 0) {
                PrimaryButton("Add Payment", onClick = { showPayment = true }, icon = Icons.Default.Payments,
                    modifier = Modifier.fillMaxWidth(), enabled = !busy)
                Spacer(Modifier.height(10.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Status", onClick = { showStatus = true }, icon = Icons.Default.SwapHoriz,
                    modifier = Modifier.weight(1f))
                SecondaryButton("Edit", onClick = { onEdit(b.id) }, icon = Icons.Default.Edit,
                    modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Invoice", onClick = { onInvoice(b.id) }, icon = Icons.Default.ReceiptLong,
                modifier = Modifier.weight(1f))
            if (b.status != BookingStatus.CANCELLED) {
                SecondaryButton("Cancel", onClick = { showCancel = true }, icon = Icons.Default.Cancel,
                    modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
        // Permanently remove this booking (and its payments/invoices) — any status.
        TextButton(
            onClick = { showDelete = true },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(8.dp))
            Text("Delete booking", color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(32.dp))
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete booking?") },
            text = {
                Text("This permanently removes the booking and all its payment records and invoices from the database. This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.deleteBooking(onDone = onBack)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } },
        )
    }

    if (showPayment) {
        PaymentDialog(
            remaining = bf.pending,
            currency = currency,
            onDismiss = { showPayment = false },
            onConfirm = { type, amount, method, date, note ->
                vm.addPayment(type, amount, method, date, note); showPayment = false
            },
        )
    }
    editingTxn?.let { txn ->
        val maxAmount = if (txn.type == TransactionType.REFUND) bf.netReceived + txn.amount
        else bf.pending + txn.amount
        EditTransactionDialog(
            txn = txn,
            maxAmount = maxAmount,
            currency = currency,
            onDismiss = { editingTxn = null },
            onConfirm = { amount, method, date, note ->
                vm.editTransaction(txn, amount, method, date, note); editingTxn = null
            },
        )
    }
    deletingTxn?.let { txn ->
        AlertDialog(
            onDismissRequest = { deletingTxn = null },
            title = { Text("Delete this payment?") },
            text = {
                Text("This removes the ${txn.type.label.lowercase()} of ${formatMoney(txn.amount, currency)}. This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteTransaction(txn); deletingTxn = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deletingTxn = null }) { Text("Cancel") } },
        )
    }
    if (showStatus) {
        StatusDialog(
            current = b.status,
            onDismiss = { showStatus = false },
            onPick = { vm.updateStatus(it); showStatus = false },
            onCancelBooking = { showStatus = false; showCancel = true },
        )
    }
    if (showCancel) {
        CancelDialog(
            netReceived = bf.netReceived,
            onDismiss = { showCancel = false },
            onConfirm = { by, reason, refund, method, date ->
                vm.cancel(by, reason, refund, method, date); showCancel = false
            },
        )
    }
}

@Composable
private fun CardLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun MetaRow(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ServiceRow(title: String, qty: Int, note: String, price: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (qty > 1) {
                    Spacer(Modifier.width(8.dp))
                    Text("× $qty", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (note.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(note, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(price, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TransactionLine(
    txn: Transaction,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isRefund = txn.type == TransactionType.REFUND
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(txn.type.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("${formatDate(txn.transactionDate)} • ${txn.paymentMethod.label}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            (if (isRefund) "- " else "+ ") + formatMoney(txn.amount, currency),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isRefund) Danger else Success,
        )
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Edit payment", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete payment",
                tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EditTransactionDialog(
    txn: Transaction,
    maxAmount: Double,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod, Long, String) -> Unit,
) {
    var amount by remember { mutableStateOf(txn.amount.toString().removeSuffix(".0")) }
    var method by remember { mutableStateOf(txn.paymentMethod) }
    var date by remember { mutableStateOf(txn.transactionDate) }
    var note by remember { mutableStateOf(txn.note) }
    var amountError by remember { mutableStateOf<String?>(null) }
    val isRefund = txn.type == TransactionType.REFUND

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${txn.type.label.lowercase()}") },
        text = {
            Column {
                Text(
                    (if (isRefund) "Max refund: " else "Max amount: ") + formatMoney(maxAmount, currency),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                AppTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' }; amountError = null },
                    "Amount", error = amountError, keyboardType = KeyboardType.Decimal)
                Spacer(Modifier.height(10.dp))
                AppDropdownField("Method", method, PaymentMethod.entries, { it.label }, { method = it })
                Spacer(Modifier.height(10.dp))
                DateField("Date", date, { date = it })
                Spacer(Modifier.height(10.dp))
                AppTextField(note, { note = it }, "Note (optional)")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = Validators.parseAmount(amount)
                if (amt == null || amt <= 0) { amountError = "Enter a valid amount"; return@TextButton }
                if (amt > maxAmount + 0.001) {
                    amountError = "Can't exceed ${formatMoney(maxAmount, currency)}"
                    return@TextButton
                }
                onConfirm(amt, method, date, note.trim())
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PaymentDialog(
    remaining: Double,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (TransactionType, Double, PaymentMethod, Long, String) -> Unit,
) {
    var type by remember { mutableStateOf(TransactionType.ADDITIONAL) }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Payment") },
        text = {
            Column {
                Text("Remaining balance: ${formatMoney(remaining, currency)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                AppDropdownField("Type", type, listOf(TransactionType.ADVANCE, TransactionType.ADDITIONAL),
                    { it.label }, { type = it })
                Spacer(Modifier.height(10.dp))
                AppTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' }; amountError = null },
                    "Amount", error = amountError, keyboardType = KeyboardType.Decimal)
                Spacer(Modifier.height(10.dp))
                AppDropdownField("Method", method, PaymentMethod.entries, { it.label }, { method = it })
                Spacer(Modifier.height(10.dp))
                DateField("Payment date", date, { date = it })
                Spacer(Modifier.height(10.dp))
                AppTextField(note, { note = it }, "Note (optional)")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = Validators.parseAmount(amount)
                if (amt == null || amt <= 0) { amountError = "Enter a valid amount"; return@TextButton }
                if (amt > remaining + 0.001) {
                    amountError = "Can't exceed remaining balance (${formatMoney(remaining, currency)})"
                    return@TextButton
                }
                onConfirm(type, amt, method, date, note.trim())
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun StatusDialog(
    current: BookingStatus,
    onDismiss: () -> Unit,
    onPick: (BookingStatus) -> Unit,
    onCancelBooking: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update status") },
        text = {
            Column {
                listOf(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.COMPLETED).forEach { st ->
                    TextButton(onClick = { onPick(st) }, modifier = Modifier.fillMaxWidth()) {
                        Text(st.label + if (st == current) "  (current)" else "",
                            modifier = Modifier.fillMaxWidth())
                    }
                }
                HorizontalDivider()
                TextButton(onClick = onCancelBooking, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel booking…", color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun CancelDialog(
    netReceived: Double,
    onDismiss: () -> Unit,
    onConfirm: (CancelledBy, String, Double, PaymentMethod, Long) -> Unit,
) {
    val currency = LocalCurrencyCode.current
    var by by remember { mutableStateOf(CancelledBy.CUSTOMER) }
    var reason by remember { mutableStateOf("") }
    var doRefund by remember { mutableStateOf(false) }
    var refundAmount by remember { mutableStateOf(if (netReceived > 0) netReceived.toLong().toString() else "") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }
    var refundError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cancel booking") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AppDropdownField("Cancelled by", by, CancelledBy.entries, { it.label }, { by = it })
                Spacer(Modifier.height(10.dp))
                AppTextField(reason, { reason = it }, "Reason (optional)", singleLine = false, minLines = 2)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = doRefund, onCheckedChange = { doRefund = it })
                    Text("Refund advance (received ${formatMoney(netReceived, currency)})")
                }
                if (doRefund) {
                    AppTextField(refundAmount, { refundAmount = it.filter { c -> c.isDigit() || c == '.' }; refundError = null },
                        "Refund amount", error = refundError, keyboardType = KeyboardType.Decimal)
                    Spacer(Modifier.height(10.dp))
                    AppDropdownField("Refund method", method, PaymentMethod.entries, { it.label }, { method = it })
                    Spacer(Modifier.height(10.dp))
                    DateField("Refund date", date, { date = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = if (doRefund) (Validators.parseAmount(refundAmount) ?: -1.0) else 0.0
                if (doRefund && (amt < 0)) { refundError = "Enter a valid amount"; return@TextButton }
                if (doRefund && amt > netReceived) { refundError = "Can't exceed received"; return@TextButton }
                onConfirm(by, reason.trim(), amt, method, date)
            }) { Text("Confirm cancel", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Back") } },
    )
}
