package com.example.tasklyy.CalendarScreen

import android.os.Build
import android.app.Application

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import com.example.tasklyy.AddTaskScreen.TaskRepository
import com.example.tasklyy.Local.DB.taskData.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val taskRepository: TaskRepository

) : ViewModel() {

    private val allTasks: LiveData<List<Task>> = taskRepository.getAllTasks()

    val daysWithTasks: LiveData<Set<LocalDate>> = allTasks.map { tasks ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")
            tasks.mapNotNull {
                try {
                    LocalDate.parse(it.dueDate, formatter)
                } catch (e: Exception) {
                    null
                }
            }.toSet()
        } else {
            emptySet()
        }
    }

    private val _selectedDate = MutableLiveData<Any?>(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDate.now()
        } else {
            java.util.Date()
        }
    )
    val tasksForSelectedDay: LiveData<List<Task>> = _selectedDate.switchMap { selected ->
        allTasks.map { tasks ->
            if (selected == null) {
                emptyList()
            } else {
                val selectedDateString: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && selected is LocalDate) {
                    selected.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
                } else if (selected is java.util.Date) {
                    SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(selected)
                } else {
                    ""
                }

                tasks.filter { it.dueDate == selectedDateString }
            }
        }
    }

    fun selectDate(date: Any?) {
        if (_selectedDate.value == date) {
            _selectedDate.value = null
        } else {
            _selectedDate.value = date
        }
    }
}
