package com.example.tasklyy.HomeScreen

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.tasklyy.AddTaskScreen.TaskAdapter
import com.example.tasklyy.CalendarScreen.CalendarAdapter
import com.example.tasklyy.CalendarScreen.CalendarViewModel
import com.example.tasklyy.databinding.FragmentCalendarBinding
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar

@AndroidEntryPoint
class CalendarFragment : Fragment() {

    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CalendarViewModel by viewModels()

    private var calendarAdapter: CalendarAdapter? = null
    private var currentMonth: YearMonth? = null

    private lateinit var taskAdapter: TaskAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCalendarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTaskRecyclerView()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setupCustomCalendar()
        } else {
            setupNativeCalendar()
        }

        observeViewModel()
    }

    private fun setupTaskRecyclerView() {
        taskAdapter = TaskAdapter(emptyList()) {}
        binding.rvTasksForDay.adapter = taskAdapter
    }


    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupCustomCalendar() {
        currentMonth = YearMonth.now()

        binding.customCalendarHeader.visibility = View.VISIBLE
        binding.dayOfWeekHeader.visibility = View.VISIBLE
        binding.rvCalendar.visibility = View.VISIBLE
        binding.calendarViewNative.visibility = View.GONE

        calendarAdapter = CalendarAdapter { date ->
            viewModel.selectDate(date)
/*
            calendarAdapter?.selectedDate = date

            calendarAdapter?.notifyDataSetChanged()
*/
        }.also {
            binding.rvCalendar.adapter = it
        }

        binding.btnNextMonth.setOnClickListener {
            currentMonth = currentMonth?.plusMonths(1)
            updateCalendarUi()
        }
        binding.btnPreviousMonth.setOnClickListener {
            currentMonth = currentMonth?.minusMonths(1)
            updateCalendarUi()
        }

        updateCalendarUi()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updateCalendarUi() {
        val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
        binding.tvCalendarMonthYear.text = currentMonth?.format(monthYearFormatter)

        val daysInMonth = generateDaysInMonth(currentMonth!!)
        val daysWithTasks = viewModel.daysWithTasks.value ?: emptySet()
        calendarAdapter?.setDays(daysInMonth, daysWithTasks)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun generateDaysInMonth(yearMonth: YearMonth): List<LocalDate?> {
        val days = mutableListOf<LocalDate?>()
        val firstDayOfMonth = yearMonth.atDay(1)
        val lastDayOfMonth = yearMonth.atEndOfMonth()
        val firstDayOfWeek = (firstDayOfMonth.dayOfWeek.value % 7)

        for (i in 0 until firstDayOfWeek) {
            days.add(null)
        }

        var day = firstDayOfMonth
        while (!day.isAfter(lastDayOfMonth)) {
            days.add(day)
            day = day.plusDays(1)
        }
        return days
    }


    private fun setupNativeCalendar() {
        binding.customCalendarHeader.visibility = View.GONE
        binding.dayOfWeekHeader.visibility = View.GONE
        binding.rvCalendar.visibility = View.GONE
        binding.calendarViewNative.visibility = View.VISIBLE

        binding.calendarViewNative.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance().apply {
                set(year, month, dayOfMonth)
            }

            viewModel.selectDate(Calendar.getInstance().time)        }
    }


    private fun observeViewModel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            viewModel.daysWithTasks.observe(viewLifecycleOwner) {
                updateCalendarUi()
            }
        }

        viewModel.tasksForSelectedDay.observe(viewLifecycleOwner) { tasks ->
            taskAdapter.submitList(tasks)

            binding.rvTasksForDay.isVisible = tasks.isNotEmpty()

/*
            binding.tvNoTasks.isVisible = tasks.isEmpty()
*/

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val newSelectedDate = (viewModel.tasksForSelectedDay.value?.firstOrNull()?.dueDate)?.let {
                    try {
                        LocalDate.parse(it, DateTimeFormatter.ofPattern("yyyy/MM/dd"))
                    } catch (e: Exception) {
                        null
                    }
                }
                if(calendarAdapter?.selectedDate != newSelectedDate) {
                    calendarAdapter?.selectedDate = newSelectedDate
                    calendarAdapter?.notifyDataSetChanged()
                }
            }
/*
            binding.tvSelectedDayTasksTitle.isVisible = tasks.isNotEmpty()
*/

            /*if (tasks.isNotEmpty()) {
                val titleText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val dayTitleFormatter = DateTimeFormatter.ofPattern("MMMM d")
                    "Tasks for ${calendarAdapter?.selectedDate?.format(dayTitleFormatter)}"
                } else {
                    "Tasks for Selected Date"
                }
                binding.tvSelectedDayTasksTitle.text = titleText
            }*/
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
