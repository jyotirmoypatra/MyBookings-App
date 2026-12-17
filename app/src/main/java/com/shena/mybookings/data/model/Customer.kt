package com.shena.mybookings.data.model

import com.google.firebase.firestore.DocumentId

/** A customer stored at users/{uid}/customers/{customerId}. */
data class Customer(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

/** Customer plus runtime-computed booking / payment aggregates (not stored). */
data class CustomerWithStats(
    val customer: Customer,
    val bookingCount: Int = 0,
    val totalPaid: Double = 0.0,
    val totalPending: Double = 0.0,
)
