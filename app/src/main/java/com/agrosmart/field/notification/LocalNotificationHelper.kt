package com.agrosmart.field.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.agrosmart.field.MainActivity
import com.agrosmart.field.R
import com.agrosmart.field.data.local.entity.IrrigationAlertEntity

class LocalNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "agrosmart_irrigation_alerts"
        const val CHANNEL_NAME = "Alertas de Riego AgroSmart"
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                importance
            ).apply {
                description = "Notificaciones de alertas de humedad de suelo"
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showIrrigationAlertNotification(alert: IrrigationAlertEntity, isReminder: Boolean = false) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (alert.severity == "CRITICAL") {
            "⚠️ ALERTA CRÍTICA: ${alert.plotName}"
        } else if (isReminder) {
            "🔔 Recordatorio: ${alert.plotName}"
        } else {
            "💧 Alerta de Riego: ${alert.plotName}"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(alert.id.toInt(), notification)
        } catch (_: SecurityException) {
            // Android 13 permission not yet granted or denied
        }
    }
}

