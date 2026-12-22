package com.crafthost.mobile

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat

class ServerService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channelId = "crafthost_server"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(channelId, "Servidor CraftHost", NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(channel)
        val notif = NotificationCompat.Builder(this, channelId)
            .setContentTitle("CraftHost - Servidor online")
            .setContentText("Seu servidor Minecraft esta rodando")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, notif)
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CraftHost:ServerLock")
        wakeLock?.acquire(10 * 60 * 60 * 1000L)
        return START_STICKY
    }
    override fun onDestroy() {
        try { wakeLock?.release() } catch (e: Exception) { }
        super.onDestroy()
    }
}
