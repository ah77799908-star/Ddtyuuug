package com.example.util

import com.example.data.DAY_MS
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val latinLocale = Locale.US

fun formatDateAr(epochMs: Long): String {
    if (epochMs <= 0L) return "غير محدد"
    val fmt = SimpleDateFormat("dd/MM/yyyy", latinLocale)
    return fmt.format(Date(epochMs))
}

fun formatNumber(value: Double, decimals: Int = 1): String {
    val pattern = if (decimals <= 0) "#,##0" else "#,##0." + "#".repeat(decimals)
    return DecimalFormat(pattern, DecimalFormatSymbols(latinLocale)).format(value)
}

fun formatCurrency(amount: Double): String = "${formatNumber(amount, 0)} ج.م"

fun daysFromToday(targetMs: Long): Long {
    if (targetMs <= 0L) return 0L
    val nowDayStart = startOfDayMs(System.currentTimeMillis())
    val targetDayStart = startOfDayMs(targetMs)
    return Math.round((targetDayStart - nowDayStart).toDouble() / DAY_MS.toDouble())
}

fun relativeDaysAr(targetMs: Long): String {
    if (targetMs <= 0L) return "غير محدد"
    val diff = daysFromToday(targetMs)
    return when {
        diff < -1 -> "متأخر ${abs(diff)} يوم"
        diff == -1L -> "متأخر أمس"
        diff == 0L -> "اليوم"
        diff == 1L -> "غداً"
        diff == 2L -> "بعد يومين"
        diff in 3..10 -> "بعد $diff أيام"
        else -> "بعد $diff يوم"
    }
}

fun ageMonthsAr(birthDateMs: Long): String {
    if (birthDateMs <= 0L) return "-"
    val days = ((System.currentTimeMillis() - birthDateMs) / DAY_MS).coerceAtLeast(0)
    return when {
        days < 30 -> "$days يوم"
        days < 365 -> "${days / 30} شهر"
        else -> {
            val years = days / 365
            val months = (days % 365) / 30
            if (months == 0L) "$years سنة" else "$years س / $months ش"
        }
    }
}

fun startOfDayMs(epochMs: Long): Long {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = epochMs
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun addDaysLocal(epochMs: Long, days: Int): Long {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = startOfDayMs(epochMs)
    cal.add(java.util.Calendar.DAY_OF_MONTH, days)
    return cal.timeInMillis
}

fun localToUtcMidnight(localMs: Long): Long {
    val localCal = java.util.Calendar.getInstance()
    localCal.timeInMillis = localMs
    val utcCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    utcCal.clear()
    utcCal.set(
        localCal.get(java.util.Calendar.YEAR),
        localCal.get(java.util.Calendar.MONTH),
        localCal.get(java.util.Calendar.DAY_OF_MONTH),
        0, 0, 0
    )
    return utcCal.timeInMillis
}

fun utcMidnightToLocalStartOfDay(utcMs: Long): Long {
    val utcCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    utcCal.timeInMillis = utcMs
    val localCal = java.util.Calendar.getInstance()
    localCal.clear()
    localCal.set(
        utcCal.get(java.util.Calendar.YEAR),
        utcCal.get(java.util.Calendar.MONTH),
        utcCal.get(java.util.Calendar.DAY_OF_MONTH),
        0, 0, 0
    )
    return localCal.timeInMillis
}

fun isSameDay(aMs: Long, bMs: Long): Boolean = startOfDayMs(aMs) == startOfDayMs(bMs)

fun dayNameAr(epochMs: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = epochMs
    return when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
        java.util.Calendar.SATURDAY -> "السبت"
        java.util.Calendar.SUNDAY -> "الأحد"
        java.util.Calendar.MONDAY -> "الاثنين"
        java.util.Calendar.TUESDAY -> "الثلاثاء"
        java.util.Calendar.WEDNESDAY -> "الأربعاء"
        java.util.Calendar.THURSDAY -> "الخميس"
        java.util.Calendar.FRIDAY -> "الجمعة"
        else -> ""
    }
}

fun dayNumberAr(epochMs: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = epochMs
    return "${cal.get(java.util.Calendar.DAY_OF_MONTH)}/${cal.get(java.util.Calendar.MONTH) + 1}"
}

fun weekDaysFrom(anchorMs: Long): List<Long> {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = startOfDayMs(anchorMs)
    // Start week on Saturday (Arabic farm week standard)
    val dow = cal.get(java.util.Calendar.DAY_OF_WEEK)
    val daysSinceSat = (dow - java.util.Calendar.SATURDAY + 7) % 7
    cal.add(java.util.Calendar.DAY_OF_MONTH, -daysSinceSat)
    return List(7) { offset ->
        val dayCal = cal.clone() as java.util.Calendar
        dayCal.add(java.util.Calendar.DAY_OF_MONTH, offset)
        dayCal.timeInMillis
    }
}
