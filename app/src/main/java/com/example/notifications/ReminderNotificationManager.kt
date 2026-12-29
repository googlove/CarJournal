package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ExpenseCategory
import com.example.data.Formatters
import com.example.data.ReminderEntity

object ReminderNotificationManager {
    const val CHANNEL_ID = "avtozhurnal_reminders_v1"
    const val EXTRA_TITLE = "extra_reminder_title"
    const val EXTRA_BODY = "extra_reminder_body"
    const val EXTRA_ID = "extra_reminder_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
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

    fun showNotification(context: Context, notificationId: Int, title: String, body: String) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun scheduleReminderAlarm(context: Context, reminder: ReminderEntity) {
        val targetMillis = reminder.targetDateMillis ?: return
        if (!reminder.isNotificationEnabled || reminder.isCompleted) {
            cancelReminderAlarm(context, reminder.id)
            return
        }
        if (targetMillis <= System.currentTimeMillis()) return

        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cat = ExpenseCategory.fromName(reminder.category)
        val bodyParts = buildList {
            add("Категорія: ${cat.titleUk}")
            reminder.targetOdometerKm?.let { add("Цільовий пробіг: ${Formatters.formatKm(it)}") }
            if (reminder.notes.isNotBlank()) add(reminder.notes)
        }.joinToString(" • ")

        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_ID, reminder.id.toInt())
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_BODY, bodyParts)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetMillis, pendingIntent)
    }

    fun cancelReminderAlarm(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    fun checkOdometerReminders(
        context: Context,
        currentOdometerKm: Int,
        reminders: List<ReminderEntity>,
        notificationsEnabled: Boolean
    ) {
        if (!notificationsEnabled || currentOdometerKm <= 0) return
        reminders.filter { !it.isCompleted && it.isNotificationEnabled && it.targetOdometerKm != null }
            .forEach { r ->
                val target = r.targetOdometerKm ?: return@forEach
                val remaining = target - currentOdometerKm
                if (remaining <= 500) {
                    val statusText = if (remaining <= 0) {
                        "Прострочено на ${Formatters.formatKm(-remaining)}! Поточний пробіг: ${Formatters.formatKm(currentOdometerKm)}"
                    } else {
                        "Залишилось ${Formatters.formatKm(remaining)} до обслуговування (${Formatters.formatKm(target)})"
                    }
                    showNotification(
                        context = context,
                        notificationId = 5000 + r.id.toInt(),
                        title = "ТО: ${r.title}",
                        body = statusText
                    )
                }
            }
    }
}

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(ReminderNotificationManager.EXTRA_ID, 1001)
        val title = intent.getStringExtra(ReminderNotificationManager.EXTRA_TITLE) ?: "Нагадування АвтоЖурнал"
        val body = intent.getStringExtra(ReminderNotificationManager.EXTRA_BODY) ?: "Час перевірити обслуговування автомобіля"
        ReminderNotificationManager.showNotification(context, id, title, body)
    }
}
