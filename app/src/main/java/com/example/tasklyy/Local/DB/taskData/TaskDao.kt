package com.example.tasklyy.Local.DB.taskData

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import android.util.Log
import androidx.room.Delete
import androidx.room.Update


@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Query("SELECT * FROM tasks ORDER BY id DESC")
    fun getAllTasks(): LiveData<List<Task>>

    @Query("SELECT * FROM tasks WHERE task_status = :status ORDER BY task_priority ASC, task_due_date ASC")
    fun getTasksByStatus(status: String): LiveData<List<Task>>

    @Query("SELECT * FROM tasks WHERE task_due_date >= :todayStart AND task_due_date <= :todayEnd ORDER BY task_due_date ASC")
    fun getTasksDueToday(todayStart: Long, todayEnd: Long): LiveData<List<Task>>

    @Query("SELECT * FROM tasks WHERE assigneeId = :userIdOfAssignee ORDER BY task_priority ASC, task_due_date ASC")
    fun getTasksByAssignee(userIdOfAssignee: Int): LiveData<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun getTaskById(taskId: Int): LiveData<Task?>

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("SELECT * FROM tasks WHERE task_due_date = :date AND task_status <> 'Done'")
    suspend fun getTasksForDate(date: String): List<Task>

    @Query("SELECT * FROM tasks WHERE task_due_date < :date AND task_status <> 'Done'")
    suspend fun getOverdueTasks(date: String): List<Task>

    @Query("SELECT DISTINCT task_status FROM tasks WHERE task_status IS NOT NULL AND task_status != ''")
    fun getDistinctStatuses(): LiveData<List<String>>

    @Query("SELECT DISTINCT task_priority FROM tasks WHERE task_priority  IS NOT NULL AND task_priority != ''")
    fun getDistinctPriorities(): LiveData<List<Int>>

    @Query("SELECT DISTINCT assigneeId FROM tasks WHERE assigneeId != -1") // Assuming 0 is 'Unassigned'
    fun getDistinctAssigneeIds(): LiveData<List<Int>>


    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksList(): List<Task>

    @Query("SELECT * FROM tasks WHERE task_due_date BETWEEN :startDate AND :endDate")
    fun getTasksWithinDateRange(startDate: String, endDate: String): LiveData<List<Task>>

    @Query("SELECT task_due_date FROM tasks LIMIT 5")
    suspend fun getSampleDates(): List<String>


    /*@Query("SELECT * FROM tasks WHERE task_status = :taskStatus = 'todo' ")
      fun getTasksByInProgress(taskStatus: String): List<Task>

    @Query("SELECT * FROM tasks WHERE task_status = :taskStatus ")
     fun getTasksByDone(taskStatus: String): List<Task>*/
}