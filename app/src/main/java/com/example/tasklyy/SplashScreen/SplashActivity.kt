package com.example.tasklyy.SplashScreen

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.tasklyy.AuthenticationScreens.LoginScreen.LoginActivity
import com.example.tasklyy.HomeScreen.MainActivity
import com.example.tasklyy.R
import com.example.tasklyy.databinding.ActivitySplashactivityBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashactivityBinding
    private val splashViewModel: SplashViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.Theme_Tasklyy)
        binding = ActivitySplashactivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        observeSessionState()
    }

    private fun observeSessionState() {
        splashViewModel.sessionState.observe(this) { state ->
            when (state) {
                is SessionState.LoggedIn -> navigateTo(MainActivity::class.java)
                is SessionState.NotLoggedIn -> navigateTo(LoginActivity::class.java)
            }
        }
    }

    private fun <T> navigateTo(activityClass: Class<T>) {
        val intent = Intent(this, activityClass)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
