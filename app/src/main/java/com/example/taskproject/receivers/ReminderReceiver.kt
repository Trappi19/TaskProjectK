package com.example.taskproject.receivers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.taskproject.MainActivity
import com.example.taskproject.R
import com.example.taskproject.workers.ReminderWorker

/**
 * BroadcastReceiver déclenché par les alarmes exactes planifiées par ReminderScheduler.
 * Reçoit l'ID du rappel et du ticket, puis affiche la notification push.
 * Déclaré dans AndroidManifest.xml avec <receiver>.
 */
class ReminderReceiver : BroadcastReceiver() {

    companion object {
        // Clés des extras passés dans l'Intent par ReminderScheduler
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_TICKET_ID = "ticket_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val ticketId = intent.getStringExtra(EXTRA_TICKET_ID) ?: ""

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Canal obligatoire Android 8+ — idempotent (safe à appeler plusieurs fois)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ReminderWorker.CHANNEL_ID,
                ReminderWorker.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Rappels pour vos tickets TaskProject"
            }
            nm.createNotificationChannel(channel)
        }

        // Tap → ouvre MainActivity avec l'ID du ticket pour navigation directe
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("ticketId", ticketId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            reminderId.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderWorker.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Rappel de ticket")
            .setContentText("Vous avez un rappel pour le ticket #$ticketId")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        // ID unique basé sur le rappel pour éviter d'écraser d'autres notifs
        nm.notify(reminderId.hashCode(), notification)
    }
}
