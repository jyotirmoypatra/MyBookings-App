package com.shena.mybookings.presentation.invoice

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.BusinessSnapshot
import com.shena.mybookings.data.model.CustomerSnapshot
import com.shena.mybookings.data.model.FinancialSnapshot
import com.shena.mybookings.data.model.Invoice
import com.shena.mybookings.data.model.TransactionType
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.InvoiceRepository
import com.shena.mybookings.data.repository.TransactionRepository
import com.shena.mybookings.data.repository.UserRepository
import com.shena.mybookings.domain.invoice.InvoiceRenderer
import com.shena.mybookings.util.AppDefaults
import com.shena.mybookings.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class InvoiceUiState(
    val loading: Boolean = true,
    val invoice: Invoice? = null,
    val preview: Bitmap? = null,
    val error: String? = null,
)

@HiltViewModel
class InvoiceViewModel @Inject constructor(
    private val bookingRepo: BookingRepository,
    private val transactionRepo: TransactionRepository,
    private val userRepo: UserRepository,
    private val invoiceRepo: InvoiceRepository,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val bookingId: String = savedState["bookingId"] ?: ""

    private val _state = MutableStateFlow(InvoiceUiState())
    val state = _state.asStateFlow()

    init { build() }

    private fun build() {
        viewModelScope.launch {
            val booking = bookingRepo.getBooking(bookingId)
            if (booking == null) {
                _state.update { it.copy(loading = false, error = "Booking not found") }
                return@launch
            }
            val txns = transactionRepo.getForBookingOnce(bookingId)
            val profile = userRepo.getProfileOnce()

            val advance = txns.filter { it.type == TransactionType.ADVANCE }.sumOf { it.amount }
            val additional = txns.filter { it.type == TransactionType.ADDITIONAL }.sumOf { it.amount }
            val refunded = txns.filter { it.type == TransactionType.REFUND }.sumOf { it.amount }
            val received = advance + additional
            val balance = (booking.totalPrice - (received - refunded)).coerceAtLeast(0.0)

            val financial = FinancialSnapshot(
                totalPrice = booking.totalPrice,
                advancePaid = advance,
                additionalPaid = additional,
                refunded = refunded,
                totalReceived = received,
                remainingBalance = balance,
            )
            val business = BusinessSnapshot(
                businessName = profile?.businessName?.ifBlank { AppDefaults.BRAND_NAME } ?: AppDefaults.BRAND_NAME,
                artistName = profile?.artistName ?: "",
                businessPhone = profile?.businessPhone ?: "",
                businessAddress = profile?.businessAddress ?: "",
                businessLogo = profile?.businessLogo ?: "",
                currency = profile?.currency ?: AppDefaults.DEFAULT_CURRENCY,
            )
            val draft = Invoice(
                bookingId = bookingId,
                businessSnapshot = business,
                customerSnapshot = CustomerSnapshot(booking.customerName, booking.customerPhone, booking.customerAddress),
                serviceSnapshot = booking.serviceList.firstOrNull() ?: booking.serviceSnapshot,
                services = booking.serviceList,
                financialSnapshot = financial,
                bookingDate = booking.bookingDate,
                bookingTimeMinutes = booking.bookingTimeMinutes,
            )

            // Persist the invoice record (preserves business + financial snapshot at generation time).
            val saved = when (val r = invoiceRepo.saveInvoice(draft)) {
                is Resource.Success -> r.data
                else -> draft.copy(invoiceNumber = "INV-DRAFT", generatedAt = System.currentTimeMillis())
            }
            val bitmap = withContext(Dispatchers.Default) { InvoiceRenderer.makeBitmap(saved) }
            _state.update { it.copy(loading = false, invoice = saved, preview = bitmap) }
        }
    }
}
