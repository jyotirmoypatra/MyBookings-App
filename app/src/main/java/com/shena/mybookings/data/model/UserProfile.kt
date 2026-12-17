package com.shena.mybookings.data.model

import com.google.firebase.firestore.DocumentId
import com.shena.mybookings.util.AppDefaults

/**
 * The artist + business profile stored at users/{uid}.
 * Every field has a default so Firestore can deserialize it.
 */
data class UserProfile(
    @DocumentId val uid: String = "",
    val artistName: String = "",
    val email: String = "",
    val phone: String = "",
    val profilePhoto: String = "",
    val businessName: String = "",
    val businessLogo: String = "",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val currency: String = AppDefaults.DEFAULT_CURRENCY,
    val isSetupCompleted: Boolean = false,
    val fcmToken: String = "",
    val notificationsEnabled: Boolean = true,
    val remindOneDayBefore: Boolean = true,
    val remindTwoHoursBefore: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    /** Business name to show in UI / invoices, falling back to brand defaults. */
    val displayBusinessName: String
        get() = businessName.ifBlank { AppDefaults.BRAND_NAME }

    val hasBusinessProfile: Boolean
        get() = businessName.isNotBlank()
}
