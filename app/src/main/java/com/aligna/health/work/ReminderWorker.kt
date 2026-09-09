package com.aligna.health.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    companion object {
        const val NAME = "aligna_daily_reminder"
        private const val CHANNEL = "aligna_reminders"
    }

    override suspend fun doWork(): Result {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Recordatorios Aligna", NotificationManager.IMPORTANCE_DEFAULT)
        )
        nm.notify(
            1,
            NotificationCompat.Builder(applicationContext, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(applicationContext.getString(com.aligna.health.R.string.notif_title))
                .setContentText(applicationContext.getString(com.aligna.health.R.string.notif_text))
                .setAutoCancel(true)
                .build()
        )
        return Result.success()
    }
}
