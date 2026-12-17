package com.shena.mybookings.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.BookingWithFinancials
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.UserProfile
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.TransactionRepository
import com.shena.mybookings.data.repository.UserRepository
import com.shena.mybookings.domain.Financials
import com.shena.mybookings.util.epochToLocalDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class DashboardState(
    val profile: UserProfile? = null,
    val todayCount: Int = 0,
    val upcomingCount: Int = 0,
    val pendingCount: Int = 0,
    val confirmedCount: Int = 0,
    val completedCount: Int = 0,
    val totalEarnings: Double = 0.0,
    val pendingPayments: Double = 0.0,
    val recentBookings: List<BookingWithFinancials> = emptyList(),
    val upcomingAppointments: List<BookingWithFinancials> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    userRepo: UserRepository,
    bookingRepo: BookingRepository,
    transactionRepo: TransactionRepository,
) : ViewModel() {

    val state = combine(
        userRepo.profileFlow(),
        bookingRepo.bookingsFlow(),
        transactionRepo.transactionsFlow(),
    ) { profile, bookings, txns ->
        val today = LocalDate.now()
        val withFin = Financials.withFinancials(bookings, txns)
        val active = withFin.filter { it.booking.status != BookingStatus.CANCELLED }

        DashboardState(
            profile = profile,
            todayCount = active.count { epochToLocalDate(it.booking.bookingDate) == today },
            upcomingCount = active.count {
                val d = epochToLocalDate(it.booking.bookingDate)
                !d.isBefore(today) && it.booking.status != BookingStatus.COMPLETED
            },
            pendingCount = withFin.count { it.booking.status == BookingStatus.PENDING },
            confirmedCount = withFin.count { it.booking.status == BookingStatus.CONFIRMED },
            completedCount = withFin.count { it.booking.status == BookingStatus.COMPLETED },
            totalEarnings = Financials.netCollections(txns),
            pendingPayments = Financials.totalPending(withFin),
            recentBookings = withFin.sortedByDescending { it.booking.createdAt }.take(5),
            upcomingAppointments = active
                .filter {
                    val d = epochToLocalDate(it.booking.bookingDate)
                    !d.isBefore(today) && it.booking.status != BookingStatus.COMPLETED
                }
                .sortedBy { it.booking.bookingDate + it.booking.bookingTimeMinutes * 60_000L }
                .take(5),
            recentTransactions = txns.sortedByDescending { it.transactionDate }.take(5),
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())
}
