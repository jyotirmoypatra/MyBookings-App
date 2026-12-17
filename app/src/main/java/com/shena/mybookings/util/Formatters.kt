package com.shena.mybookings.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
private val DATE_SHORT_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
private val DAY_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)
private val MONTH_FMT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
private val TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)

fun currencySymbol(code: String?): String =
    CURRENCY_SYMBOLS[code ?: AppDefaults.DEFAULT_CURRENCY] ?: (code ?: "₹")

/** Formats money with the currency symbol and grouped thousands, e.g. ₹3,000 or $1,250.50 */
fun formatMoney(amount: Double, currencyCode: String? = AppDefaults.DEFAULT_CURRENCY): String {
    val symbol = currencySymbol(currencyCode)
    val rounded = (amount * 100).roundToLong() / 100.0
    val negative = rounded < 0
    val absVal = abs(rounded)
    val whole = absVal.toLong()
    val fraction = ((absVal - whole) * 100).roundToLong()
    val grouped = groupThousands(whole)
    val body = if (fraction == 0L) grouped else "$grouped.${fraction.toString().padStart(2, '0')}"
    return (if (negative) "-" else "") + "$symbol$body"
}

private fun groupThousands(value: Long): String {
    val s = value.toString()
    if (s.length <= 3) return s
    val sb = StringBuilder()
    var count = 0
    for (i in s.indices.reversed()) {
        sb.append(s[i])
        count++
        if (count % 3 == 0 && i != 0) sb.append(',')
    }
    return sb.reverse().toString()
}

fun epochToLocalDate(epochMillis: Long): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

fun localDateToEpoch(date: LocalDate): Long =
    date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun formatDate(epochMillis: Long): String = epochToLocalDate(epochMillis).format(DATE_FMT)
fun formatDateShort(epochMillis: Long): String = epochToLocalDate(epochMillis).format(DATE_SHORT_FMT)
fun formatDay(epochMillis: Long): String = epochToLocalDate(epochMillis).format(DAY_FMT)
fun formatMonth(epochMillis: Long): String = epochToLocalDate(epochMillis).format(MONTH_FMT)

/** minutesOfDay is minutes since midnight (0..1439). */
fun formatTime(minutesOfDay: Int): String =
    LocalTime.of((minutesOfDay / 60).coerceIn(0, 23), (minutesOfDay % 60).coerceIn(0, 59)).format(TIME_FMT)

fun LocalDate.toEpoch(): Long = localDateToEpoch(this)
