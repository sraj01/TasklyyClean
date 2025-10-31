package com.example.tasklyy.HomeScreen

import android.content.DialogInterface
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.R
import com.example.tasklyy.ReportViewModel
import com.example.tasklyy.Utils.ChartFilter
import com.example.tasklyy.Utils.DateFilter
import com.example.tasklyy.Utils.DateUtils
import com.example.tasklyy.databinding.FragmentReportBinding
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.android.material.datepicker.MaterialDatePicker
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class ReportFragment : Fragment() {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ReportViewModel by viewModels()
    private var currentChartFilter = ChartFilter.STATUS

    private var tempSelectedDateFilter: DateFilter? = null
    private var tempSelectedStatuses: Set<String>? = null
    private var tempSelectedPriorities: Set<Int>? = null
    private var tempSelectedAssigneeId: Int? = null

    private var priorityIdToName: Map<Int, String> = mapOf(0 to "High", 1 to "Medium", 2 to "Low")
    private var availableStatuses: List<String> = emptyList()
    private var assigneeNameMap: Map<String, Int> = emptyMap()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupPieChartStyle()
        setupFilterListeners()
        observeViewModel()
    }

    private fun observeViewModel() {
        viewModel.reportData.observe(viewLifecycleOwner) { data ->
            updateAssigneeFilter(data.users)
            applyAllFilters()
        }

        viewModel.distinctStatuses.observe(viewLifecycleOwner) { statuses ->
            availableStatuses = statuses.sorted()
        }

        viewModel.tasksInDateRange.observe(viewLifecycleOwner) {
            applyAllFilters()
        }

        viewModel.selectedDateFilter.observe(viewLifecycleOwner) { filter ->
            tempSelectedDateFilter = filter
            val text = when (filter) {
                DateFilter.TODAY -> "Today"
                DateFilter.THIS_WEEK -> "This Week"
                DateFilter.THIS_MONTH -> "This Month"
                DateFilter.CUSTOM -> "Custom"
                null -> "All Dates"
            }
            binding.dateFilterAutoComplete.setText(text, false)
        }

        viewModel.selectedStatuses.observe(viewLifecycleOwner) { statuses ->
            tempSelectedStatuses = statuses
            val text = if (statuses.isNullOrEmpty()) "All" else statuses.joinToString()
            binding.statusFilterText.setText(text)
        }

        viewModel.selectedPriorities.observe(viewLifecycleOwner) { priorities ->
            tempSelectedPriorities = priorities
            val priorityNames = priorities?.mapNotNull { priorityIdToName[it] }
            val text = if (priorityNames.isNullOrEmpty()) "All" else priorityNames.joinToString()
            binding.priorityFilterText.setText(text)
        }

        viewModel.selectedAssigneeId.observe(viewLifecycleOwner) { selectedId ->
            tempSelectedAssigneeId = selectedId
            val name = assigneeNameMap.entries.find { it.value == selectedId }?.key ?: "All"
            binding.assigneeAutoCompleteText.setText(name, false)
        }
    }

    private fun updateAssigneeFilter(users: List<UserEntity>) {
        val dynamicMap = mutableMapOf("All" to 0)
        users.sortedBy { it.userName }.forEach { user ->
            dynamicMap[user.userName] = user.userId
        }
        this.assigneeNameMap = dynamicMap
        val assigneeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, assigneeNameMap.keys.toList())
        binding.assigneeAutoCompleteText.setAdapter(assigneeAdapter)
    }

    private fun setupFilterListeners() {
        binding.filterIcon.setOnClickListener {
            syncTempFiltersWithViewModel()
            binding.drawerLayout.openDrawer(GravityCompat.END)
        }

        binding.clearFiltersText.setOnClickListener {
            viewModel.clearAllFilters()
            binding.drawerLayout.closeDrawer(GravityCompat.END)
        }

        binding.applyFiltersText.setOnClickListener {
            val listAfterApplying = getFilteredList(
                tempSelectedDateFilter,
                tempSelectedStatuses,
                tempSelectedPriorities,
                tempSelectedAssigneeId
            )

            if (listAfterApplying.isEmpty()) {
                Toast.makeText(requireContext(), "No tasks match the selected filters.", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.setDateFilter(tempSelectedDateFilter)
                viewModel.selectStatuses(tempSelectedStatuses ?: emptySet())
                viewModel.selectPriorities(tempSelectedPriorities ?: emptySet())
                viewModel.selectAssignee(tempSelectedAssigneeId)

                binding.drawerLayout.closeDrawer(GravityCompat.END)
            }
        }


        val dateItems = listOf("All Dates", "Today", "This Week", "This Month", "Custom")
        val dateAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, dateItems)
        binding.dateFilterAutoComplete.setAdapter(dateAdapter)
        binding.dateFilterAutoComplete.setOnItemClickListener { _, _, position, _ ->
            when (position) {
                0 -> tempSelectedDateFilter = null
                1 -> tempSelectedDateFilter = DateFilter.TODAY
                2 -> tempSelectedDateFilter = DateFilter.THIS_WEEK
                3 -> tempSelectedDateFilter = DateFilter.THIS_MONTH
                4 -> showCustomDateRangePicker()
            }
        }

        binding.statusFilterText.setOnClickListener {
            currentChartFilter = ChartFilter.STATUS
            showStatusSelectionDialog()
        }

        binding.priorityFilterText.setOnClickListener {
            currentChartFilter = ChartFilter.PRIORITY
            showPrioritySelectionDialog()
        }

        binding.assigneeAutoCompleteText.setOnItemClickListener { _, _, position, _ ->
            currentChartFilter = ChartFilter.ASSIGNEE
            val selectedName = binding.assigneeAutoCompleteText.adapter.getItem(position) as String
            val selectedId = assigneeNameMap[selectedName]
            tempSelectedAssigneeId = if (selectedId == 0) null else selectedId
        }
    }

    private fun syncTempFiltersWithViewModel() {
        tempSelectedDateFilter = viewModel.selectedDateFilter.value
        tempSelectedStatuses = viewModel.selectedStatuses.value
        tempSelectedPriorities = viewModel.selectedPriorities.value
        tempSelectedAssigneeId = viewModel.selectedAssigneeId.value
    }

    private fun showStatusSelectionDialog() {
        val dialogItems = arrayOf("All") + availableStatuses.toTypedArray()
        val checkedItems = BooleanArray(dialogItems.size)
        val tempDialogSelections = (tempSelectedStatuses ?: emptySet()).toMutableSet()

        fun updateCheckedStates() {
            val allSelected = if (availableStatuses.isNotEmpty()) tempDialogSelections.size == availableStatuses.size else false
            checkedItems[0] = allSelected
            availableStatuses.forEachIndexed { index, status ->
                checkedItems[index + 1] = status in tempDialogSelections
            }
        }

        updateCheckedStates()

        AlertDialog.Builder(requireContext())
            .setTitle("Select Status")
            .setMultiChoiceItems(dialogItems, checkedItems) { dialog, which, isChecked ->
                val listView = (dialog as AlertDialog).listView

                if (which == 0) {
                    if (isChecked) tempDialogSelections.addAll(availableStatuses) else tempDialogSelections.clear()
                    for (i in 1 until checkedItems.size) { checkedItems[i] = isChecked }
                    listView.invalidateViews()
                } else {
                    val clickedStatus = dialogItems[which]
                    if (isChecked) tempDialogSelections.add(clickedStatus) else tempDialogSelections.remove(clickedStatus)
                    checkedItems[0] = tempDialogSelections.size == availableStatuses.size
                    listView.invalidateViews()
                }
            }
            .setPositiveButton("OK") { dialog, _ ->
                tempSelectedStatuses = if (tempDialogSelections.size == availableStatuses.size) emptySet() else tempDialogSelections
                val text = if (tempSelectedStatuses.isNullOrEmpty()) "All" else tempSelectedStatuses!!.joinToString()
                binding.statusFilterText.setText(text)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPrioritySelectionDialog() {
        val priorityNames = arrayOf("All") + priorityIdToName.values.toTypedArray()
        val checkedItems = BooleanArray(priorityNames.size)

        val tempDialogSelections = (tempSelectedPriorities ?: emptySet()).toMutableSet()

        fun updateCheckedStates() {
            val allSelected = if (priorityIdToName.isNotEmpty()) tempDialogSelections.size == priorityIdToName.size else false
            checkedItems[0] = allSelected
            priorityIdToName.keys.forEachIndexed { index, id ->
                checkedItems[index + 1] = id in tempDialogSelections
            }
        }

        updateCheckedStates()

        AlertDialog.Builder(requireContext())
            .setTitle("Select Priority")
            .setMultiChoiceItems(priorityNames, checkedItems) { dialog, which, isChecked ->
                val listView = (dialog as AlertDialog).listView

                if (which == 0) {
                    if (isChecked) tempDialogSelections.addAll(priorityIdToName.keys) else tempDialogSelections.clear()
                    for (i in 1 until checkedItems.size) { checkedItems[i] = isChecked }
                    listView.invalidateViews()
                } else {
                    val clickedId = priorityIdToName.keys.elementAt(which - 1)
                    if (isChecked) tempDialogSelections.add(clickedId) else tempDialogSelections.remove(clickedId)
                    checkedItems[0] = tempDialogSelections.size == priorityIdToName.size
                    listView.invalidateViews()
                }
            }
            .setPositiveButton("OK") { dialog, _ ->
                tempSelectedPriorities = if (tempDialogSelections.size == priorityIdToName.size) emptySet() else tempDialogSelections
                val priorityNamesResult = tempSelectedPriorities?.mapNotNull { priorityIdToName[it] }
                val text = if (priorityNamesResult.isNullOrEmpty()) "All" else priorityNamesResult.joinToString()
                binding.priorityFilterText.setText(text)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun getFilteredList(dateFilter: DateFilter?, statuses: Set<String>?, priorities: Set<Int>?, assigneeId: Int?): List<Task> {
        val masterTaskList = viewModel.reportData.value?.tasks.orEmpty()

        val baseList = if (dateFilter == null) {
            masterTaskList
        } else {
            val dateRangeTaskIds = viewModel.tasksInDateRange.value?.map { it.id }?.toSet() ?: emptySet()
            masterTaskList.filter { it.id in dateRangeTaskIds }
        }

        var filteredList = baseList

        if (!statuses.isNullOrEmpty()) {
            filteredList = filteredList.filter { it.taskStatus in statuses }
        }

        if (!priorities.isNullOrEmpty()) {
            filteredList = filteredList.filter { it.taskPriority in priorities }
        }

        if (assigneeId != null) {
            filteredList = filteredList.filter { it.assigneeId == assigneeId }
        }

        return filteredList
    }

    private fun applyAllFilters() {
        val filteredList = getFilteredList(
            viewModel.selectedDateFilter.value,
            viewModel.selectedStatuses.value,
            viewModel.selectedPriorities.value,
            viewModel.selectedAssigneeId.value
        )
        updateChartWithData(filteredList)
    }

    private fun updateChartWithData(tasks: List<Task>) {
        val chartGroupLabel = currentChartFilter.name.lowercase(Locale.getDefault())
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }

        val chartLabel = "Tasks by $chartGroupLabel"

        val entries = when (currentChartFilter) {
            ChartFilter.STATUS -> generateStatusEntries(tasks)
            ChartFilter.PRIORITY -> generatePriorityEntries(tasks)
            ChartFilter.ASSIGNEE -> generateAssigneeEntries(tasks)
        }

        if (entries.isEmpty()) {
            showEmptyChart()
        } else {
            populateChart(entries, chartLabel)
        }
    }

    private fun generateStatusEntries(tasks: List<Task>): List<PieEntry> {
        val startOfToday = DateUtils.getTodayStartMillis()
        return tasks.groupBy { task ->
            val dueDateMs = DateUtils.parseDateStringToLong(task.dueDate)
            if (task.taskStatus != "Done" && dueDateMs > 0 && dueDateMs < startOfToday) {
                "Overdue"
            } else {
                task.taskStatus
            }
        }.map { (status, taskList) -> PieEntry(taskList.size.toFloat(), status) }
    }


    private fun generatePriorityEntries(tasks: List<Task>): List<PieEntry> {
        return tasks.groupBy { it.taskPriority }
            .map { (priorityId, taskList) ->
                val name = priorityIdToName[priorityId] ?: "Unknown"
                PieEntry(taskList.size.toFloat(), name)
            }
    }


    private fun generateAssigneeEntries(tasks: List<Task>): List<PieEntry> {
        val idToNameMap = assigneeNameMap.entries.associate { (name, id) -> id to name }

        return tasks.groupBy { it.assigneeId }
            .map { (assigneeId, taskList) ->
                val name = when {
                    assigneeId != null && assigneeId != 0 -> idToNameMap[assigneeId] ?: "User $assigneeId"
                    else -> "Unassigned"
                }
                PieEntry(taskList.size.toFloat(), name)
            }
    }

    private fun populateChart(entries: List<PieEntry>, chartLabel: String) {
        val dataSet = PieDataSet(entries, "").apply {
            colors = ColorTemplate.MATERIAL_COLORS.toList() + ColorTemplate.VORDIPLOM_COLORS.toList()
            sliceSpace = 3f
            yValuePosition = PieDataSet.ValuePosition.INSIDE_SLICE
        }

        val pieData = PieData(dataSet).apply {
            setValueFormatter(PercentFormatter(binding.pieChart))
            setValueTextSize(14f)
            setValueTextColor(Color.WHITE)
        }

        binding.pieChart.apply {
            data = pieData
            centerText = chartLabel
            setDrawEntryLabels(false)
            invalidate()
            animateY(1000, Easing.EaseInOutQuad)
        }
    }

    private fun showEmptyChart() {
        binding.pieChart.clear()
        binding.pieChart.data?.clearValues()
        binding.pieChart.setNoDataText("No tasks found for the selected filters.")
        binding.pieChart.setNoDataTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
        binding.pieChart.invalidate()
    }

    private fun setupPieChartStyle() {
        binding.pieChart.apply {
            isDrawHoleEnabled = true
            setHoleColor(Color.TRANSPARENT)
            setUsePercentValues(true)
            description.isEnabled = false

            legend.apply {
                isEnabled = true
                verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM
                horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER
                orientation = com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL
                setDrawInside(false)
                isWordWrapEnabled = true
            }

            setDrawEntryLabels(false)
            setCenterTextSize(16f)
            setCenterTextColor(Color.BLACK)
        }
    }

    private fun showCustomDateRangePicker() {
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText("Select date range")
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            val startMillis = selection.first ?: return@addOnPositiveButtonClickListener
            val endMillis = selection.second ?: return@addOnPositiveButtonClickListener

            val formatter = java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.getDefault())
            val startDate = formatter.format(java.util.Date(startMillis))
            val endDate = formatter.format(java.util.Date(endMillis))

            viewModel.setCustomRange(startDate, endDate)
        }

        picker.show(parentFragmentManager, "DATE_PICKER_TAG")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
