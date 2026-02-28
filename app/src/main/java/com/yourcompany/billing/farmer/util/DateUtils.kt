package com.yourcompany.billing.farmer.util

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())

    fun toEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return TimeUnit.MILLISECONDS.toDays(calendar.timeInMillis)
    }

    fun toDisplayDate(context: Context, epochDay: Long): String {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val dateFormat = SimpleDateFormat("dd MMM yyyy", locale)
        return dateFormat.format(epochDay * MILLIS_PER_DAY)
    }

    fun toYearMonthDay(epochDay: Long): Triple<Int, Int, Int> {
        val calendar = Calendar.getInstance().apply { timeInMillis = epochDay * MILLIS_PER_DAY }
        return Triple(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun daysBetween(startEpochDay: Long, endEpochDay: Long): Long {
        return (endEpochDay - startEpochDay).coerceAtLeast(0L)
    }
}

