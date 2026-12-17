package com.shena.mybookings

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point. [HiltAndroidApp] triggers Hilt's code generation and
 * creates the application-level dependency container.
 */
@HiltAndroidApp
class ArtistryBookApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Appointment Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Reminders for upcoming bookings" }

        val updates = NotificationChannel(
            CHANNEL_UPDATES,
            "Booking & Payment Updates",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "New bookings and payment activity" }

        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(updates)
    }

    companion object {
        const val CHANNEL_REMINDERS = "channel_reminders"
        const val CHANNEL_UPDATES = "channel_updates"
    }
}
