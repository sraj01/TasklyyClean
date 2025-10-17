package com.example.tasklyy.SplashScreen

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasklyy.Local.Preference.SharedPrefsHelper
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SessionState {
    data object LoggedIn : SessionState()
    data object NotLoggedIn : SessionState()
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val prefsHelper: SharedPrefsHelper
) : ViewModel() {

    private val _sessionState = MutableLiveData<SessionState>()
    val sessionState: LiveData<SessionState> get() = _sessionState

    init {
        checkUserSession()
    }

    private fun checkUserSession() {
        viewModelScope.launch {
            delay(2000)

            val firebaseUser = auth.currentUser

            val localUser = prefsHelper.getLoggedInUser()

            if (firebaseUser != null || localUser != null) {
                _sessionState.value = SessionState.LoggedIn
            } else {
                _sessionState.value = SessionState.NotLoggedIn
            }
        }
    }
}
