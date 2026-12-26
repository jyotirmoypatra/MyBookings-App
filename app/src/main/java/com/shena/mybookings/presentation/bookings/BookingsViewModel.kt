package com.shena.mybookings.presentation.bookings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.BookingWithFinancials
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.TransactionRepository
import com.shena.mybookings.domain.Financials
import com.shena.mybookings.util.epochToLocalDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** A cross-status view used to drill in from the dashboard. */
enum class BookingView(val label: String) {
    ALL("All"),
    TODAY("Today's bookings"),
    UPCOMING("Upcoming bookings"),
    PENDING_PAYMENT("Pending payments"),
}

/** null status = "All". */
data class BookingsFilter(
    val status: BookingStatus? = null,
    val view: BookingView = BookingView.ALL,
    val query: String = "",
)

data class BookingsUi(
    val list: List<BookingWithFinancials> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class BookingsViewModel @Inject constructor(
    private val bookingRepo: BookingRepository,
    private val transactionRepo: TransactionRepository,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val _filter = MutableStateFlow(initialFilter(savedState["view"]))
    val filter = _filter.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()

    // Picking a status chip clears any dashboard view, and vice-versa, so filters stay predictable.
    fun setStatus(status: BookingStatus?) { _filter.value = _filter.value.copy(status = status, view = BookingView.ALL) }
    fun setView(view: BookingView) { _filter.value = _filter.value.copy(view = view, status = null) }
    fun setQuery(q: String) { _filter.value = _filter.value.copy(query = q) }

    /** Pull-to-refresh: force a fresh server fetch; the live flows then re-emit. */
    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            runCatching {
                bookingRepo.refresh()
                transactionRepo.refresh()
            }
            _refreshing.value = false
        }
    }

    val bookings = combine(
        bookingRepo.bookingsFlow(),
        transactionRepo.transactionsFlow(),
        _filter,
    ) { bookings, txns, filter ->
        val today = LocalDate.now()
        val list = Financials.withFinancials(bookings, txns)
            .filter { bf ->
                val b = bf.booking
                val statusOk = filter.status == null || b.status == filter.status
                val viewOk = when (filter.view) {
                    BookingView.ALL -> true
                    BookingView.TODAY ->
                        b.status != BookingStatus.CANCELLED && epochToLocalDate(b.bookingDate) == today
                    BookingView.UPCOMING ->
                        b.status != BookingStatus.CANCELLED && b.status != BookingStatus.COMPLETED &&
                            !epochToLocalDate(b.bookingDate).isBefore(today)
                    BookingView.PENDING_PAYMENT ->
                        b.status != BookingStatus.CANCELLED && bf.pending > 0
                }
                val queryOk = filter.query.isBlank() ||
                    b.customerName.contains(filter.query, ignoreCase = true) ||
                    b.customerPhone.contains(filter.query) ||
                    b.serviceLabel.contains(filter.query, ignoreCase = true)
                statusOk && viewOk && queryOk
            }
            .sortedByDescending { it.booking.bookingDate }
        BookingsUi(list = list, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookingsUi())

    private fun initialFilter(arg: String?): BookingsFilter = when (arg) {
        "TODAY" -> BookingsFilter(view = BookingView.TODAY)
        "UPCOMING" -> BookingsFilter(view = BookingView.UPCOMING)
        "PENDING_PAYMENT" -> BookingsFilter(view = BookingView.PENDING_PAYMENT)
        "PENDING" -> BookingsFilter(status = BookingStatus.PENDING)
        "CONFIRMED" -> BookingsFilter(status = BookingStatus.CONFIRMED)
        "COMPLETED" -> BookingsFilter(status = BookingStatus.COMPLETED)
        "CANCELLED" -> BookingsFilter(status = BookingStatus.CANCELLED)
        else -> BookingsFilter()
    }
}
