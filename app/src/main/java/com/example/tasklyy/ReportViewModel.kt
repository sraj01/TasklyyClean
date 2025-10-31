package com.example.tasklyy

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.tasklyy.Local.DB.UserDao
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.Local.DB.taskData.TaskDao
import com.example.tasklyy.Utils.DateFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class ReportData(val tasks: List<Task>, val users: List<UserEntity>)

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val taskDao: TaskDao,
    userDao: UserDao
) : ViewModel() {


    init {
        viewModelScope.launch {
            try {
                val dates = taskDao.getSampleDates()
                Log.d("ReportDebug", "Sample dates from DB: $dates")
            } catch (e: Exception) {
                Log.e("ReportDebug", "Error fetching sample dates", e)
            }
        }
    }


    private val allTasks: LiveData<List<Task>> = taskDao.getAllTasks()
    private val allUsers: LiveData<List<UserEntity>> = userDao.getAllUsers()
    val distinctStatuses: LiveData<List<String>> = taskDao.getDistinctStatuses()
    private val _customStart = MutableLiveData<String>()
    private val _customEnd = MutableLiveData<String>()



    val reportData: LiveData<ReportData> = MediatorLiveData<ReportData>().apply {
        var tasks: List<Task>? = null
        var users: List<UserEntity>? = null

        fun update() {
            if (tasks != null && users != null) {
                this.value = ReportData(tasks!!, users!!)
            }
        }

        addSource(allTasks) {
            tasks = it
            update()
        }
        addSource(allUsers) {
            users = it
            update()
        }
    }

    private val _selectedDateFilter = MutableLiveData<DateFilter?>(null)
    val selectedDateFilter: LiveData<DateFilter?> = _selectedDateFilter

    private val _selectedStatuses = MutableLiveData<Set<String>>(emptySet())
    val selectedStatuses: LiveData<Set<String>> = _selectedStatuses

    private val _selectedPriorities = MutableLiveData<Set<Int>>(emptySet())
    val selectedPriorities: LiveData<Set<Int>> = _selectedPriorities

    private val _selectedAssigneeId = MutableLiveData<Int?>(null) // null means "All"
    val selectedAssigneeId: LiveData<Int?> = _selectedAssigneeId


    private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

    val tasksInDateRange: LiveData<List<Task>> =
        MediatorLiveData<List<Task>>().apply {
            fun update() {
                val filter = _selectedDateFilter.value
                if (filter == null) {
                    value = emptyList()
                    return
                }

                val (start, end) = when (filter) {
                    DateFilter.CUSTOM -> {
                        val start = _customStart.value
                        val end = _customEnd.value
                        if (start != null && end != null) start to end
                        else return
                    }
                    else -> getDateRange(filter)
                }

                taskDao.getTasksWithinDateRange(start, end).observeForever { tasks ->
                    value = tasks
                }
            }

            addSource(_selectedDateFilter) { update() }
            addSource(_customStart) { update() }
            addSource(_customEnd) { update() }
        }


    fun setDateFilter(filter: DateFilter?) {
        _selectedDateFilter.value = filter
    }

    fun selectStatuses(statuses: Set<String>) {
        _selectedStatuses.value = statuses
        if (statuses.isNotEmpty()) {
            _selectedPriorities.value = emptySet()
        }
    }

    fun selectPriorities(priorities: Set<Int>) {
        _selectedPriorities.value = priorities
        if (priorities.isNotEmpty()) {
            _selectedStatuses.value = emptySet()
        }
    }

    fun selectAssignee(assigneeId: Int?) {
        _selectedAssigneeId.value = assigneeId
    }

    fun clearAllFilters() {
        _selectedDateFilter.value = null
        _selectedStatuses.value = emptySet()
        _selectedPriorities.value = emptySet()
        _selectedAssigneeId.value = null
    }

    fun setCustomRange(start: String, end: String) {
        _customStart.value = start
        _customEnd.value = end
        _selectedDateFilter.value = DateFilter.CUSTOM
    }


    private fun getDateRange(filterType: DateFilter, customStart: Long? = null, customEnd: Long? = null): Pair<String, String> {
        val formatter = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
        val calendar = Calendar.getInstance()

        return when (filterType) {
            DateFilter.TODAY -> {
                val start = calendar.apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }.time
                val end = calendar.apply {
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                }.time
                formatter.format(start) to formatter.format(end)
            }

            DateFilter.THIS_WEEK -> {
                calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
                val start = calendar.time
                calendar.add(Calendar.DAY_OF_WEEK, 6)
                val end = calendar.time
                formatter.format(start) to formatter.format(end)
            }

            DateFilter.THIS_MONTH -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                val start = calendar.time
                calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
                val end = calendar.time
                formatter.format(start) to formatter.format(end)
            }

            DateFilter.CUSTOM -> {
                val start = formatter.format(Date(customStart ?: 0))
                val end = formatter.format(Date(customEnd ?: 0))
                start to end
            }
        }
    }

}
