package com.shena.mybookings.presentation.bookings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.Booking
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.BookingWithFinancials
import com.shena.mybookings.data.model.CancellationDetails
import com.shena.mybookings.data.model.CancelledBy
import com.shena.mybookings.data.model.NotificationType
import com.shena.mybookings.data.model.PaymentMethod
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.TransactionType
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.NotificationRepository
import com.shena.mybookings.data.repository.TransactionRepository
import com.shena.mybookings.domain.Financials
import com.shena.mybookings.domain.reminders.ReminderScheduler
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.formatMoney
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookingDetailData(
    val financials: BookingWithFinancials,
    val transactions: List<Transaction>,
)

@HiltViewModel
class BookingDetailViewModel @Inject constructor(
    private val bookingRepo: BookingRepository,
    private val transactionRepo: TransactionRepository,
    private val notificationRepo: NotificationRepository,
    private val reminderScheduler: ReminderScheduler,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val bookingId: String = savedState["bookingId"] ?: ""

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    fun clearMessage() { _message.value = null }

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    val data = combine(
        bookingRepo.bookingsFlow(),
        transactionRepo.transactionsForBooking(bookingId),
    ) { bookings, txns ->
        val booking = bookings.firstOrNull { it.id == bookingId } ?: return@combine null
        BookingDetailData(
            financials = Financials.forBooking(booking, txns),
            transactions = txns.sortedByDescending { it.transactionDate },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun current(): BookingWithFinancials? = data.value?.financials

    fun addPayment(type: TransactionType, amount: Double, method: PaymentMethod, date: Long, note: String) {
        val bf = current() ?: return
        if (amount <= 0) { _message.value = "Enter an amount greater than zero."; return }
        // A payment can never exceed the outstanding balance.
        if (type != TransactionType.REFUND && amount > bf.pending + 0.001) {
            _message.value = "Amount can't exceed the remaining balance (${formatMoney(bf.pending)})."
            return
        }
        _busy.value = true
        viewModelScope.launch {
            val r = transactionRepo.addPayment(
                bookingId = bookingId,
                customerId = bf.booking.customerId,
                customerName = bf.booking.customerName,
                type = type,
                amount = amount,
                method = method,
                date = date,
                note = note,
            )
            _busy.value = false
            when (r) {
                is Resource.Success -> notificationRepo.add(
                    title = "Payment recorded",
                    message = "${bf.booking.customerName} • ${formatMoney(amount)} (${type.label})",
                    type = NotificationType.PAYMENT,
                    bookingId = bookingId,
                )
                is Resource.Error -> _message.value = r.message
                else -> Unit
            }
        }
    }

    fun editTransaction(txn: Transaction, amount: Double, method: PaymentMethod, date: Long, note: String) {
        if (amount <= 0) { _message.value = "Enter an amount greater than zero."; return }
        current()?.let { bf ->
            // Editing must keep the booking consistent: a payment can't push received over the
            // total, and a refund can't exceed what was received.
            val max = if (txn.type == TransactionType.REFUND) bf.netReceived + txn.amount
            else bf.pending + txn.amount
            if (amount > max + 0.001) {
                _message.value = if (txn.type == TransactionType.REFUND)
                    "Refund can't exceed the amount received (${formatMoney(max)})."
                else "Amount can't exceed the remaining balance (${formatMoney(max)})."
                return
            }
        }
        _busy.value = true
        viewModelScope.launch {
            val r = transactionRepo.updateTransaction(txn.id, amount, method, date, note)
            _busy.value = false
            if (r is Resource.Error) _message.value = r.message
        }
    }

    fun deleteTransaction(txn: Transaction) {
        _busy.value = true
        viewModelScope.launch {
            val r = transactionRepo.deleteTransaction(txn.id)
            _busy.value = false
            if (r is Resource.Error) _message.value = r.message
        }
    }

    fun updateStatus(status: BookingStatus) {
        val bf = current() ?: return
        _busy.value = true
        viewModelScope.launch {
            val r = bookingRepo.updateStatus(bookingId, status)
            _busy.value = false
            if (r is Resource.Error) { _message.value = r.message; return@launch }
            // Reschedule or cancel reminders based on the new status.
            reminderScheduler.schedule(bf.booking.copy(status = status))
        }
    }

    fun cancel(
        cancelledBy: CancelledBy,
        reason: String,
        refundAmount: Double,
        refundMethod: PaymentMethod,
        refundDate: Long,
    ) {
        val bf = current() ?: return
        if (refundAmount > bf.netReceived) {
            _message.value = "Refund can't exceed the amount received (${formatMoney(bf.netReceived)})."
            return
        }
        _busy.value = true
        val now = System.currentTimeMillis()
        val details = CancellationDetails(
            cancelledBy = cancelledBy,
            reason = reason,
            refunded = refundAmount > 0,
            refundAmount = refundAmount,
            refundDate = if (refundAmount > 0) refundDate else 0L,
            refundMethod = refundMethod,
            cancelledAt = now,
        )
        val refund = if (refundAmount > 0) Transaction(
            bookingId = bookingId,
            customerId = bf.booking.customerId,
            customerName = bf.booking.customerName,
            type = TransactionType.REFUND,
            amount = refundAmount,
            paymentMethod = refundMethod,
            transactionDate = refundDate,
            note = "Refund on cancellation",
        ) else null

        viewModelScope.launch {
            val r = bookingRepo.cancelBooking(bookingId, details, refund)
            _busy.value = false
            when (r) {
                is Resource.Success -> {
                    reminderScheduler.cancel(bookingId)
                    notificationRepo.add(
                        title = "Booking cancelled",
                        message = "${bf.booking.customerName}" +
                            if (refundAmount > 0) " • Refund ${formatMoney(refundAmount)}" else "",
                        type = NotificationType.GENERAL,
                        bookingId = bookingId,
                    )
                }
                is Resource.Error -> _message.value = r.message
                else -> Unit
            }
        }
    }

    fun deleteBooking(onDone: () -> Unit) {
        viewModelScope.launch {
            reminderScheduler.cancel(bookingId)
            when (val r = bookingRepo.deleteBooking(bookingId)) {
                is Resource.Success -> onDone()
                is Resource.Error -> _message.value = r.message
                else -> Unit
            }
        }
    }
}
