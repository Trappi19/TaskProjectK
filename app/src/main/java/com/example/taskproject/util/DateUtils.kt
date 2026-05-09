package com.example.taskproject.util

import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

object DateUtils {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE)

    fun formatDate(timestamp: Long): String =
        dateFormat.format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String =
        dateTimeFormat.format(Date(timestamp))

    fun formatRelative(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        return when {
            diff < TimeUnit.MINUTES.toMillis(1) -> "il y a quelques secondes"
            diff < TimeUnit.HOURS.toMillis(1) -> "il y a ${TimeUnit.MILLISECONDS.toMinutes(diff)} min"
            diff < TimeUnit.DAYS.toMillis(1) -> "il y a ${TimeUnit.MILLISECONDS.toHours(diff)} h"
            diff < TimeUnit.DAYS.toMillis(7) -> "il y a ${TimeUnit.MILLISECONDS.toDays(diff)} j"
            else -> formatDate(timestamp)
        }
    }

    fun isOverdue(timestamp: Long): Boolean = timestamp < System.currentTimeMillis()

    fun parseIsoDate(dateStr: String): Long? = try {
        isoFormat.parse(dateStr)?.time
    } catch (e: Exception) { null }

    fun toIsoDate(timestamp: Long): String = isoFormat.format(Date(timestamp))

    fun startOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        return cal.timeInMillis
    }

    fun endOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp; set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999) }
        return cal.timeInMillis
    }

    fun calendarKey(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return "${cal.get(Calendar.YEAR)}-${String.format("%02d", cal.get(Calendar.MONTH)+1)}-${String.format("%02d", cal.get(Calendar.DAY_OF_MONTH))}"
    }
}
