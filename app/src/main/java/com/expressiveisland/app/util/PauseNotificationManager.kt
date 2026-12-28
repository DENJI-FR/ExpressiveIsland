package com.expressiveisland.app.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.expressiveisland.app.MainActivity
import com.expressiveisland.app.R
import com.expressiveisland.app.service.RestoreIslandReceiver

object PauseNotificationManager {
    const val CHANNEL_ID = "expressive_island_pause_status"
    const val NOTIFICATION_ID = 10042
    const val ACTION_RESTORE_ISLAND = "com.expressiveisland.app.ACTION_RESTORE_ISLAND"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_pause_status_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_pause_status_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun showPausedNotification(context: Context, pausedAppLabel: String? = null) {
        ensureChannel(context)
        if (!PermissionChecker.isPostNotificationsGranted(context)) return

        val restoreIntent = Intent(context, RestoreIslandReceiver::class.java).apply {
            action = ACTION_RESTORE_ISLAND
        }
        val restorePendingIntent = PendingIntent.getBroadcast(
            context,
            101,
            restoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            102,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (!pausedAppLabel.isNullOrBlank()) {
            "Paused while using $pausedAppLabel. Tap Restore Expressive Island when ready."
        } else {
            "Expressive Island is paused. Tap Restore Expressive Island to resume."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle("Expressive Island paused")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_qs_island,
                "Restore Expressive Island",
                restorePendingIntent
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancelPausedNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
