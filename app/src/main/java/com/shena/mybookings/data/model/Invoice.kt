package com.shena.mybookings.data.model

import com.google.firebase.firestore.DocumentId

data class BusinessSnapshot(
    val businessName: String = "",
    val artistName: String = "",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val businessLogo: String = "",
    val currency: String = "INR",
)

data class CustomerSnapshot(
    val name: String = "",
    val phone: String = "",
    val address: String = "",
)

data class FinancialSnapshot(
    val totalPrice: Double = 0.0,
    val advancePaid: Double = 0.0,
    val additionalPaid: Double = 0.0,
    val refunded: Double = 0.0,
    val totalReceived: Double = 0.0,
    val remainingBalance: Double = 0.0,
)

/** An invoice record stored at users/{uid}/invoices/{invoiceId}. */
data class Invoice(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val invoiceNumber: String = "",
    val businessSnapshot: BusinessSnapshot = BusinessSnapshot(),
    val customerSnapshot: CustomerSnapshot = CustomerSnapshot(),
    val serviceSnapshot: ServiceSnapshot = ServiceSnapshot(), // kept = first service, for compatibility
    val services: List<ServiceSnapshot> = emptyList(),
    val financialSnapshot: FinancialSnapshot = FinancialSnapshot(),
    val bookingDate: Long = 0L,
    val bookingTimeMinutes: Int = 0,
    val generatedAt: Long = 0L,
    val storageUrl: String = "",
) {
    /** All invoiced services, falling back to the single legacy snapshot for old records. */
    val serviceList: List<ServiceSnapshot>
        get() = services.ifEmpty { listOf(serviceSnapshot) }
}
