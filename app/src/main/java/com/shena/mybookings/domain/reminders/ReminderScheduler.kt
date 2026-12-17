package com.shena.mybookings.domain.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.shena.mybookings.data.model.Booking
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.RecordKind
import com.shena.mybookings.data.remote.UserScope
import com.shena.mybookings.data.repository.UserRepository
import com.shena.mybookings.util.formatDate
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules local WorkManager reminders ("one day before" / "two hours before") for a booking,
 * honouring the artist's notification preferences. The worker re-checks the live booking status
 * before notifying, so cancelled bookings never fire.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userRepo: UserRepository,
    private val scope: UserScope,
) {
    suspend fun schedule(booking: Booking) {
        val wm = WorkManager.getInstance(context)
        cancel(booking.id)

        val uid = scope.uid ?: return
        val profile = userRepo.getProfileOnce()
        val notificationsOn = profile?.notificationsEnabled ?: true
        if (!notificationsOn) return
        if (booking.status == BookingStatus.CANCELLED || booking.kind == RecordKind.LEAD) return
        if (booking.id.isBlank()) return

        val eventTime = booking.bookingDate + booking.bookingTimeMinutes * 60_000L
        val dateLabel = formatDate(booking.bookingDate)
        val service = booking.serviceLabel

        if (profile?.remindOneDayBefore != false) {
            enqueue(
                wm, uid, booking.id, tag = "1d",
                triggerAt = eventTime - TimeUnit.DAYS.toMillis(1),
                title = "Appointment tomorrow",
                body = "${booking.customerName} • $service on $dateLabel",
            )
        }
        if (profile?.remindTwoHoursBefore != false) {
            enqueue(
                wm, uid, booking.id, tag = "2h",
                triggerAt = eventTime - TimeUnit.HOURS.toMillis(2),
                title = "Appointment in 2 hours",
                body = "${booking.customerName} • $service",
            )
        }
    }

    fun cancel(bookingId: String) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(workName(bookingId, "1d"))
        wm.cancelUniqueWork(workName(bookingId, "2h"))
    }

    private fun enqueue(
        wm: WorkManager,
        uid: String,
        bookingId: String,
        tag: String,
        triggerAt: Long,
        title: String,
        body: String,
    ) {
        val delay = triggerAt - System.currentTimeMillis()
        if (delay <= 0) return
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_UID to uid,
                    ReminderWorker.KEY_BOOKING_ID to bookingId,
                    ReminderWorker.KEY_TITLE to title,
                    ReminderWorker.KEY_BODY to body,
                ),
            )
            .build()
        wm.enqueueUniqueWork(workName(bookingId, tag), ExistingWorkPolicy.REPLACE, request)
    }

    private fun workName(bookingId: String, tag: String) = "reminder_${bookingId}_$tag"
}
