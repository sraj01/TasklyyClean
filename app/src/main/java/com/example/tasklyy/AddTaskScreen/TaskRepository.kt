package com.example.tasklyy.AddTaskScreen

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.LiveData
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.Local.DB.taskData.TaskDao
import java.time.LocalDate
import javax.inject.Inject
import java.time.format.DateTimeFormatter
import kotlin.text.format

class TaskRepository @Inject constructor(private val taskDao: TaskDao) {
    suspend fun insertTask(task: Task) = taskDao.insertTask(task)


    fun getAllTasks(): LiveData<List<Task>> = taskDao.getAllTasks()
    fun getTasksByStatus(status: String): LiveData<List<Task>> = taskDao.getTasksByStatus(status)
    fun getTasksDueToday(start: Long, end: Long): LiveData<List<Task>> = taskDao.getTasksDueToday(start, end)
    fun getTasksByAssignee(userIdOfAssignee: Int): LiveData<List<Task>> = taskDao.getTasksByAssignee(userIdOfAssignee)

    fun getTaskById(taskId: Int): LiveData<Task?> {
        return taskDao.getTaskById(taskId)
    }
    suspend fun updateTask(task: Task) {
        taskDao.updateTask(task)
    }
    suspend fun getAllTasksList(): List<Task> {
        return taskDao.getAllTasksList()
    }

    suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task)
    }
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun getTasksForDate(date: LocalDate): List<Task> {
        val dateString = date.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
        return taskDao.getTasksForDate(dateString)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun getOverdueTasks(date: LocalDate): List<Task> {
        val dateString = date.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
        return taskDao.getOverdueTasks(dateString)
    }
}