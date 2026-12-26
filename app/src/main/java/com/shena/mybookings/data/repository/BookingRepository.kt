package com.shena.mybookings.data.repository

import com.google.firebase.firestore.Query
import com.shena.mybookings.data.model.Booking
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.CancellationDetails
import com.shena.mybookings.data.model.PaymentMethod
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.TransactionType
import com.shena.mybookings.data.remote.UserScope
import com.shena.mybookings.data.remote.snapshotsAsFlow
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.friendlyMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookingRepository @Inject constructor(
    private val scope: UserScope,
) {
    fun bookingsFlow(): Flow<List<Booking>> =
        if (scope.uid == null) flowOf(emptyList())
        else scope.bookings().orderBy("bookingDate", Query.Direction.DESCENDING)
            .snapshotsAsFlow<Booking>()

    /** Forces a server fetch so the live listeners emit the freshest data (pull-to-refresh). */
    suspend fun refresh() {
        if (scope.uid == null) return
        runCatching { scope.bookings().get(com.google.firebase.firestore.Source.SERVER).await() }
    }

    suspend fun getBooking(id: String): Booking? = runCatching {
        scope.bookings().document(id).get().await().toObject(Booking::class.java)
    }.getOrNull()

    /**
     * Creates the booking and, if an advance was collected, its advance transaction,
     * atomically in a single batch.
     */
    suspend fun createBooking(
        booking: Booking,
        advanceAmount: Double,
        advanceMethod: PaymentMethod,
        advanceDate: Long,
    ): Resource<String> = try {
        val now = System.currentTimeMillis()
        val bookingRef = scope.bookings().document()
        val toSave = booking.copy(createdAt = now, updatedAt = now)
        val batch = scope.newBatch()
        batch.set(bookingRef, toSave)
        if (advanceAmount > 0) {
            val txnRef = scope.transactions().document()
            batch.set(
                txnRef,
                Transaction(
                    bookingId = bookingRef.id,
                    customerId = booking.customerId,
                    customerName = booking.customerName,
                    type = TransactionType.ADVANCE,
                    amount = advanceAmount,
                    paymentMethod = advanceMethod,
                    transactionDate = advanceDate,
                    createdAt = now,
                ),
            )
        }
        batch.commit().await()
        Resource.Success(bookingRef.id)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun updateBooking(booking: Booking): Resource<Unit> = try {
        scope.bookings().document(booking.id)
            .set(booking.copy(updatedAt = System.currentTimeMillis())).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun updateStatus(id: String, status: BookingStatus): Resource<Unit> = try {
        scope.bookings().document(id).update(
            mapOf("status" to status, "updatedAt" to System.currentTimeMillis()),
        ).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    /**
     * Cancels a booking, preserving its payment history. If a refund was issued it is
     * recorded as its own refund transaction (never by editing the original advance).
     */
    suspend fun cancelBooking(
        id: String,
        details: CancellationDetails,
        refund: Transaction?,
    ): Resource<Unit> = try {
        val now = System.currentTimeMillis()
        val batch = scope.newBatch()
        batch.update(
            scope.bookings().document(id),
            mapOf(
                "status" to BookingStatus.CANCELLED,
                "cancellationDetails" to details,
                "updatedAt" to now,
            ),
        )
        if (refund != null && refund.amount > 0) {
            batch.set(scope.transactions().document(), refund.copy(createdAt = now))
        }
        batch.commit().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    /**
     * Permanently deletes a booking and everything attached to it — its payment/refund
     * transactions and any generated invoices — in one batch, so nothing orphaned is left
     * behind (which would otherwise keep counting toward earnings).
     */
    suspend fun deleteBooking(id: String): Resource<Unit> = try {
        val batch = scope.newBatch()
        scope.transactions().whereEqualTo("bookingId", id).get().await()
            .documents.forEach { batch.delete(it.reference) }
        scope.invoices().whereEqualTo("bookingId", id).get().await()
            .documents.forEach { batch.delete(it.reference) }
        batch.delete(scope.bookings().document(id))
        batch.commit().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }
}
