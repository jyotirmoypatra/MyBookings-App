package com.shena.mybookings.data.model

import com.google.firebase.firestore.DocumentId

/**
 * A single financial event stored at users/{uid}/transactions/{transactionId}.
 * Transactions are append-only — advances, additional payments and refunds are each
 * their own immutable record, never overwritten.
 */
data class Transaction(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val type: TransactionType = TransactionType.ADDITIONAL,
    val amount: Double = 0.0,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val transactionDate: Long = 0L,
    val note: String = "",
    val createdAt: Long = 0L,
) {
    /** Signed effect on net collections: refunds are negative. */
    val signedAmount: Double
        get() = if (type == TransactionType.REFUND) -amount else amount
}
