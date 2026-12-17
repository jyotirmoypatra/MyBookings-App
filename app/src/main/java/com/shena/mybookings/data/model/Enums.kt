package com.shena.mybookings.data.model

enum class BookingStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun from(value: String?): BookingStatus =
            entries.firstOrNull { it.name == value } ?: PENDING
    }
}

/** Whether a record is saved as a tentative lead or a committed booking. */
enum class RecordKind(val label: String) {
    LEAD("Lead"),
    BOOKING("Booking");

    companion object {
        fun from(value: String?): RecordKind =
            entries.firstOrNull { it.name == value } ?: BOOKING
    }
}

enum class TransactionType(val label: String) {
    ADVANCE("Advance Payment"),
    ADDITIONAL("Additional Payment"),
    REFUND("Refund");

    companion object {
        fun from(value: String?): TransactionType =
            entries.firstOrNull { it.name == value } ?: ADDITIONAL
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer");

    companion object {
        fun from(value: String?): PaymentMethod =
            entries.firstOrNull { it.name == value } ?: CASH
    }
}

enum class CancelledBy(val label: String) {
    ARTIST("Artist"),
    CUSTOMER("Customer");

    companion object {
        fun from(value: String?): CancelledBy =
            entries.firstOrNull { it.name == value } ?: CUSTOMER
    }
}
