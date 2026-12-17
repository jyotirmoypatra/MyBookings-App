package com.shena.mybookings.domain.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore
import com.shena.mybookings.ArtistryBookApp
import com.shena.mybookings.MainActivity
import com.shena.mybookings.R
import com.shena.mybookings.util.FsPaths
import kotlinx.coroutines.tasks.await

/**
 * Fires a local reminder notification, after re-checking the booking is still active
 * (not cancelled or deleted) at run time to avoid reminding about cancelled bookings.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val uid = inputData.getString(KEY_UID) ?: return Result.success()
        val bookingId = inputData.getString(KEY_BOOKING_ID) ?: return Result.success()
        val title = inputData.getString(KEY_TITLE) ?: "Appointment reminder"
        val body = inputData.getString(KEY_BODY) ?: "You have an upcoming booking."

        val stillActive = runCatching {
            val snap = FirebaseFirestore.getInstance()
                .collection(FsPaths.USERS).document(uid)
                .collection(FsPaths.BOOKINGS).document(bookingId)
                .get().await()
            snap.exists() && snap.getString("status") != "CANCELLED"
        }.getOrDefault(false)

        if (!stillActive) return Result.success()
        notify(title, body, bookingId.hashCode())
        return Result.success()
    }

    private fun notify(title: String, body: String, id: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext, Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            applicationContext, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, ArtistryBookApp.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(id, notification)
    }

    companion object {
        const val KEY_UID = "uid"
        const val KEY_BOOKING_ID = "bookingId"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
    }
}
