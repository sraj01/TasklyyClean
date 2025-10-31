package com.example.tasklyy.AddTaskScreen

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.tasklyy.Local.DB.taskData.Task
import com.example.tasklyy.R
import com.example.tasklyy.databinding.ListItemBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.collections.get
import android.util.TypedValue
import android.content.Context


class TaskAdapter(
    initialList: List<Task>,
    private val onTaskClicked: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>(), Filterable {

    private var sourceList: List<Task> = initialList.toList()
    private var displayedList: MutableList<Task> = initialList.toMutableList()
    private var userMap: Map<Int, String> = emptyMap()

    inner class TaskViewHolder(private val binding: ListItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(task: Task) {
            val context = binding.root.context
            binding.apply {
                taskTitle.text = task.title
                taskDate.text = task.dueDate
                userAssignee.text = userMap[task.assigneeId] ?: context.getString(R.string.unassigned)

                // --- Overdue Date Coloring ---
                val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
                try {
                    val dueDate = sdf.parse(task.dueDate)
                    val today = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.time

                    if (dueDate != null && dueDate.before(today) && task.taskStatus != "Done") {
                        taskDate.setTextColor(ContextCompat.getColor(context, R.color.soft_red_text))
                    } else {
                        taskDate.setTextColor(getThemeColor(context, R.attr.dueDateColor))                    }
                } catch (e: Exception) {
                    taskDate.setTextColor(ContextCompat.getColor(context, android.R.color.secondary_text_light))
                }

                chipTaskStatus.text = task.taskStatus
                when (task.taskStatus) {
                    "Todo" -> {
                        chipTaskStatus.setChipBackgroundColorResource(R.color.soft_red_background)
                        chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.soft_red_text))
                    }
                    "InProgress" -> {
                        chipTaskStatus.setChipBackgroundColorResource(R.color.soft_blue_background)
                        chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.soft_blue_text))
                    }
                    "Done" -> {
                        chipTaskStatus.setChipBackgroundColorResource(R.color.soft_green_background)
                        chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.soft_green_text))
                    }
                    else -> {
                        chipTaskStatus.setChipBackgroundColorResource(R.color.grey)
                        chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.grey))
                    }
                }

                when (task.taskPriority) {
                    0 -> { // High
                        chipTaskPriority.text = context.getString(R.string.priority_high)
                        chipTaskPriority.setChipBackgroundColorResource(R.color.soft_red_background)
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.soft_red_text))
                        chipTaskPriority.setChipIconResource(R.drawable.outline_keyboard_arrow_up_24)
                        chipTaskPriority.setChipIconTintResource(R.color.soft_red_text)
                    }
                    1 -> { // Medium
                        chipTaskPriority.text = context.getString(R.string.priority_medium)
                        chipTaskPriority.setChipBackgroundColorResource(R.color.soft_orange_background)
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.soft_orange_text))
                        chipTaskPriority.setChipIconResource(R.drawable.outline_equal_24)
                        chipTaskPriority.setChipIconTintResource(R.color.soft_orange_text)
                    }
                    2 -> { // Low
                        chipTaskPriority.text = context.getString(R.string.priority_low)
                        chipTaskPriority.setChipBackgroundColorResource(R.color.soft_green_background)
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.soft_green_text))
                        chipTaskPriority.setChipIconResource(R.drawable.outline_keyboard_arrow_down_24)
                        chipTaskPriority.setChipIconTintResource(R.color.soft_green_text)
                    }
                    else -> {
                        chipTaskPriority.text = context.getString(R.string.priority_unknown)
                        chipTaskPriority.chipIcon = null
                        chipTaskPriority.setChipBackgroundColorResource(R.color.grey)
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.grey))
                    }
                }

                root.setOnClickListener { onTaskClicked(task) }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        if (position < displayedList.size) {
            holder.bind(displayedList[position])
        }
    }

    override fun getItemCount(): Int = displayedList.size

    fun submitList(newList: List<Task>) {
        sourceList = newList.toList()
        displayedList = sourceList.toMutableList()
        notifyDataSetChanged()
    }

    fun updateUserMap(newUserMap: Map<Int, String>) {
        this.userMap = newUserMap
        notifyDataSetChanged()
    }

    private fun getThemeColor(context: Context, colorAttr: Int): Int {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(colorAttr, typedValue, true)
        return typedValue.data
    }
    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val query = constraint?.toString()?.lowercase(Locale.ROOT)?.trim() ?: ""
                val results = FilterResults()
                results.values = if (query.isEmpty()) {
                    sourceList
                } else {
                    sourceList.filter {
                        it.title.lowercase(Locale.ROOT).contains(query)
                    }
                }
                return results
            }

            @Suppress("UNCHECKED_CAST")
            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                displayedList.clear()
                val newFilteredList = results?.values as? List<Task>
                if (newFilteredList != null) {
                    displayedList.addAll(newFilteredList)
                }
                notifyDataSetChanged()
            }
        }
    }
}