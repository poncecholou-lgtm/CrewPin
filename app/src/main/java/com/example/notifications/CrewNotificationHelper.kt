package com.example.notifications

import android.Manifest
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
import com.example.MainActivity
import com.example.R

object CrewNotificationHelper {
    const val CHANNEL_MESSAGES = "crew_messages"
    const val CHANNEL_CHECKINS = "crew_checkins"
    const val EXTRA_OPEN_ROUTE = "open_route"
    const val OPEN_ROUTE_CHAT = "chat"
    const val OPEN_ROUTE_MAP = "map"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Crew messages",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "New messages posted in your active crew chat."
        }
        val checkInChannel = NotificationChannel(
            CHANNEL_CHECKINS,
            "Check-ins & pins",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Live crew check-ins, meetup pings, and home-safe updates."
        }
        manager.createNotificationChannel(msgChannel)
        manager.createNotificationChannel(checkInChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyNewMessage(
        context: Context,
        messageId: String,
        senderName: String,
        preview: String,
        crewName: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, OPEN_ROUTE_CHAT)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            OPEN_ROUTE_CHAT.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (crewName.isNotBlank()) "$senderName · $crewName" else senderName
        val cleanPreview = preview.trim().ifBlank { "Sent a message" }.take(140)
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_crewpin)
            .setContentTitle(title)
            .setContentText(cleanPreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanPreview))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(messageId.hashCode(), notification)
        }
    }

    fun notifyNewCheckIn(
        context: Context,
        pingId: String,
        memberName: String,
        statusLabel: String,
        placeLabel: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, OPEN_ROUTE_MAP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            OPEN_ROUTE_MAP.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (placeLabel.isNotBlank()) "$statusLabel at $placeLabel" else statusLabel
        val notification = NotificationCompat.Builder(context, CHANNEL_CHECKINS)
            .setSmallIcon(R.drawable.ic_stat_crewpin)
            .setContentTitle("$memberName checked in")
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(pingId.hashCode(), notification)
        }
    }
}
