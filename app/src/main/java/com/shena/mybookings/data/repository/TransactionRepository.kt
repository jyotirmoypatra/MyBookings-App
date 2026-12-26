package com.shena.mybookings.data.repository

import com.google.firebase.firestore.Query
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
class TransactionRepository @Inject constructor(
    private val scope: UserScope,
) {
    /** All transactions, newest first — used by earnings & statements. */
    fun transactionsFlow(): Flow<List<Transaction>> =
        if (scope.uid == null) flowOf(emptyList())
        else scope.transactions().orderBy("transactionDate", Query.Direction.DESCENDING)
            .snapshotsAsFlow<Transaction>()

    /** Forces a server fetch so the live listeners emit the freshest data (pull-to-refresh). */
    suspend fun refresh() {
        if (scope.uid == null) return
        runCatching { scope.transactions().get(com.google.firebase.firestore.Source.SERVER).await() }
    }

    fun transactionsForBooking(bookingId: String): Flow<List<Transaction>> =
        if (scope.uid == null) flowOf(emptyList())
        else scope.transactions().whereEqualTo("bookingId", bookingId)
            .snapshotsAsFlow<Transaction>()

    suspend fun getForBookingOnce(bookingId: String): List<Transaction> = runCatching {
        scope.transactions().whereEqualTo("bookingId", bookingId).get().await()
            .toObjects(Transaction::class.java)
    }.getOrDefault(emptyList())

    /** Adds a payment (advance / additional) as its own immutable transaction. */
    suspend fun addPayment(
        bookingId: String,
        customerId: String,
        customerName: String,
        type: TransactionType,
        amount: Double,
        method: PaymentMethod,
        date: Long,
        note: String = "",
    ): Resource<Unit> = try {
        require(amount > 0) { "Enter an amount greater than zero." }
        val now = System.currentTimeMillis()
        val txn = Transaction(
            bookingId = bookingId,
            customerId = customerId,
            customerName = customerName,
            type = type,
            amount = amount,
            paymentMethod = method,
            transactionDate = date,
            note = note,
            createdAt = now,
        )
        scope.transactions().add(txn).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    /** Corrects a transaction's amount / method / date / note (e.g. a wrong amount). */
    suspend fun updateTransaction(
        id: String,
        amount: Double,
        method: PaymentMethod,
        date: Long,
        note: String,
    ): Resource<Unit> = try {
        require(amount > 0) { "Enter an amount greater than zero." }
        scope.transactions().document(id).update(
            mapOf(
                "amount" to amount,
                "paymentMethod" to method,
                "transactionDate" to date,
                "note" to note,
            ),
        ).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    /** Removes a single transaction from the booking's history. */
    suspend fun deleteTransaction(id: String): Resource<Unit> = try {
        scope.transactions().document(id).delete().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }
}
