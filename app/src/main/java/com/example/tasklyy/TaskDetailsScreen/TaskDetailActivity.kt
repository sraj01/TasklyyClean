package com.example.tasklyy.TaskDetailsScreen

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.MapLocationPickerActivity
import com.example.tasklyy.R
import com.example.tasklyy.TaskDetailsScreen.TaskDetailViewModel
import com.example.tasklyy.databinding.ActivityTaskDetailBinding
import dagger.hilt.android.AndroidEntryPoint
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@AndroidEntryPoint
class TaskDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTaskDetailBinding // ViewBinding variable
    private val viewModel: TaskDetailViewModel by viewModels()

    private var currentTask: Task? = null
    private var allUsersList: List<UserEntity> = emptyList()
    private lateinit var assigneeAdapter: ArrayAdapter<String>
    private lateinit var statusAdapter: ArrayAdapter<String>

    // Store the task's current location address, updated by the map picker or loaded from DB
    private var taskAddress: String? = null

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
    }

    private val mapLocationPickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val data: Intent? = result.data
                taskAddress = data?.getStringExtra(MapLocationPickerActivity.Companion.EXTRA_ADDRESS)
                binding.tvTaskDetailSelectedLocation.text = taskAddress ?: getString(R.string.location) // Correct ID
                Log.d("TaskDetailActivity", "New location address selected for detail: $taskAddress")
            } else {
                Log.d("TaskDetailActivity", "Location picking cancelled or failed for Task Detail.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskDetailBinding.inflate(layoutInflater) // Inflate using ViewBinding
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarTaskDetail)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupSpinners()
        observeViewModel()
        setupListeners()
    }

    private fun setupSpinners() {
        assigneeAdapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_item, mutableListOf<String>())
        assigneeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spTaskDetailAssignee.adapter = assigneeAdapter
        // No complex logic needed in onItemSelected here if saveTaskChanges() reads current spinner value

        statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, mutableListOf())
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spTaskDetailStatus.adapter = statusAdapter
    }

    private fun observeViewModel() {
        viewModel.task.observe(this) { task ->
            if (task != null) {
                currentTask = task
                taskAddress = task.locationAddress // Initialize from loaded task
                populateUI(task)
                // Selections for spinners might need to be re-applied here
                // if allUsers or statusOptions load *after* the task
                updateAssigneeSpinnerSelection()
                updateStatusSpinnerSelection()
            } else {
                // Handle task not found or deleted while viewing
                if (viewModel.taskId == null || viewModel.taskId == 0) {
                    Toast.makeText(this, getString(R.string.error_task_not_found), Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, getString(R.string.error_task_deleted), Toast.LENGTH_SHORT).show()
                }
                finish() // Finish if task is not available
            }
        }

        viewModel.allUsers.observe(this) { users ->
            allUsersList = users
            val userNames = users.map { it.userName }.toMutableList()
            userNames.add(0, getString(R.string.unassigned))
            assigneeAdapter.clear()
            assigneeAdapter.addAll(userNames)
            assigneeAdapter.notifyDataSetChanged()
            updateAssigneeSpinnerSelection() // Update selection when users list changes
        }

        viewModel.statusOptions.observe(this) { statuses ->
            statusAdapter.clear()
            statusAdapter.addAll(statuses)
            statusAdapter.notifyDataSetChanged()
            updateStatusSpinnerSelection() // Update selection when status options change
        }

        viewModel.updateResult.observe(this) { success ->
            if (success) {
                Toast.makeText(this, "Task updated successfully", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Failed to update task", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.deleteResult.observe(this) { success ->
            if (success) {
                Toast.makeText(this, "Task deleted successfully", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Failed to delete task", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateAssigneeSpinnerSelection() {
        currentTask?.assigneeId?.let { currentAssigneeId ->
            val userEntity = allUsersList.find { it.userId == currentAssigneeId }
            val positionInAdapter = assigneeAdapter.getPosition(userEntity?.userName ?: getString(R.string.unassigned))
            if (positionInAdapter >= 0) { // Check if item exists in adapter
                binding.spTaskDetailAssignee.setSelection(positionInAdapter)
            } else {
                binding.spTaskDetailAssignee.setSelection(0) // Default to "Unassigned"
            }
        } ?: binding.spTaskDetailAssignee.setSelection(0)
    }

    private fun updateStatusSpinnerSelection() {
        currentTask?.taskStatus?.let { statusValue ->
            val positionInAdapter = statusAdapter.getPosition(statusValue)
            if (positionInAdapter >= 0) { // Check if item exists in adapter
                binding.spTaskDetailStatus.setSelection(positionInAdapter)
            } else if (statusAdapter.count > 0) {
                binding.spTaskDetailStatus.setSelection(0) // Default to first if not found
            }
        }
    }


    private fun populateUI(task: Task) {
        supportActionBar?.title = "Edit: ${task.title}"
        binding.etTaskDetailTitle.setText(task.title)
        binding.etTaskDetailDescription.setText(task.description)

        when (task.taskPriority) {
            0 -> binding.rbTaskDetailHigh.isChecked = true
            1 -> binding.rbTaskDetailMedium.isChecked = true
            2 -> binding.rbTaskDetailLow.isChecked = true
            else -> binding.rbTaskDetailMedium.isChecked = true // Default
        }

        binding.etTaskDetailDueDate.setText(task.dueDate)
        binding.tvTaskDetailSelectedLocation.text = task.locationAddress ?: getString(R.string.location) // Correct ID
    }

    private fun setupListeners() {
        binding.etTaskDetailDueDate.setOnClickListener { showDatePickerDialog() }
        binding.tilTaskDetailDueDate.setEndIconOnClickListener { showDatePickerDialog() }

        binding.btnSaveTaskChanges.setOnClickListener {
            saveTaskChanges()
        }

        binding.btnDeleteTask.setOnClickListener {
            showDeleteConfirmationDialog()
        }

        binding.btnTaskDetailSelectLocation.setOnClickListener { // Correct ID
            val intent = Intent(this, MapLocationPickerActivity::class.java)
            taskAddress?.let { addr -> intent.putExtra(MapLocationPickerActivity.Companion.INITIAL_ADDRESS_HINT, addr) }
            mapLocationPickerLauncher.launch(intent)
        }
    }

    private fun showDatePickerDialog() {
        val localCalendar = Calendar.getInstance()
        val currentText = binding.etTaskDetailDueDate.text.toString()
        if (currentText.isNotEmpty()) {
            try {
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                sdf.parse(currentText)?.let { localCalendar.time = it }
            } catch (e: ParseException) { /* Use current date if parse fails */ }
        }
        val year = localCalendar.get(Calendar.YEAR)
        val month = localCalendar.get(Calendar.MONTH)
        val day = localCalendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDayOfMonth ->
                localCalendar.set(selectedYear, selectedMonth, selectedDayOfMonth)
                val myFormat = "dd/MM/yyyy"
                val sdf = SimpleDateFormat(myFormat, Locale.getDefault())
                binding.etTaskDetailDueDate.setText(sdf.format(localCalendar.time))
            }, year, month, day
        )
        datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000
        datePickerDialog.show()
    }

    private fun saveTaskChanges() {
        val title = binding.etTaskDetailTitle.text.toString().trim()
        val description = binding.etTaskDetailDescription.text.toString().trim()

        if (title.isEmpty()) {
            binding.etTaskDetailTitle.error = "Title cannot be empty"
            Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }
        binding.etTaskDetailTitle.error = null

        val selectedPriorityId = binding.rgTaskDetailPriority.checkedRadioButtonId
        val priority = when (selectedPriorityId) {
            binding.rbTaskDetailHigh.id -> 0
            binding.rbTaskDetailMedium.id -> 1
            binding.rbTaskDetailLow.id -> 2
            else -> currentTask?.taskPriority ?: 1
        }

        val dueDate = binding.etTaskDetailDueDate.text.toString()
        if (dueDate.isEmpty()) {
            Toast.makeText(this, "Due date cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedStatus = binding.spTaskDetailStatus.selectedItem as? String ?: currentTask?.taskStatus ?: "Todo"

        val selectedAssigneeName = binding.spTaskDetailAssignee.selectedItem as? String
        val selectedAssigneeId: Int? = if (selectedAssigneeName != null && selectedAssigneeName != getString(
                R.string.unassigned)) {
            allUsersList.find { it.userName == selectedAssigneeName }?.userId
        } else {
            null
        }

        currentTask?.let {
            val updatedTask = it.copy(
                title = title,
                description = description,
                taskPriority = priority,
                dueDate = dueDate,
                taskStatus = selectedStatus,
                assigneeId = selectedAssigneeId,
                locationAddress = this.taskAddress // Use the up-to-date member variable
            )
            viewModel.updateTask(updatedTask)
        } ?: Toast.makeText(this, "Error: Original task data not available for update.", Toast.LENGTH_SHORT).show()
    }

    private fun showDeleteConfirmationDialog() {
        currentTask?.let { taskToDelete ->
            AlertDialog.Builder(this)
                .setTitle("Delete Task")
                .setMessage("Are you sure you want to delete '${taskToDelete.title}'?")
                .setPositiveButton("Delete") { _, _ ->
                    viewModel.deleteTask(taskToDelete)
                }
                .setNegativeButton("Cancel", null)
                .show()
        } ?: Toast.makeText(this, "Cannot delete. Task data not loaded.", Toast.LENGTH_SHORT).show()
    }
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}