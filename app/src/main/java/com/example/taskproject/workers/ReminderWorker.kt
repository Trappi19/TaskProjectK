package com.example.taskproject.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.example.taskproject.MainActivity
import com.example.taskproject.R
import com.example.taskproject.data.db.ReminderDao
import com.example.taskproject.util.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Worker périodique (toutes les 15 min) qui vérifie les rappels en attente en BDD
 * et envoie les notifications push correspondantes.
 * Nécessite une connexion réseau (pour accéder à MariaDB distante).
 * Complète ReminderScheduler qui gère les alarmes exactes programmées par l'user.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        const val CHANNEL_ID = "taskproject_reminders"
        const val CHANNEL_NAME = "Rappels de tickets"
        const val WORK_NAME = "reminder_check" // Nom unique pour enqueueUniquePeriodicWork

        // Lance le worker périodique (KEEP = ne relance pas s'il tourne déjà)
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val sessionManager = SessionManager.getInstance(applicationContext)
            // Si l'user s'est déconnecté entre deux exécutions, on arrête proprement
            sessionManager.currentUser ?: return@withContext Result.success()

            val pendingReminders = ReminderDao.getPendingReminders()
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Création du canal de notif obligatoire sur Android 8+ (idempotent)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Rappels pour vos tickets TaskProject"
                }
                nm.createNotificationChannel(channel)
            }

            pendingReminders.forEachIndexed { index, reminder ->
                // Tap sur la notif → ouvre MainActivity
                val intent = Intent(applicationContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                val pendingIntent = PendingIntent.getActivity(
                    applicationContext, reminder.id.hashCode(), intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Rappel de ticket")
                    .setContentText("Vous avez un rappel planifié.")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true) // Disparaît quand l'user tape dessus
                    .setContentIntent(pendingIntent)
                    .build()

                nm.notify(reminder.id.hashCode(), notif)
                // Marque le rappel comme envoyé pour ne pas le renvoyer au prochain cycle
                ReminderDao.markSent(reminder.id)
            }

            Result.success()
        } catch (e: Exception) {
            // En cas d'erreur réseau/DB, WorkManager retentera automatiquement
            Result.retry()
        }
    }
}
