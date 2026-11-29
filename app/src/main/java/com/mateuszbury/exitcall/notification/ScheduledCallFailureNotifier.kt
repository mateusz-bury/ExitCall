package com.mateuszbury.exitcall.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mateuszbury.exitcall.MainActivity
import com.mateuszbury.exitcall.R

/**
 * Tells the user that Android refused to start a scheduled ExitCall (#119).
 *
 * Regular, non-ringing notification on its own channel. It names no caller and opens
 * ExitCall Home, where the user can check readiness or start a call manually.
 */
class ScheduledCallFailureNotifier(
    context: Context
) {
    private val appContext = context.applicationContext
    private val notificationManager =
        appContext.getSystemService(NotificationManager::class.java)

    /** @return `true` when the notice was handed to Android, `false` when notifications are off. */
    fun show(): Boolean {
        createChannel()

        if (!canPostNotification()) {
            return false
        }

        val contentIntent = Intent(
            appContext,
            MainActivity::class.java
        ).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            )
        }

        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            CONTENT_REQUEST_CODE,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val body = appContext.getString(R.string.scheduled_call_failed_body)

        val notification = NotificationCompat.Builder(
            appContext,
            CHANNEL_ID
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(appContext.getString(R.string.scheduled_call_failed_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
        return true
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.scheduled_call_failed_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = appContext.getString(
                R.string.scheduled_call_failed_channel_description
            )
        }

        notificationManager.createNotificationChannel(channel)
    }

    private fun canPostNotification(): Boolean {
        if (
            !NotificationManagerCompat
                .from(appContext)
                .areNotificationsEnabled()
        ) {
            return false
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return true
        }

        return notificationManager
            .getNotificationChannel(CHANNEL_ID)
            ?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private companion object {
        const val CHANNEL_ID = "scheduled_call_failure_channel_v1"
        const val NOTIFICATION_ID = 1004
        const val CONTENT_REQUEST_CODE = 3002
    }
}
