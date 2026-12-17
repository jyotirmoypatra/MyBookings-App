package com.shena.mybookings.domain

import com.shena.mybookings.data.model.Booking
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.BookingWithFinancials
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.TransactionType

/**
 * Pure financial calculations shared across customers, bookings, dashboard and earnings.
 * Source of truth is always the transaction list — never a denormalized field.
 */
object Financials {

    fun forBooking(booking: Booking, txns: List<Transaction>): BookingWithFinancials {
        val own = txns.filter { it.bookingId == booking.id }
        val received = own.filter { it.type != TransactionType.REFUND }.sumOf { it.amount }
        val refunded = own.filter { it.type == TransactionType.REFUND }.sumOf { it.amount }
        return BookingWithFinancials(booking, totalReceived = received, totalRefunded = refunded)
    }

    fun withFinancials(bookings: List<Booking>, txns: List<Transaction>): List<BookingWithFinancials> {
        val byBooking = txns.groupBy { it.bookingId }
        return bookings.map { b ->
            val own = byBooking[b.id].orEmpty()
            val received = own.filter { it.type != TransactionType.REFUND }.sumOf { it.amount }
            val refunded = own.filter { it.type == TransactionType.REFUND }.sumOf { it.amount }
            BookingWithFinancials(b, totalReceived = received, totalRefunded = refunded)
        }
    }

    /** Net collections across all transactions (payments minus refunds). */
    fun netCollections(txns: List<Transaction>): Double = txns.sumOf { it.signedAmount }

    fun totalReceived(txns: List<Transaction>): Double =
        txns.filter { it.type != TransactionType.REFUND }.sumOf { it.amount }

    fun totalRefunds(txns: List<Transaction>): Double =
        txns.filter { it.type == TransactionType.REFUND }.sumOf { it.amount }

    /** Pending money across all non-cancelled bookings. */
    fun totalPending(withFin: List<BookingWithFinancials>): Double =
        withFin.filter { it.booking.status != BookingStatus.CANCELLED }.sumOf { it.pending }
}
