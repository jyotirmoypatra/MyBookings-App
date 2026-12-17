package com.shena.mybookings.util

/** Firestore collection / field names kept in one place. */
object FsPaths {
    const val USERS = "users"
    const val SERVICES = "services"
    const val CUSTOMERS = "customers"
    const val BOOKINGS = "bookings"
    const val TRANSACTIONS = "transactions"
    const val INVOICES = "invoices"
    const val NOTIFICATIONS = "notifications"
}

object AppDefaults {
    const val DEFAULT_CURRENCY = "INR"
    const val BRAND_NAME = "ArtistryBook"
    const val TAGLINE = "Your Beauty Business, Beautifully Managed."
}

/** Supported currencies and their symbols. */
val CURRENCY_SYMBOLS: Map<String, String> = linkedMapOf(
    "INR" to "₹",
    "USD" to "$",
    "EUR" to "€",
    "GBP" to "£",
    "AED" to "د.إ",
    "AUD" to "A$",
    "CAD" to "C$",
    "SGD" to "S$",
)
