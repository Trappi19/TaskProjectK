package com.example.taskproject.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.taskproject.data.model.Reminder
import com.example.taskproject.data.model.ReminderType
import com.example.taskproject.receivers.ReminderReceiver

/**
 * Planifie des alarmes exactes Android pour déclencher les rappels PUSH à la bonne heure.
 * Complète ReminderWorker (périodique) pour les rappels précis à l'heure définie par l'user.
 * Nécessite la permission SCHEDULE_EXACT_ALARM sur Android 12+.
 */
object ReminderScheduler {

    // Planifie toutes les alarmes de type PUSH (les EMAIL sont gérés côté serveur)
    fun scheduleAll(context: Context, reminders: List<Reminder>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        reminders
            .filter { it.type == ReminderType.PUSH }
            .forEach { reminder -> schedule(context, alarmManager, reminder) }
    }

    private fun schedule(context: Context, alarmManager: AlarmManager, reminder: Reminder) {
        // L'intent va déclencher ReminderReceiver avec l'ID du rappel et du ticket
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderReceiver.EXTRA_TICKET_ID, reminder.ticketId)
        }

        // hashCode() de l'ID String sert de requestCode unique pour le PendingIntent
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Android 12+ : vérifier la permission avant de tenter setExact()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) return
        }

        // RTC_WAKEUP = réveille l'appareil si nécessaire à l'heure exacte
        alarmManager.setExact(
            AlarmManager.RTC_WAKEUP,
            reminder.reminderDate,
            pendingIntent
        )
    }

    // Annule une alarme par son ID (ex: quand l'user supprime un rappel)
    fun cancel(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        // FLAG_NO_CREATE : retourne null si le PendingIntent n'existe pas (pas d'alarme à annuler)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let { alarmManager.cancel(it) }
    }
}
