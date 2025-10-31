package com.example.tasklyy.AddTaskScreen

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.distinctUntilChanged
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.R
import com.example.tasklyy.AddTaskScreen.AddTaskViewModel
import com.example.tasklyy.Local.DB.UserDao
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.databinding.AddTaskScreenBinding
import com.example.tasklyy.MapLocationPickerActivity
import com.example.tasklyy.Utils.DateUtils
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class AddTaskScreen : AppCompatActivity() {

    private lateinit var binding: AddTaskScreenBinding
    private val calendar = Calendar.getInstance()
    private val viewModel: AddTaskViewModel by viewModels()

    private var selectedAssigneeId: Int? = null
    private var selectedPriority: Int = 1
    private var selectedStatus: String = "Todo"

    private var selectedAddress: String? = null

    private var selectedTitle: String? = null 

    private val mapLocationPickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                selectedTitle = data?.getStringExtra(MapLocationPickerActivity.EXTRA_TITLE)
                selectedAddress = data?.getStringExtra(MapLocationPickerActivity.EXTRA_ADDRESS)

                updateLocationUI()

                Log.d("AddTaskScreen", "Location selected: $selectedTitle - $selectedAddress")
            } else {
                Log.d("AddTaskScreen", "Location picking cancelled or failed for AddTaskScreen.")
            }
        }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = AddTaskScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarAddTask)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setupPriorityRadioGroup()
        setupStatusSpinner()
        setupAssigneeSpinner()
        setupDatePicker()
        setupLocationPickerButton()
        setupSaveButton()
        updateLocationUI()

    }

      override fun onSupportNavigateUp(): Boolean {
               onBackPressedDispatcher.onBackPressed()
               return true
    }
    private fun updateLocationUI() {

        if (selectedAddress != null || selectedTitle != null) {
            binding.locationDetailsLayout.visibility = View.VISIBLE
            binding.tvNoLocationSelected.visibility = View.GONE
            binding.tvLocationTitle.text = selectedTitle ?: "Location"
            binding.tvLocationAddress.text = selectedAddress ?: ""
            binding.btnSelectLocation.text = getString(R.string.change_location)
        } else {
            binding.locationDetailsLayout.visibility = View.GONE
            binding.tvNoLocationSelected.visibility = View.VISIBLE
            binding.btnSelectLocation.text = getString(R.string.select_location)
        }
    }


    private fun setupPriorityRadioGroup() {
        binding.rgPriority.check(R.id.rbMedium)
        binding.rgPriority.setOnCheckedChangeListener { _, checkedId ->
            selectedPriority = when (checkedId) {
                R.id.rbHigh -> 0
                R.id.rbMedium -> 1
                R.id.rbLow -> 2
                else -> 1
            }
        }
    }

    private fun setupStatusSpinner() {
        val statuses = resources.getStringArray(R.array.status_array).toList()
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statuses)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spStatus.adapter = adapter
        val todoPosition = statuses.indexOf("Todo")
        if (todoPosition >= 0) {
            binding.spStatus.setSelection(todoPosition)
        }

        binding.spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedStatus = statuses[position]
            }
            override fun onNothingSelected(parent: AdapterView<*>) {
                selectedStatus = statuses[0]
            }
        }
    }

    private fun setupAssigneeSpinner() {
        viewModel.allUsersForAssigneeFilter.observe(this) { userList ->
            val mutableUserList = userList?.toMutableList() ?: mutableListOf()

            val userNames = mutableUserList.map { it.userName }.toMutableList()
            val unassignedString = getString(R.string.unassigned)
            userNames.add(0, unassignedString)

            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, userNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spAssignee.adapter = adapter

            binding.spAssignee.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                    if (position == 0) {
                        selectedAssigneeId = null
                    } else {
                        selectedAssigneeId = mutableUserList.getOrNull(position - 1)?.userId
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>) {
                    selectedAssigneeId = null
                }
            }
        }
    }

    private fun setupDatePicker() {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, monthOfYear, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, monthOfYear)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            updateDateInView()
        }

        binding.dateInputLayout.setEndIconOnClickListener {
            DatePickerDialog(this, dateSetListener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).apply {
                datePicker.minDate = System.currentTimeMillis() - 1000
            }.show()
        }
        binding.dateEditText.setOnClickListener {
            binding.dateInputLayout.performClick()
        }
    }

    private fun updateDateInView() {
        val myFormat = "yyyy/MM/dd"
        val sdf = SimpleDateFormat(myFormat, Locale.getDefault())
        binding.dateEditText.setText(sdf.format(calendar.time))
    }

    private fun setupLocationPickerButton() {
        binding.btnSelectLocation.setOnClickListener {
            val intent = Intent(this, MapLocationPickerActivity::class.java)
            selectedAddress?.let { addr -> intent.putExtra(MapLocationPickerActivity.INITIAL_ADDRESS_HINT, addr) }
            mapLocationPickerLauncher.launch(intent)
        }
    }

    private fun setupSaveButton() {
        binding.btnSubmit.setOnClickListener {
            val title = binding.etTitle.text.toString().trim()
            val description = binding.etDescription.text.toString().trim()
            val dueDate = binding.dateEditText.text.toString().trim()

            if (title.isEmpty()) {
                binding.etTitle.error = "Title cannot be empty"
                Toast.makeText(this, "Please enter a title", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            binding.etTitle.error = null

            if (dueDate.isEmpty()) {
                Toast.makeText(this, "Please select a due date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fullLocationString = if (selectedTitle != null || selectedAddress != null) {
                listOfNotNull(selectedTitle, selectedAddress).joinToString("\n")
            } else {
                null
            }

            val task = Task(
                title = title,
                description = description,
                taskPriority = selectedPriority,
                assigneeId = selectedAssigneeId,
                dueDate = dueDate,
                taskStatus = selectedStatus,
                locationAddress = fullLocationString
            )

            viewModel.saveTask(task)
            Toast.makeText(this, "Task saved!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}

enum class ActiveFilter {
    NONE,
    STATUS,
    DUE_DATE,
    ASSIGNEE
}

@HiltViewModel
class AddTaskViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val userDao: UserDao
) : ViewModel() {

    private val _activeFilterType = MutableLiveData(ActiveFilter.NONE)
    val activeFilterType: LiveData<ActiveFilter> get() = _activeFilterType.distinctUntilChanged() // Prevent unnecessary updates if the value is the same

    private val _statusFilterArgument = MutableLiveData<String?>(null)
    val statusFilterArgument: LiveData<String?> get() = _statusFilterArgument.distinctUntilChanged()

    private val _selectedAssigneeUserId = MutableLiveData<Int?>(null)
    val selectedAssigneeUserId: LiveData<Int?> get() = _selectedAssigneeUserId.distinctUntilChanged()

    val allUsersForAssigneeFilter: LiveData<List<UserEntity>> = userDao.getAllUsers()

    val tasksToDisplay: LiveData<List<Task>> = _activeFilterType.switchMap { filterType ->
        Log.d("AddTaskViewModel", "tasksToDisplay: ActiveFilterType changed to $filterType")
        when (filterType) {
            ActiveFilter.STATUS -> _statusFilterArgument.switchMap { status ->
                Log.d("AddTaskViewModel", "tasksToDisplay: StatusFilterArgument changed to $status")
                if (status != null) {
                    taskRepository.getTasksByStatus(status)
                } else {

                    taskRepository.getAllTasks()
                }
            }
            ActiveFilter.DUE_DATE -> {
                Log.d("AddTaskViewModel", "tasksToDisplay: Applying DueDate filter.")
                val todayStart = DateUtils.getTodayStartMillis()
                val todayEnd = DateUtils.getTodayEndMillis()
                taskRepository.getTasksDueToday(todayStart, todayEnd)
            }
            ActiveFilter.ASSIGNEE -> _selectedAssigneeUserId.switchMap { userId ->
                Log.d("AddTaskViewModel", "tasksToDisplay: SelectedAssigneeUserId changed to $userId")
                if (userId != null) {
                    taskRepository.getTasksByAssignee(userId)
                } else {
                    taskRepository.getAllTasks()
                }
            }
            ActiveFilter.NONE -> {
                Log.d("AddTaskViewModel", "tasksToDisplay: No active filter (NONE). Getting all tasks.")
                taskRepository.getAllTasks()
            }
        }
    }.distinctUntilChanged()

    fun applyStatusFilter(status: String) {
        Log.d("AddTaskViewModel", "applyStatusFilter: $status")
        _statusFilterArgument.value = status
        _selectedAssigneeUserId.value = null
        if (_activeFilterType.value != ActiveFilter.STATUS) {
            _activeFilterType.value = ActiveFilter.STATUS
        }
    }

    fun clearStatusFilter() {
        Log.d("AddTaskViewModel", "clearStatusFilter called.")
        _statusFilterArgument.value = null
        if (_activeFilterType.value == ActiveFilter.STATUS) {
            _activeFilterType.value = ActiveFilter.NONE
        }
    }

    fun applyDueDateFilter() {
        Log.d("AddTaskViewModel", "applyDueDateFilter")
        _statusFilterArgument.value = null
        _selectedAssigneeUserId.value = null
        if (_activeFilterType.value != ActiveFilter.DUE_DATE) {
            _activeFilterType.value = ActiveFilter.DUE_DATE
        }
    }

    fun clearDueDateFilter() {
        Log.d("AddTaskViewModel", "clearDueDateFilter called.")
        if (_activeFilterType.value == ActiveFilter.DUE_DATE) {
            _activeFilterType.value = ActiveFilter.NONE
        }
    }

    fun applyAssigneeFilter(userId: Int?) {
        Log.d("AddTaskViewModel", "applyAssigneeFilter: UserID $userId")
        _selectedAssigneeUserId.value = userId
        _statusFilterArgument.value = null
        if (_activeFilterType.value != ActiveFilter.ASSIGNEE) {
            _activeFilterType.value = ActiveFilter.ASSIGNEE
        }
    }

    fun clearAssigneeFilter() {
        Log.d("AddTaskViewModel", "clearAssigneeFilter called.")
        _selectedAssigneeUserId.value = null
        if (_activeFilterType.value == ActiveFilter.ASSIGNEE) {
            _activeFilterType.value = ActiveFilter.NONE
        }
    }

    fun clearAllFilters() {
        Log.d("AddTaskViewModel", "clearAllFilters called.")
        _statusFilterArgument.value = null
        _selectedAssigneeUserId.value = null
        if (_activeFilterType.value != ActiveFilter.NONE) {
            _activeFilterType.value = ActiveFilter.NONE
        }
    }


    fun saveTask(task: Task) {
        viewModelScope.launch {
            Log.d("AddTaskViewModel", "Saving task: ${task.title}")
            taskRepository.insertTask(task)
        }
    }
}