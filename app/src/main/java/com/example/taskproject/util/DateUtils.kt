package com.example.taskproject.util

import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Utilitaires de formatage et manipulation de dates (timestamps en ms).
 * Tous les formats sont en français (Locale.FRANCE).
 */
object DateUtils {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE) // pour les échanges avec la DB

    // Affichage court "12/05/2026"
    fun formatDate(timestamp: Long): String =
        dateFormat.format(Date(timestamp))

    // Affichage avec heure "12/05/2026 14:30"
    fun formatDateTime(timestamp: Long): String =
        dateTimeFormat.format(Date(timestamp))

    // Affichage relatif type "il y a 3 h" — passé à 7 jours bascule sur la date absolue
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

    // true si la date d'échéance est dans le passé (ticket en retard)
    fun isOverdue(timestamp: Long): Boolean = timestamp < System.currentTimeMillis()

    // Parse une date ISO "2026-05-12" → timestamp ms (pour le date picker)
    fun parseIsoDate(dateStr: String): Long? = try {
        isoFormat.parse(dateStr)?.time
    } catch (e: Exception) { null }

    fun toIsoDate(timestamp: Long): String = isoFormat.format(Date(timestamp))

    // Début de journée (00:00:00.000) — utilisé pour filtrer par jour dans le calendrier
    fun startOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        return cal.timeInMillis
    }

    // Fin de journée (23:59:59.999)
    fun endOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp; set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999) }
        return cal.timeInMillis
    }

    // Clé unique pour regrouper les tickets par jour dans la vue calendrier ("2026-05-12")
    fun calendarKey(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return "${cal.get(Calendar.YEAR)}-${String.format("%02d", cal.get(Calendar.MONTH)+1)}-${String.format("%02d", cal.get(Calendar.DAY_OF_MONTH))}"
    }
}
