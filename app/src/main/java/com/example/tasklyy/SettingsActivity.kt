package com.example.tasklyy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.tasklyy.Local.Preference.SharedPrefsHelper
import com.example.tasklyy.Local.Preference.ThemePrefsHelper
import com.example.tasklyy.databinding.ActivitySettingsBinding
import com.example.tasklyy.services.DailyReminderWorker
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.util.Calendar
import javax.inject.Inject // 3. Add this import

@AndroidEntryPoint
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: SettingsViewModel by viewModels()
    private var tempImageUri: Uri? = null
    @Inject
    lateinit var prefsHelper: SharedPrefsHelper


    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                // Permission was granted, so we can now enable notifications.
                binding.switchNotifications.isChecked = true
                scheduleNotifications(true)
            } else {
                // User denied the permission. Revert the switch and inform them.
                binding.switchNotifications.isChecked = false
                Toast.makeText(this, "Notifications permission denied.", Toast.LENGTH_SHORT).show()
            }
        }

    private val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.CAMERA)
    } else {
        arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private val requestPermissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val allGranted = requiredPermissions.all { permissions[it] ?: false }
            if (allGranted) {
                showImagePickerDialog()
            }
        }

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                tempImageUri?.let { uri -> setAndSaveAvatar(uri) }
            }
        }

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { setAndSaveAvatar(it) }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarSettings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        loadInitialData()
        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.settingsProfileImage.setOnClickListener(null)

        binding.btnEditIcon.setOnClickListener {
            checkPermissionsAndProceed()
        }
        binding.btnViewPhoto.setOnClickListener {
            viewModel.currentUser.value?.profilePic?.let { uriString ->
                val intent = Intent(Intent.ACTION_VIEW)
                intent.setDataAndType(Uri.parse(uriString), "image/*")
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                try {
                    startActivity(intent)
                } catch (e: Exception) {
                    // Handle cases where no app can view the image
                }
            }
        }

        binding.btnDeletePhoto.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Photo")
                .setMessage("Are you sure you want to delete your profile picture?")
                .setPositiveButton("Delete") { dialog, _ ->
                    viewModel.deleteProfilePicture()
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        binding.btnSaveProfile.setOnClickListener {
            val firstName = binding.editTextFirstname.text.toString().trim()
            val lastName = binding.editTextLastname.text.toString().trim()
            val email = binding.editTextEmail.text.toString().trim()

            if (binding.editTextFirstname.isEnabled && firstName.isEmpty()) {
                binding.textInputLayoutFirstname.error = "First name cannot be empty"
                return@setOnClickListener
            }
            if (binding.editTextLastname.isEnabled && lastName.isEmpty()) {
                binding.textInputLayoutLastname.error = "Last name cannot be empty"
                return@setOnClickListener
            }
            if (binding.editTextEmail.isEnabled && email.isEmpty()) {
                binding.textInputLayoutEmail.error = "Email cannot be empty"
                return@setOnClickListener
            }

            viewModel.saveUserDetails(firstName, lastName, email)
            Toast.makeText(this, "Profile Saved!", Toast.LENGTH_SHORT).show()
        }

        // CORRECTED: Moved theme listener here and removed the old switch listener
        binding.tvManageTheme.setOnClickListener { view ->
            showThemePopupMenu(view)
        }
        binding.switchNotifications.setOnClickListener {
            if (binding.switchNotifications.isChecked) {
                // If the user is trying to turn it ON, check for permission first.
                checkAndRequestNotificationPermission()
            } else {
                // If the user is turning it OFF, no permission is needed. Just disable it.
                scheduleNotifications(false)
            }
        }
        binding.btnTestNotification.setOnClickListener {
            // Create a work request that runs IMMEDIATELY
            val testWorkRequest = OneTimeWorkRequestBuilder<DailyReminderWorker>()
                .build()

            // Enqueue the work
            WorkManager.getInstance(this).enqueue(testWorkRequest)

            Toast.makeText(this, "Notification worker triggered!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadInitialData() {
        binding.switchNotifications.isChecked = prefsHelper.isNotificationEnabled()
        // CORRECTED: This function now only loads data, it doesn't set listeners.
        viewModel.currentUser.observe(this) { user ->
            if (user != null) {
                user.profilePic?.let { uriString ->
                    binding.settingsProfileImage.setImageURI(Uri.parse(uriString))
                    binding.btnViewPhoto.visibility = View.VISIBLE
                    binding.btnDeletePhoto.visibility = View.VISIBLE
                } ?: run {
                    binding.settingsProfileImage.setImageResource(R.drawable.avatar_svgrepo_com)
                    binding.btnViewPhoto.visibility = View.GONE
                    binding.btnDeletePhoto.visibility = View.GONE
                }
                binding.editTextUsername.setText(user.userName)

                if (user.firstName.isNotBlank()) {
                    binding.editTextFirstname.setText(user.firstName)
                    binding.editTextFirstname.isEnabled = false
                } else {
                    binding.editTextFirstname.isEnabled = true
                }

                if (user.lastName.isNotBlank()) {
                    binding.editTextLastname.setText(user.lastName)
                    binding.editTextLastname.isEnabled = false
                } else {
                    binding.editTextLastname.isEnabled = true
                }

                if (user.emailId.isNotBlank()) {
                    binding.editTextEmail.setText(user.emailId)
                    binding.editTextEmail.isEnabled = false
                } else {
                    binding.editTextEmail.isEnabled = true
                }
            }
        }
    }


    private fun checkPermissionsAndProceed() {
        val allGranted = requiredPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        if (allGranted) {
            showImagePickerDialog()
        } else {
            handlePermissionRequest()
        }
    }

    private fun handlePermissionRequest() {
        val showRationale = requiredPermissions.any {
            shouldShowRequestPermissionRationale(it)
        }

        if (showRationale) {
            AlertDialog.Builder(this)
                .setTitle("Permission Needed")
                .setMessage("To select a profile picture, this app needs access to your camera and photos.")
                .setPositiveButton("OK") { _, _ ->
                    requestPermissionsLauncher.launch(requiredPermissions)
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            requestPermissionsLauncher.launch(requiredPermissions)

            val anyPermanentlyDenied = requiredPermissions.any {
                !shouldShowRequestPermissionRationale(it) &&
                        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            if (anyPermanentlyDenied) {
                val isFirstRequest = getPreferences(MODE_PRIVATE).getBoolean("isFirstPermissionRequest", true)
                if (!isFirstRequest) {
                    showSettingsSnackbar()
                }
                getPreferences(MODE_PRIVATE).edit().putBoolean("isFirstPermissionRequest", false).apply()
            }
        }
    }

    private fun showSettingsSnackbar() {
        Snackbar.make(
            binding.root,
            "Camera permission is required. Please enable it in settings.",
            Snackbar.LENGTH_LONG
        ).setAction("Settings") {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            val uri = Uri.fromParts("package", packageName, null)
            intent.data = uri
            startActivity(intent)
        }.show()
    }

    private fun showImagePickerDialog() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Cancel")
        AlertDialog.Builder(this)
            .setTitle("Change Profile Picture")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> openCamera()
                    1 -> openGallery()
                    2 -> dialog.dismiss()
                }
            }
            .show()
    }

    private fun openCamera() {
        createImageUri()?.let { uri ->
            tempImageUri = uri
            takePictureLauncher.launch(uri)
        }
    }
    private fun openGallery() {
        pickImageLauncher.launch("image/*")
    }

    private fun createImageUri(): Uri? {
        return try {
            val imageFile = File(filesDir, "temp_avatar_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(this, "${applicationContext.packageName}.provider", imageFile)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not create image file.", Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun setAndSaveAvatar(uri: Uri) {
        binding.settingsProfileImage.setImageURI(uri)
        viewModel.saveProfilePicture(this, uri)
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                // Case 1: Permission is already granted.
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    scheduleNotifications(true)
                }
                // Case 2: We need to show a rationale for why we need the permission.
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    AlertDialog.Builder(this)
                        .setTitle("Permission Needed")
                        .setMessage("To send you daily task reminders, Tasklyy needs permission to show notifications.")
                        .setPositiveButton("OK") { _, _ ->
                            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        .setNegativeButton("Cancel") { dialog, _ ->
                            binding.switchNotifications.isChecked = false // Revert switch state
                            dialog.dismiss()
                        }
                        .show()
                }
                // Case 3: First time asking or user previously selected "Don't ask again".
                else -> {
                    requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            // For older Android versions (below 13), no runtime permission is needed.
            scheduleNotifications(true)
        }
    }

    private fun scheduleNotifications(isEnabled: Boolean) {
        val hour = 9 // A good default
        val minute = 0
        viewModel.onNotificationSettingChanged(isEnabled, hour, minute)

        if (isEnabled) {
            Toast.makeText(this, "Daily notifications enabled for $hour:00 AM", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Notifications disabled", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showThemePopupMenu(anchorView: View) {
        val popup = PopupMenu(this, anchorView)
        popup.menuInflater.inflate(R.menu.theme_menu, popup.menu)

        popup.setOnMenuItemClickListener { item ->
            val newMode = when (item.itemId) {
                R.id.theme_light -> ThemePrefsHelper.THEME_LIGHT
                R.id.theme_dark -> ThemePrefsHelper.THEME_DARK
                R.id.theme_system -> ThemePrefsHelper.THEME_SYSTEM
                else -> 99
            }
            if (newMode != 99) {
                viewModel.setThemeMode(newMode)
            }
            true
        }

        popup.show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
