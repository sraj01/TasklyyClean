package com.example.tasklyy

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope

import com.example.tasklyy.Local.DB.UserDao
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.Local.Preference.SharedPrefsHelper
import com.example.tasklyy.Local.Preference.ThemePrefsHelper
import com.example.tasklyy.services.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userDao: UserDao,
    private val themePrefsHelper: ThemePrefsHelper,
    private val notificationScheduler: NotificationScheduler,

    private val prefsHelper: SharedPrefsHelper
) : ViewModel() {

    private val loggedInUsername = prefsHelper.getLoggedInUser()

    val currentUser: LiveData<UserEntity?> = if (loggedInUsername != null) {
        userDao.getUserByUsernameFlow(loggedInUsername).asLiveData()
    } else {
        // Provide a safe, empty LiveData instance if no user is logged in.
        MutableLiveData<UserEntity?>(null)
    }

    fun saveProfilePicture(context: Context, imageUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val username = loggedInUsername ?: return@launch
            val permanentFile = File(context.filesDir, "avatar_${username}.jpg")
            try {
                context.contentResolver.openInputStream(imageUri)?.use { inputStream ->
                    FileOutputStream(permanentFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val permanentUriString = Uri.fromFile(permanentFile).toString()
                userDao.updateProfilePicture(username, permanentUriString)
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    fun deleteProfilePicture() {
        viewModelScope.launch(Dispatchers.IO) {
            val username = loggedInUsername ?: return@launch
            val user = currentUser.value ?: return@launch

            user.profilePic?.let { uriString ->
                val file = File(Uri.parse(uriString).path)
                if (file.exists()) {
                    file.delete()
                }
            }
            userDao.updateProfilePicture(username, null)
        }
    }

    fun saveUserDetails(firstName: String, lastName: String, email: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentUser = currentUser.value ?: return@launch

            currentUser.firstName = firstName
            currentUser.lastName = lastName
            currentUser.emailId = email

            userDao.updateUser(currentUser)
        }
    }
/*
    fun isDarkModeEnabled(): Boolean {
        return themePrefsHelper.getThemeMode() == ThemePrefsHelper.THEME_DARK
    }

    fun setDarkMode(isEnabled: Boolean) {
        val newMode = if (isEnabled) ThemePrefsHelper.THEME_DARK else ThemePrefsHelper.THEME_LIGHT
        themePrefsHelper.saveThemeMode(newMode)
        themePrefsHelper.applyTheme()
    }
    fun getSavedThemeMode(): Int {
        return themePrefsHelper.getThemeMode()
    }*/

    fun setThemeMode(mode: Int) {
        themePrefsHelper.saveThemeMode(mode)
        themePrefsHelper.applyTheme()
    }
    fun onNotificationSettingChanged(isEnabled: Boolean, hour: Int, minute: Int) {
        if (isEnabled) {
            notificationScheduler.scheduleDailyReminder(hour, minute)
        } else {
            notificationScheduler.cancelDailyReminder()
        }
        prefsHelper.saveNotificationEnabled(isEnabled)
    }


}
