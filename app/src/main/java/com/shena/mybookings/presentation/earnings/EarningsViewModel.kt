package com.shena.mybookings.presentation.earnings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.Transaction
import com.shena.mybookings.data.model.TransactionType
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.TransactionRepository
import com.shena.mybookings.domain.Financials
import com.shena.mybookings.presentation.components.BarEntry
import com.shena.mybookings.util.epochToLocalDate
import com.shena.mybookings.util.localDateToEpoch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

enum class EarningsPeriod(val label: String) {
    TODAY("Today"), YESTERDAY("Yesterday"), THIS_WEEK("This week"),
    THIS_MONTH("This month"), PREV_MONTH("Previous month"), CUSTOM("Custom")
}

data class PeriodSelection(
    val period: EarningsPeriod = EarningsPeriod.THIS_MONTH,
    val customStart: Long = localDateToEpoch(LocalDate.now().minusDays(7)),
    val customEnd: Long = localDateToEpoch(LocalDate.now()),
)

data class EarningsState(
    val rangeLabel: String = "",
    val collections: Double = 0.0,
    val received: Double = 0.0,
    val advances: Double = 0.0,
    val additional: Double = 0.0,
    val refunds: Double = 0.0,
    val todaysEarnings: Double = 0.0,
    val thisMonthEarnings: Double = 0.0,
    val pendingPayments: Double = 0.0,
    val dailyChart: List<BarEntry> = emptyList(),
    val monthlyChart: List<BarEntry> = emptyList(),
    val statement: List<Transaction> = emptyList(),
)

@HiltViewModel
class EarningsViewModel @Inject constructor(
    bookingRepo: BookingRepository,
    transactionRepo: TransactionRepository,
) : ViewModel() {

    private val _selection = MutableStateFlow(PeriodSelection())
    val selection = _selection.asStateFlow()

    fun setPeriod(p: EarningsPeriod) { _selection.value = _selection.value.copy(period = p) }
    fun setCustomRange(start: Long, end: Long) {
        _selection.value = _selection.value.copy(period = EarningsPeriod.CUSTOM, customStart = start, customEnd = end)
    }

    val state = combine(
        bookingRepo.bookingsFlow(),
        transactionRepo.transactionsFlow(),
        _selection,
    ) { bookings, txns, sel ->
        val (start, end, label) = resolveRange(sel)
        val inRange = txns.filter { it.transactionDate in start..end }

        val today = LocalDate.now()
        val monthStart = localDateToEpoch(today.withDayOfMonth(1))
        val todayStart = localDateToEpoch(today)
        val withFin = Financials.withFinancials(bookings, txns)

        EarningsState(
            rangeLabel = label,
            collections = Financials.netCollections(inRange),
            received = Financials.totalReceived(inRange),
            advances = inRange.filter { it.type == TransactionType.ADVANCE }.sumOf { it.amount },
            additional = inRange.filter { it.type == TransactionType.ADDITIONAL }.sumOf { it.amount },
            refunds = Financials.totalRefunds(inRange),
            todaysEarnings = Financials.netCollections(txns.filter { it.transactionDate >= todayStart }),
            thisMonthEarnings = Financials.netCollections(txns.filter { it.transactionDate >= monthStart }),
            pendingPayments = Financials.totalPending(withFin),
            dailyChart = buildDailyChart(txns),
            monthlyChart = buildMonthlyChart(txns),
            statement = inRange.sortedByDescending { it.transactionDate },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EarningsState())

    private fun resolveRange(sel: PeriodSelection): Triple<Long, Long, String> {
        val today = LocalDate.now()
        val endOfDay = { d: LocalDate -> localDateToEpoch(d) + 86_399_999L }
        return when (sel.period) {
            EarningsPeriod.TODAY -> Triple(localDateToEpoch(today), endOfDay(today), "Today")
            EarningsPeriod.YESTERDAY -> {
                val y = today.minusDays(1)
                Triple(localDateToEpoch(y), endOfDay(y), "Yesterday")
            }
            EarningsPeriod.THIS_WEEK -> {
                val start = today.minusDays((today.dayOfWeek.value % 7).toLong())
                Triple(localDateToEpoch(start), endOfDay(today), "This week")
            }
            EarningsPeriod.THIS_MONTH -> {
                val start = today.withDayOfMonth(1)
                Triple(localDateToEpoch(start), endOfDay(today), "This month")
            }
            EarningsPeriod.PREV_MONTH -> {
                val prev = YearMonth.from(today).minusMonths(1)
                Triple(localDateToEpoch(prev.atDay(1)), endOfDay(prev.atEndOfMonth()), "Previous month")
            }
            EarningsPeriod.CUSTOM -> {
                val s = epochToLocalDate(sel.customStart)
                val e = epochToLocalDate(sel.customEnd)
                val fmt = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
                Triple(localDateToEpoch(s), endOfDay(e), "${s.format(fmt)} – ${e.format(fmt)}")
            }
        }
    }

    private fun buildDailyChart(txns: List<Transaction>): List<BarEntry> {
        val today = LocalDate.now()
        val fmt = DateTimeFormatter.ofPattern("dd", Locale.ENGLISH)
        return (6 downTo 0).map { back ->
            val day = today.minusDays(back.toLong())
            val start = localDateToEpoch(day)
            val end = start + 86_399_999L
            val net = txns.filter { it.transactionDate in start..end }.sumOf { it.signedAmount }
            BarEntry(day.format(fmt), net.toFloat().coerceAtLeast(0f))
        }
    }

    private fun buildMonthlyChart(txns: List<Transaction>): List<BarEntry> {
        val thisMonth = YearMonth.now()
        val fmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
        return (5 downTo 0).map { back ->
            val ym = thisMonth.minusMonths(back.toLong())
            val start = localDateToEpoch(ym.atDay(1))
            val end = localDateToEpoch(ym.atEndOfMonth()) + 86_399_999L
            val net = txns.filter { it.transactionDate in start..end }.sumOf { it.signedAmount }
            BarEntry(ym.atDay(1).format(fmt), net.toFloat().coerceAtLeast(0f))
        }
    }
}
