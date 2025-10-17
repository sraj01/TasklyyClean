package com.example.tasklyy.Utils

// REFACTORED: Removed incorrect Compose locale import
// import androidx.compose.ui.text.intl.Locale

import java.text.SimpleDateFormat// FIXED: Import the correct java.util.Locale
import java.util.Locale
import java.util.Calendar

object DateUtils {

    // This function can be used by the ViewModel for date range filtering
    fun getTodayStartMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // This function can also be used by the ViewModel
    fun getTodayEndMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    // FIXED: Using java.util.Locale.getDefault() resolves the 'getDefault' error.
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    /**
     * Parses a date string in "yyyy-MM-dd" format into milliseconds (Long).
     * Returns 0L if the string is malformed or null, preventing crashes.
     */
    fun parseDateStringToLong(dateString: String?): Long {
        if (dateString.isNullOrEmpty()) {
            return 0L
        }
        return try {
            // FIXED: 'parse' is now correctly resolved from SimpleDateFormat.
            dateFormat.parse(dateString)?.time ?: 0L
        } catch (e: Exception) {
            // It's good practice to log errors during development
            e.printStackTrace()
            0L // Return a safe default value
        }
    }
}
