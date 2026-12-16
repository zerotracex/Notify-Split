package com.notifysplit.app.notif

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.notifysplit.app.MainActivity
import com.notifysplit.app.R
import com.notifysplit.app.notif.PlayerService

object NotificationHelper {

    const val CHANNEL_CHUNKS = "notify_split_chunks"
    const val CHANNEL_DRIP = "notify_split_drip_status"
    const val CHANNEL_PLAYER = "notify_split_player"

    const val DRIP_STATUS_NOTIFICATION_ID = 900001
    const val PLAYER_NOTIFICATION_ID = 900010
    const val CHUNK_NOTIFICATION_ID_BASE = 1000
    private const val TEST_NOTIFICATION_ID = 900100
    private const val SUMMARY_NOTIFICATION_ID = 900200

    fun chunkNotificationId(index: Int): Int = CHUNK_NOTIFICATION_ID_BASE + index

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val chunks = NotificationChannel(
            CHANNEL_CHUNKS,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
        }

        val drip = NotificationChannel(
            CHANNEL_DRIP,
            context.getString(R.string.drip_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.drip_channel_desc)
            setShowBadge(false)
        }

        val player = NotificationChannel(
            CHANNEL_PLAYER,
            "Player controls",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Chunk player controls (previous/next/send)."
            setShowBadge(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(chunks)
        manager.createNotificationChannel(drip)
        manager.createNotificationChannel(player)
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postChunkNotification(
        context: Context,
        index: Int,
        total: Int,
        title: String,
        body: String,
        deleteIntent: PendingIntent? = null
    ): Boolean {
        if (!hasPermission(context)) return false
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            index,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_CHUNKS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup("com.notifysplit.app.CHUNKS")

        if (deleteIntent != null) {
            builder.setDeleteIntent(deleteIntent)
        }

        val notification = builder.build()
        NotificationManagerCompat.from(context).notify(CHUNK_NOTIFICATION_ID_BASE + index, notification)
        return true
    }

    fun postTestNotification(context: Context): Boolean {
        return postChunkNotification(
            context = context,
            index = TEST_NOTIFICATION_ID,
            total = 1,
            title = "Test notification",
            body = "Notifications are working. Your split text will appear like this."
        )
    }

    fun deleteIntentForChunk(context: Context, chunkIndex: Int): PendingIntent {
        val intent = Intent(context, DripService::class.java).apply {
            action = DripService.ACTION_CHUNK_DISMISSED
            putExtra(DripService.EXTRA_CHUNK_INDEX, chunkIndex)
        }
        // Unique request code per chunk index so each PendingIntent is distinct.
        return PendingIntent.getService(
            context,
            5000 + chunkIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancelChunkNotification(context: Context, index: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(CHUNK_NOTIFICATION_ID_BASE + index)
    }

    fun postCompletionNotification(context: Context, total: Int) {
        if (!hasPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            SUMMARY_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CHUNKS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("All notifications sent")
            .setContentText("$total chunk${if (total == 1) "" else "s"} delivered.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, notification)
    }

    fun buildDripStatusNotification(
        context: Context,
        title: String,
        text: String,
        isPaused: Boolean,
        withActions: Boolean = true
    ): Notification {
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9999,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_DRIP)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (withActions) {
            if (isPaused) {
                builder.addAction(
                    android.R.drawable.ic_media_play,
                    "Resume",
                    serviceAction(context, DripService.ACTION_RESUME, 1001)
                )
            } else {
                builder.addAction(
                    android.R.drawable.ic_media_pause,
                    "Pause",
                    serviceAction(context, DripService.ACTION_PAUSE, 1002)
                )
            }
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                serviceAction(context, DripService.ACTION_STOP, 1003)
            )
        }

        return builder.build()
    }

    fun updateDripStatus(
        context: Context,
        title: String,
        text: String,
        isPaused: Boolean
    ) {
        if (!hasPermission(context)) {
            // On older versions without POST_NOTIFICATIONS, we can still notify;
            // but if permission missing, skip.
            // Foreground service notification itself is exempt, but updates via manager need care.
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(
            DRIP_STATUS_NOTIFICATION_ID,
            buildDripStatusNotification(context, title, text, isPaused)
        )
    }

    fun cancelDripStatus(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(DRIP_STATUS_NOTIFICATION_ID)
    }

    fun cancelAllChunkNotifications(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Cancel the known range plus test/summary
        for (i in 0..500) {
            manager.cancel(CHUNK_NOTIFICATION_ID_BASE + i)
        }
        manager.cancel(TEST_NOTIFICATION_ID)
        manager.cancel(SUMMARY_NOTIFICATION_ID)
    }

    fun buildPlayerNotification(
        context: Context,
        chunkNumber: Int,
        total: Int,
        chunkPreview: String,
        isPlayingState: Boolean,
        mediaSessionToken: android.media.session.MediaSession.Token
    ): Notification {
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            9100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = playerAction(context, PlayerService.ACTION_PREVIOUS, 9101)
        val playIntent = playerAction(context, PlayerService.ACTION_PLAY, 9102)
        val pauseIntent = playerAction(context, PlayerService.ACTION_PAUSE, 9103)
        val nextIntent = playerAction(context, PlayerService.ACTION_NEXT, 9104)
        val stopIntent = playerAction(context, PlayerService.ACTION_STOP_PLAYER, 9105)

        val title = "$chunkNumber / $total"
        val text = chunkPreview.ifBlank { "Chunk $chunkNumber of $total" }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_PLAYER)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }

        builder
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setSubText("Notify Split")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_play,
                    "Play",
                    playIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_pause,
                    "Pause",
                    pauseIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Next",
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Stop",
                    stopIntent
                ).build()
            )
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSessionToken)
                    .setShowActionsInCompactView(0, 1, 3) // prev, play, next
            )

        return builder.build()
    }

    fun updatePlayerNotification(context: Context, notification: Notification) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(PLAYER_NOTIFICATION_ID, notification)
    }

    fun cancelPlayerNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(PLAYER_NOTIFICATION_ID)
    }

    private fun playerAction(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, PlayerService::class.java).apply { this.action = action }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, flags)
        } else {
            PendingIntent.getService(context, requestCode, intent, flags)
        }
    }

    private fun serviceAction(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, DripService::class.java).apply { this.action = action }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, flags)
        } else {
            PendingIntent.getService(context, requestCode, intent, flags)
        }
    }
}
