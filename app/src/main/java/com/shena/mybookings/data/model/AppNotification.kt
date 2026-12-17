package com.shena.mybookings.data.model

import com.google.firebase.firestore.DocumentId

enum class NotificationType { REMINDER, NEW_BOOKING, PAYMENT, GENERAL;
    companion object { fun from(v: String?) = entries.firstOrNull { it.name == v } ?: GENERAL }
}

/** An in-app notification stored at users/{uid}/notifications/{notificationId}. */
data class AppNotification(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val title: String = "",
    val message: String = "",
    val type: NotificationType = NotificationType.GENERAL,
    val scheduledAt: Long = 0L,
    val isRead: Boolean = false,
    val sentAt: Long = 0L,
    val createdAt: Long = 0L,
)
