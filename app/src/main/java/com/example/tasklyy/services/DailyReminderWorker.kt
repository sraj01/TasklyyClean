package com.example.tasklyy.services

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.tasklyy.AddTaskScreen.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate

@HiltWorker
class DailyReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val taskRepository: TaskRepository,
    private val appNotificationManager: AppNotificationManager
) : CoroutineWorker(appContext, workerParams) {

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun doWork(): Result {
        val today = LocalDate.now()

        val overdueTasks = taskRepository.getOverdueTasks(today)
        val dueTodayTasks = taskRepository.getTasksForDate(today)

        val totalTasks = overdueTasks.size + dueTodayTasks.size
        if (totalTasks == 0) {
            return Result.success()
        }

        appNotificationManager.showDailySummaryNotification(overdueTasks, dueTodayTasks)
        return Result.success()
    }
}
