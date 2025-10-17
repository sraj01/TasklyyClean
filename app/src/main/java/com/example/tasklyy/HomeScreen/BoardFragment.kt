package com.example.tasklyy.HomeScreen

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tasklyy.AddTaskScreen.TaskAdapter
import com.example.tasklyy.Local.DB.UserEntity
import com.example.tasklyy.R
import com.example.tasklyy.AddTaskScreen.AddTaskViewModel
import com.example.tasklyy.AddTaskScreen.ActiveFilter
import com.example.tasklyy.TaskDetailsScreen.TaskDetailActivity
import com.example.tasklyy.databinding.FragmentBoardBinding
import com.google.android.material.chip.Chip
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BoardFragment : Fragment() {

    private var _binding: FragmentBoardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AddTaskViewModel by viewModels()
    private lateinit var taskAdapter: TaskAdapter
    private var usersForAssigneePopup: List<UserEntity> = emptyList()

    companion object {
        const val STATUS_TODO = "Todo"
        const val STATUS_IN_PROGRESS = "InProgress"
        const val STATUS_DONE = "Done"
        const val ALL_ASSIGNEES_MENU_ID = -1
        const val ALL_STATUSES_MENU_ID = -2
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBoardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupFilterChipsListeners()
        setupSearchView()
        observeViewModelData()
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(emptyList()) { clickedTask ->
            Log.d("BoardFragment", "Task clicked: ID ${clickedTask.id}, Title: ${clickedTask.title}")
            val intent = Intent(requireContext(), TaskDetailActivity::class.java).apply {
                putExtra(TaskDetailActivity.EXTRA_TASK_ID, clickedTask.id)
            }
            startActivity(intent)
        }
        binding.recyclerrview.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }
    }

    private fun observeViewModelData() {
        viewModel.tasksToDisplay.observe(viewLifecycleOwner) { tasks ->
            tasks?.let {
                Log.d("BoardFragment", "Observer: Updating UI with ${it.size} tasks.")
                taskAdapter.submitList(it)
                val currentSearchQuery = binding.SearchTitle.query?.toString()
                if (!currentSearchQuery.isNullOrEmpty()) {
                    taskAdapter.filter.filter(currentSearchQuery)
                }
            }
        }

        viewModel.allUsersForAssigneeFilter.observe(viewLifecycleOwner) { users ->
            usersForAssigneePopup = users ?: emptyList()
            Log.d("BoardFragment", "Fetched ${usersForAssigneePopup.size} users for assignee popup.")

            val userMap = users?.associate { it.userId to it.userName } ?: emptyMap()

            taskAdapter.updateUserMap(userMap)
        }


        viewModel.activeFilterType.observe(viewLifecycleOwner) {
            updateChipStates()
        }
        viewModel.statusFilterArgument.observe(viewLifecycleOwner) {
            updateChipStates()
        }
        viewModel.selectedAssigneeUserId.observe(viewLifecycleOwner) {
            updateChipStates()
        }
    }

    private fun updateChipStates() {
        val activeFilter = viewModel.activeFilterType.value
        val selectedStatus = viewModel.statusFilterArgument.value
        val selectedAssigneeId = viewModel.selectedAssigneeUserId.value

        val shouldStatusBeChecked = (activeFilter == ActiveFilter.STATUS && selectedStatus != null)
        val shouldAssigneeBeChecked = (activeFilter == ActiveFilter.ASSIGNEE && selectedAssigneeId != null)
        val shouldDueDateBeChecked = (activeFilter == ActiveFilter.DUE_DATE)

        binding.chipStatus.isChecked = shouldStatusBeChecked
        binding.chipAssignee.isChecked = shouldAssigneeBeChecked
        binding.chipDuedate.isChecked = shouldDueDateBeChecked

        binding.chipStatus.text = if (shouldStatusBeChecked) selectedStatus else getString(R.string.status)
        binding.chipAssignee.text = if (shouldAssigneeBeChecked) {
            usersForAssigneePopup.find { it.userId == selectedAssigneeId }?.userName ?: getString(R.string.assignee)
        } else {
            getString(R.string.assignee)
        }
    }

    private fun setupFilterChipsListeners() {
        binding.filterChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            if (binding.SearchTitle.query.isNotEmpty()) {
                binding.SearchTitle.setQuery("", false)
                taskAdapter.filter.filter("")
            }
            if (checkedIds.isEmpty()) {
                viewModel.clearAllFilters()
            }
        }

        binding.chipStatus.setOnClickListener {
            if (binding.SearchTitle.query.isNotEmpty()) {
                binding.SearchTitle.setQuery("", false)
                taskAdapter.filter.filter("")
            }
            showStatusSelectionPopup(binding.chipStatus)
        }

        binding.chipAssignee.setOnClickListener {
            if (binding.SearchTitle.query.isNotEmpty()) {
                binding.SearchTitle.setQuery("", false)
                taskAdapter.filter.filter("")
            }
            showAssigneeSelectionPopup(binding.chipAssignee)
        }

        binding.chipDuedate.setOnClickListener {
            if (binding.SearchTitle.query.isNotEmpty()) {
                binding.SearchTitle.setQuery("", false)
                taskAdapter.filter.filter("")
            }
            if (viewModel.activeFilterType.value == ActiveFilter.DUE_DATE) {
                viewModel.clearDueDateFilter()
            } else {
                viewModel.applyDueDateFilter()
            }
        }
    }

    private fun showStatusSelectionPopup(anchor: Chip) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add(0, ALL_STATUSES_MENU_ID, 0, getString(R.string.all_statuses))
        popup.menu.add(0, R.id.status_todo, 1, STATUS_TODO)
        popup.menu.add(0, R.id.status_inprogress, 2, STATUS_IN_PROGRESS)
        popup.menu.add(0, R.id.status_done, 3, STATUS_DONE)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                ALL_STATUSES_MENU_ID -> viewModel.clearStatusFilter()
                R.id.status_todo -> viewModel.applyStatusFilter(STATUS_TODO)
                R.id.status_inprogress -> viewModel.applyStatusFilter(STATUS_IN_PROGRESS)
                R.id.status_done -> viewModel.applyStatusFilter(STATUS_DONE)
            }
            true
        }
        popup.show()
    }

    private fun showAssigneeSelectionPopup(anchor: Chip) {
        if (usersForAssigneePopup.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.no_assignees_available), Toast.LENGTH_SHORT).show()
            return
        }

        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add(0, ALL_ASSIGNEES_MENU_ID, 0, getString(R.string.all_assignees_menu_item))
        usersForAssigneePopup.forEachIndexed { index, user ->
            popup.menu.add(0, user.userId, index + 1, user.userName)
        }

        popup.setOnMenuItemClickListener { item ->
            if (item.itemId == ALL_ASSIGNEES_MENU_ID) {
                viewModel.clearAssigneeFilter()
            } else {
                viewModel.applyAssigneeFilter(item.itemId)
            }
            true
        }
        popup.show()
    }

    private fun setupSearchView() {
        binding.SearchTitle.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                taskAdapter.filter.filter(query)
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                taskAdapter.filter.filter(newText)
                return false
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
