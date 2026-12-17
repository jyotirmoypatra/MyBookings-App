package com.shena.mybookings.presentation.bookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.BookingWithFinancials
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.TransactionRepository
import com.shena.mybookings.domain.Financials
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** null status = "All". */
data class BookingsFilter(val status: BookingStatus? = null, val query: String = "")

@HiltViewModel
class BookingsViewModel @Inject constructor(
    bookingRepo: BookingRepository,
    transactionRepo: TransactionRepository,
) : ViewModel() {

    private val _filter = MutableStateFlow(BookingsFilter())
    val filter = _filter.asStateFlow()

    fun setStatus(status: BookingStatus?) { _filter.value = _filter.value.copy(status = status) }
    fun setQuery(q: String) { _filter.value = _filter.value.copy(query = q) }

    val bookings = combine(
        bookingRepo.bookingsFlow(),
        transactionRepo.transactionsFlow(),
        _filter,
    ) { bookings, txns, filter ->
        Financials.withFinancials(bookings, txns)
            .filter { bf ->
                (filter.status == null || bf.booking.status == filter.status) &&
                    (filter.query.isBlank() ||
                        bf.booking.customerName.contains(filter.query, ignoreCase = true) ||
                        bf.booking.customerPhone.contains(filter.query) ||
                        bf.booking.serviceLabel.contains(filter.query, ignoreCase = true))
            }
            .sortedByDescending { it.booking.bookingDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<BookingWithFinancials>())
}
