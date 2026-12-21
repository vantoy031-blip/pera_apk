package com.example.utils

import com.example.data.prefs.DateFormatStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    fun formatDate(timestamp: Long, style: DateFormatStyle = DateFormatStyle.DD_MMM_YYYY): String {
        return SimpleDateFormat(style.pattern, Locale.US).format(Date(timestamp))
    }

    fun formatDateTime(timestamp: Long, style: DateFormatStyle = DateFormatStyle.DD_MMM_YYYY): String {
        val time = SimpleDateFormat("hh:mm a", Locale.US).format(Date(timestamp))
        return "${formatDate(timestamp, style)} • $time"
    }

    fun formatTodayHeader(): String {
        return SimpleDateFormat("EEEE, dd MMM yyyy", Locale.US).format(Date())
    }

    fun startOfToday(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfToday(): Long {
        return startOfToday() + 86_400_000L - 1L
    }

    fun startOfYesterday(): Long = startOfToday() - 86_400_000L

    fun startOfWeek(): Long {
        return Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.SATURDAY
            set(Calendar.DAY_OF_WEEK, Calendar.SATURDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis > System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, -7)
        }.timeInMillis
    }

    fun startOfMonth(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startOfLastMonth(): Long {
        return Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfLastMonth(): Long = startOfMonth() - 1L

    fun startOfYear(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun daysUntil(dueDate: Long): Long {
        val diff = dueDate - startOfToday()
        return diff / 86_400_000L
    }

    fun monthShortLabel(monthOffset: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MONTH, monthOffset)
        }
        return SimpleDateFormat("MMM", Locale.US).format(cal.time)
    }

    fun monthRange(monthOffset: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            add(Calendar.MONTH, monthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
            add(Calendar.MILLISECOND, -1)
        }
        return start.timeInMillis to end.timeInMillis
    }
}
