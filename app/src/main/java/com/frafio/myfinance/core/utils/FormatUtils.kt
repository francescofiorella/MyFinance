package com.frafio.myfinance.core.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.sql.Timestamp
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Currency
import java.util.Locale
import kotlin.math.round
import kotlin.math.roundToInt

var activeCurrencyCode by mutableStateOf("EUR")

fun doubleToString(double: Double): String {
    val locale = Locale.UK
    val nf = NumberFormat.getInstance(locale)
    val formatter = nf as DecimalFormat
    formatter.applyPattern("########0.00")

    return formatter.format(double)
}

fun doubleToStringWithoutDecimals(double: Double): String {
    val locale = Locale.UK
    val nf = NumberFormat.getInstance(locale)
    val formatter = nf as DecimalFormat
    formatter.applyPattern("########0")

    return formatter.format(double)
}

fun doubleToPrice(double: Double): String {
    val currency = Currency.getInstance(activeCurrencyCode)
    val symbol = currency.getSymbol(getLocaleFromCurrency(activeCurrencyCode))
    return "$symbol ${doubleToString(double)}"
}

fun doubleToPriceWithoutDecimals(double: Double): String {
    val currency = Currency.getInstance(activeCurrencyCode)
    val symbol = currency.getSymbol(getLocaleFromCurrency(activeCurrencyCode))
    return "$symbol ${doubleToStringWithoutDecimals(double)}"
}

// A fraction as a whole percentage, e.g. 0.123 -> "12%".
fun doubleToPercent(fraction: Double): String = "${(fraction * 100).roundToInt()}%"

// The month and year in the device language, capitalized, e.g. "May 2024".
fun monthToString(month: LocalDate): String =
    month.format(DateTimeFormatter.ofPattern("MMMM uuuu")).replaceFirstChar {
        if (it.isLowerCase()) it.titlecase() else it.toString()
    }

// The month alone in the device language, capitalized, e.g. "May".
fun monthNameToString(month: LocalDate): String =
    month.format(DateTimeFormatter.ofPattern("MMMM")).replaceFirstChar {
        if (it.isLowerCase()) it.titlecase() else it.toString()
    }

// Two months as a short range in the device language, e.g. "Jun 2023 – May 2024".
fun monthRangeToString(from: LocalDate, to: LocalDate): String {
    val formatter = DateTimeFormatter.ofPattern("MMM uuuu")
    return listOf(from, to).joinToString(" – ") { month ->
        month.format(formatter).replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

// Two days as a short range in the device language, sharing month and year when they can,
// e.g. "12 Aug 2025", "12–19 Aug 2025", "3 Feb – 18 Aug 2025", "20 Dec 2024 – 5 Jan 2025".
fun dateRangeToString(first: LocalDate, last: LocalDate): String {
    fun format(date: LocalDate, pattern: String): String =
        date.format(DateTimeFormatter.ofPattern(pattern)).split(" ").joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    return when {
        first == last -> format(last, "d MMM uuuu")
        first.year == last.year && first.month == last.month -> "${first.dayOfMonth}–${format(last, "d MMM uuuu")}"
        first.year == last.year -> "${format(first, "d MMM")} – ${format(last, "d MMM uuuu")}"
        else -> "${format(first, "d MMM uuuu")} – ${format(last, "d MMM uuuu")}"
    }
}

fun dateToString(dayOfMonth: Int?, month: Int?, year: Int?): String? {
    var formattedDate: String? = null
    dayOfMonth?.let {
        month?.let {
            year?.let {
                val dayString = if (dayOfMonth < 10) "0$dayOfMonth" else dayOfMonth.toString()
                val monthString = if (month < 10) "0$month" else month.toString()
                formattedDate = "$dayString/$monthString/$year"
            }
        }
    }

    return formattedDate
}

@Suppress("UNUSED")
fun dateToString(date: LocalDate?): String? {
    var formattedDate: String? = null
    date?.let {
        val dayString =
            if (date.dayOfMonth < 10) "0${date.dayOfMonth}" else date.dayOfMonth.toString()
        val monthString =
            if (date.monthValue < 10) "0${date.monthValue}" else date.monthValue.toString()
        formattedDate = "$dayString/$monthString/${date.year}"
    }

    return formattedDate
}

fun dateToExtendedString(dayOfMonth: Int?, month: Int?, year: Int?): String? {
    var formattedDate: String? = null
    dayOfMonth?.let {
        month?.let {
            year?.let {
                val locale = Locale.getDefault()
                val date = LocalDate.of(year, month, dayOfMonth)
                val dayString = if (dayOfMonth < 10) "0$dayOfMonth" else dayOfMonth.toString()
                val monthString = date.month.getDisplayName(TextStyle.SHORT, locale)
                    .replaceFirstChar { it.uppercase() }
                formattedDate = "$dayString $monthString $year"
            }
        }
    }

    return formattedDate
}

fun dateToExtendedString(date: LocalDate?): String? {
    var formattedDate: String? = null
    date?.let {
        val locale = Locale.getDefault()
        val dayString =
            if (date.dayOfMonth < 10) "0${date.dayOfMonth}" else date.dayOfMonth.toString()
        val monthString = date.month.getDisplayName(TextStyle.SHORT, locale)
            .replaceFirstChar { it.uppercase() }
        formattedDate = "$dayString $monthString ${date.year}"
    }

    return formattedDate
}

@Suppress("UNUSED")
fun timeToString(hour: Int?, minute: Int?): String? {
    var formattedTime: String? = null
    hour?.let {
        minute?.let {
            val hourString = if (hour < 10) "0$hour" else hour.toString()
            val minuteString = if (minute < 10) "0$minute" else minute.toString()
            formattedTime = "$hourString:$minuteString"
        }
    }
    return formattedTime
}

@Suppress("UNUSED")
fun Double.round(decimals: Int): Double {
    var multiplier = 1.0f
    repeat(decimals) { multiplier *= 10 }
    return round(this * multiplier) / multiplier
}

fun Long.toUTCLocalDateTime(): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.ofOffset("UTC", ZoneOffset.UTC))

fun dateToUTCTimestamp(year: Int, month: Int, day: Int): Long {
    val localDate = LocalDate.of(year, month, day)
    val instant = localDate.atStartOfDay().toInstant(ZoneOffset.UTC)
    return Timestamp.from(instant).time
}

fun dateToUTCTimestamp(date: LocalDate): Long {
    val instant = date.atStartOfDay().toInstant(ZoneOffset.UTC)
    return Timestamp.from(instant).time
}

fun currentTimestampUTC(): Long = System.currentTimeMillis()

fun currentDeleteAtUTC(): Long {
    val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    calendar.add(java.util.Calendar.DAY_OF_YEAR, 30)
    return calendar.timeInMillis
}

fun String.capitalizeWords(): String = lowercase().split(" ").joinToString(" ") { word ->
    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

fun getLocaleFromCurrency(currencyCode: String): Locale {
    val countryCode = currencyCode.take(2)

    return when (currencyCode) {
        "EUR" -> Locale.GERMANY
        "FRF" -> Locale.FRANCE
        else -> Locale.getAvailableLocales().firstOrNull { locale ->
            locale.country.equals(countryCode, ignoreCase = true)
        } ?: Locale.US
    }
}