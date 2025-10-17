package com.example.tasklyy.TaskDetailsScreen

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.tasklyy.Local.DB.UserDao
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.AddTaskScreen.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val userDao: UserDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val taskId: Int? = savedStateHandle.get<Int>(TaskDetailActivity.EXTRA_TASK_ID)

    val task: LiveData<Task?> = if (taskId != null && taskId != 0) {
        taskRepository.getTaskById(taskId)
    } else {
        MutableLiveData<Task?>().apply { value = null }
    }

    val assignee: LiveData<UserEntity?> = task.switchMap { currentTask ->
        currentTask?.assigneeId?.let { id ->
            userDao.getUserById(id)
        } ?: MutableLiveData<UserEntity?>().apply { value = null }
    }

    val allUsers: LiveData<List<UserEntity>> = userDao.getAllUsers()
    val statusOptions: LiveData<List<String>> =
        MutableLiveData(listOf("Todo", "InProgress", "Done")) // Or from resources

    private val _updateResult = MutableLiveData<Boolean>()
    val updateResult: LiveData<Boolean> get() = _updateResult

    private val _deleteResult = MutableLiveData<Boolean>()
    val deleteResult: LiveData<Boolean> get() = _deleteResult


    init {if (taskId == null || taskId == 0) {
        Log.w("TaskDetailViewModel", "Initialized with no valid task ID.")
    }
    }

    fun updateTask(updatedTask: Task) {
        viewModelScope.launch {
            try {
                taskRepository.updateTask(updatedTask)
                _updateResult.postValue(true) // Indicate success
            } catch (e: Exception) {
                Log.e("TaskDetailVM", "Error updating task", e)
                _updateResult.postValue(false) // Indicate failure
            }
        }
    }
    fun deleteTask(tasktoDelete: Task) {
        viewModelScope.launch {
            try {
                taskRepository.deleteTask(tasktoDelete)
                _deleteResult.postValue(true)
            }catch (e: Exception){
                Log.e("TaskDetailVM", "error deleting task",e )
                _deleteResult.postValue(false)
            }
        }
    }
}