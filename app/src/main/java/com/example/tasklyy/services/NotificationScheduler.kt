package com.example.tasklyy.services

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
// CORRECTED IMPORTS: Use 'javax' instead of 'jakarta'
import javax.inject.Inject
import javax.inject.Singleton
import java.util.Calendar
import java.util.concurrent.TimeUnit

@Singleton // This now resolves to javax.inject.Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val DAILY_REMINDER_WORK_TAG = "daily_reminder_work"
    }

    private val workManager = WorkManager.getInstance(context)

    fun scheduleDailyReminder(hour: Int, minute: Int) {
        val initialDelay = calculateInitialDelay(hour, minute)

        val dailyWorkRequest = PeriodicWorkRequestBuilder<DailyReminderWorker>(
            repeatInterval = 1L, // Using 1L for clarity, 1 works too
            repeatIntervalTimeUnit = TimeUnit.DAYS
        )
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .addTag(DAILY_REMINDER_WORK_TAG)
            .build()

        workManager.enqueueUniquePeriodicWork(
            DAILY_REMINDER_WORK_TAG,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, // Use this to allow rescheduling
            dailyWorkRequest
        )
    }

    fun cancelDailyReminder() {
        workManager.cancelAllWorkByTag(DAILY_REMINDER_WORK_TAG)
    }

    private fun calculateInitialDelay(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0) // 1. ZERO OUT THE MILLISECONDS
        }

        // 2. CHECK IF THE TARGET TIME HAS ALREADY PASSED TODAY
        if (target.before(now)) {
            // If it has, schedule the notification for the same time tomorrow.
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        // 3. RETURN THE DIFFERENCE
        return target.timeInMillis - now.timeInMillis
        }
}
