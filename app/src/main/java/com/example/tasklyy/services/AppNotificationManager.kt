package com.example.tasklyy.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.tasklyy.HomeScreen.MainActivity
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject // CORRECTED: Use 'javax.inject' for Hilt
import javax.inject.Singleton // CORRECTED: Use 'javax.inject' for Hilt

@Singleton
class AppNotificationManager
@Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val TASK_CHANNEL_ID = "task_reminders_channel"
        const val GROUP_KEY_TASKS = "com.example.tasklyy.TASKS"
        const val DAILY_SUMMARY_ID = 1001
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Task Reminders"
            val descriptionText = "Notifications for tasks that are due"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(TASK_CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showDailySummaryNotification(overdue: List<Task>, dueToday: List<Task>) {
        val summaryTitle = "Tasks Due Today"
        val summaryContent = "You have ${dueToday.size} tasks due today and ${overdue.size} overdue."

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(summaryTitle)
            .setSummaryText("${overdue.size + dueToday.size} total tasks")

        overdue.forEach { inboxStyle.addLine("${it.title} (Overdue)") }
        dueToday.forEach { inboxStyle.addLine(it.title) }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, TASK_CHANNEL_ID)
            .setSmallIcon(R.drawable.baseline_notifications_active_24)
            .setContentTitle(summaryTitle)
            .setContentText(summaryContent)
            .setStyle(inboxStyle)
            .setContentIntent(pendingIntent)
            .setGroup(GROUP_KEY_TASKS)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(DAILY_SUMMARY_ID, notification)
    }
}
