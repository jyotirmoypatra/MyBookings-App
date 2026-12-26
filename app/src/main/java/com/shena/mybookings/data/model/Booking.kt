package com.shena.mybookings.data.model

import com.google.firebase.firestore.DocumentId

/**
 * Immutable snapshot of the service as agreed at booking time. Historical bookings
 * NEVER depend on the live service documents, so editing/deleting a service later
 * cannot change what this booking shows.
 */
data class ServiceSnapshot(
    val categoryId: String = "",
    val categoryName: String = "",
    val subcategoryId: String = "",
    val subcategoryName: String = "",
    val description: String = "",
    val price: Double = 0.0,      // unit price
    val quantity: Int = 1,
) {
    /** Effective count (legacy records with no quantity count as 1). */
    val qty: Int get() = quantity.coerceAtLeast(1)

    /** Line total for this service = unit price × quantity. */
    val lineTotal: Double get() = price * qty
}

data class CancellationDetails(
    val cancelledBy: CancelledBy = CancelledBy.CUSTOMER,
    val reason: String = "",
    val refunded: Boolean = false,
    val refundAmount: Double = 0.0,
    val refundDate: Long = 0L,
    val refundMethod: PaymentMethod = PaymentMethod.CASH,
    val cancelledAt: Long = 0L,
)

/** A booking / lead stored at users/{uid}/bookings/{bookingId}. */
data class Booking(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val bookingDate: Long = 0L,        // epoch millis at start of the booking day
    val bookingTimeMinutes: Int = 600, // minutes since midnight (default 10:00)
    val serviceSnapshot: ServiceSnapshot = ServiceSnapshot(), // kept = first service, for compatibility
    val services: List<ServiceSnapshot> = emptyList(),
    val totalPrice: Double = 0.0,
    val status: BookingStatus = BookingStatus.PENDING,
    val kind: RecordKind = RecordKind.BOOKING,
    val specialInstructions: String = "",
    val notes: String = "",
    val cancellationDetails: CancellationDetails? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    /** All services for this booking, falling back to the single legacy snapshot for old records. */
    val serviceList: List<ServiceSnapshot>
        get() = services.ifEmpty {
            if (serviceSnapshot.categoryName.isNotBlank() || serviceSnapshot.subcategoryName.isNotBlank() ||
                serviceSnapshot.description.isNotBlank()
            ) listOf(serviceSnapshot) else emptyList()
        }

    /** One-line summary of the services (for rows, notifications, reminders). */
    val serviceLabel: String
        get() = serviceList.joinToString(", ") {
            it.subcategoryName.ifBlank { it.categoryName }.ifBlank { "Service" }
        }.ifBlank { "Service" }
}

/** Booking joined with its computed financials (derived from transactions). */
data class BookingWithFinancials(
    val booking: Booking,
    val totalReceived: Double = 0.0,
    val totalRefunded: Double = 0.0,
) {
    /** Net money kept by the artist for this booking. */
    val netReceived: Double get() = totalReceived - totalRefunded
    val pending: Double get() = (booking.totalPrice - netReceived).coerceAtLeast(0.0)
    val isFullyPaid: Boolean get() = pending <= 0.0 && booking.totalPrice > 0.0
}
