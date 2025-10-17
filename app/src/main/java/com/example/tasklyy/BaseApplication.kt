package com.example.tasklyy

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.tasklyy.Local.Preference.ThemePrefsHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class BaseApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var themePrefsHelper: ThemePrefsHelper

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        themePrefsHelper.applyTheme()
    }

    // --- THIS IS THE FIX ---
    // Change the override from a "fun" to a "val" with a "get()" accessor.
    // This correctly implements the 'workManagerConfiguration' property from the interface.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
