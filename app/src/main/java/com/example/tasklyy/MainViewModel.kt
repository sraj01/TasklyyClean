package com.example.tasklyy.HomeScreen

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.example.tasklyy.Local.DB.UserDao
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.Local.Preference.SharedPrefsHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val userDao: UserDao,
    private val prefsHelper: SharedPrefsHelper
) : ViewModel() {

    private val loggedInUsername = prefsHelper.getLoggedInUser()

    val currentUser: LiveData<UserEntity?> =
        if (loggedInUsername != null) {
            userDao.getUserByUsernameFlow(loggedInUsername).asLiveData()
        } else {
            object : LiveData<UserEntity?>(null) {}
        }
}
