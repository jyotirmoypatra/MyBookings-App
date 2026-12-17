package com.shena.mybookings.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.BookingWithFinancials
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.TransactionRepository
import com.shena.mybookings.domain.Financials
import com.shena.mybookings.util.epochToLocalDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    bookingRepo: BookingRepository,
    transactionRepo: TransactionRepository,
) : ViewModel() {

    /** Bookings grouped by the local date of the booking. */
    val byDate = combine(
        bookingRepo.bookingsFlow(),
        transactionRepo.transactionsFlow(),
    ) { bookings, txns ->
        Financials.withFinancials(bookings, txns)
            .groupBy { epochToLocalDate(it.booking.bookingDate) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap<LocalDate, List<BookingWithFinancials>>())
}
