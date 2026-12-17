package com.shena.mybookings.data.repository

import com.google.firebase.firestore.Query
import com.shena.mybookings.data.model.Invoice
import com.shena.mybookings.data.remote.UserScope
import com.shena.mybookings.data.remote.snapshotsAsFlow
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.friendlyMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InvoiceRepository @Inject constructor(
    private val scope: UserScope,
) {
    fun invoicesFlow(): Flow<List<Invoice>> =
        if (scope.uid == null) flowOf(emptyList())
        else scope.invoices().orderBy("generatedAt", Query.Direction.DESCENDING)
            .snapshotsAsFlow<Invoice>()

    suspend fun getForBooking(bookingId: String): Invoice? = runCatching {
        scope.invoices().whereEqualTo("bookingId", bookingId)
            .orderBy("generatedAt", Query.Direction.DESCENDING)
            .limit(1).get().await().documents.firstOrNull()?.toObject(Invoice::class.java)
    }.getOrNull()

    /** Persists a generated invoice record and returns its stored invoice number. */
    suspend fun saveInvoice(invoice: Invoice): Resource<Invoice> = try {
        val number = invoice.invoiceNumber.ifBlank { nextInvoiceNumber() }
        val toSave = invoice.copy(invoiceNumber = number, generatedAt = System.currentTimeMillis())
        val ref = scope.invoices().add(toSave).await()
        Resource.Success(toSave.copy(id = ref.id))
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    private suspend fun nextInvoiceNumber(): String {
        val count = runCatching { scope.invoices().get().await().size() }.getOrDefault(0)
        val today = LocalDate.now()
        val ym = "%04d%02d".format(today.year, today.monthValue)
        return "INV-$ym-%04d".format(count + 1)
    }
}
