package com.personalhub.blocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings

class KeepAliveService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var breakEndsAt = 0L

    private val reminderRunnable = object : Runnable {
        override fun run() {
            if (BlockerAccessibilityService.instance != null) {
                breakEndsAt = 0L
                startForeground(101, buildNormalNotification())
                return
            }
            if (System.currentTimeMillis() >= breakEndsAt) {
                val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                mgr.notify(102, buildReenableAlertNotification())
                handler.postDelayed(this, 30_000L)
            } else {
                handler.postDelayed(this, 10_000L)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_BANKING_BREAK) {
            breakEndsAt = System.currentTimeMillis() + 2L * 60L * 1000L
            startForeground(101, buildBreakNotification())
            handler.removeCallbacks(reminderRunnable)
            handler.postDelayed(reminderRunnable, 2L * 60L * 1000L)
        } else {
            startForeground(101, buildNormalNotification())
        }
        return START_STICKY
    }

    private fun ensureChannel(id: String, name: String, importance: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            mgr.createNotificationChannel(NotificationChannel(id, name, importance))
        }
    }

    private fun builder(channelId: String): Notification.Builder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
    }

    private fun buildNormalNotification(): Notification {
        ensureChannel("blocker_keep_alive", "Blocker Protection", NotificationManager.IMPORTANCE_LOW)
        return builder("blocker_keep_alive")
            .setContentTitle("Personal Hub Blocker Active")
            .setContentText("Social media & Shorts protection is running")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()
    }

    private fun buildBreakNotification(): Notification {
        ensureChannel("blocker_keep_alive", "Blocker Protection", NotificationManager.IMPORTANCE_LOW)
        return builder("blocker_keep_alive")
            .setContentTitle("Banking Break Active (2 mins)")
            .setContentText("Device Admin still locked. Open your banking app now.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()
    }

    private fun buildReenableAlertNotification(): Notification {
        ensureChannel("blocker_alerts", "Blocker Alerts", NotificationManager.IMPORTANCE_HIGH)
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return builder("blocker_alerts")
            .setContentTitle("Banking Break Over!")
            .setContentText("Tap here to turn Personal Hub Blocker back ON")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(reminderRunnable)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_BANKING_BREAK = "com.personalhub.blocker.BANKING_BREAK"

        fun ensureRunning(ctx: Context) {
            try {
                val i = Intent(ctx, KeepAliveService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i)
                else ctx.startService(i)
            } catch (_: Exception) {}
        }

        fun startBankingBreak(ctx: Context) {
            try {
                val i = Intent(ctx, KeepAliveService::class.java).apply { action = ACTION_BANKING_BREAK }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i)
                else ctx.startService(i)
            } catch (_: Exception) {}
        }
    }
}
