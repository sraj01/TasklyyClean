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
                val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
                try {
                    val dueDate = sdf.parse(task.dueDate)

                    val today = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.time

                    if (dueDate != null && dueDate.before(today) && task.taskStatus != "Done") {
                        taskDate.setTextColor(ContextCompat.getColor(context, R.color.red))
                    } else {
                        taskDate.setTextColor(ContextCompat.getColor(context, R.color.green))
                    }
                } catch (e: Exception) {
                    taskDate.setTextColor(ContextCompat.getColor(context, R.color.white))
                }

                chipTaskStatus.text = task.taskStatus
                chipTaskStatus.setChipBackgroundColorResource(android.R.color.transparent)
                when (task.taskStatus) {
                    "Todo" -> chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.red))
                    "InProgress" -> chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.blue))
                    "Done" -> chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.green))
                    else -> chipTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.black))
                }

                chipTaskPriority.setChipBackgroundColorResource(android.R.color.transparent)
                when (task.taskPriority) {
                    0 -> { // High
                        chipTaskPriority.text = context.getString(R.string.priority_high)
                        chipTaskPriority.setChipIconResource(R.drawable.outline_keyboard_arrow_up_24)
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.red))
                        chipTaskPriority.setChipIconTintResource(R.color.red) // Also tint the icon
                    }
                    1 -> { // Medium
                        chipTaskPriority.text = context.getString(R.string.priority_medium)
                        chipTaskPriority.setChipIconResource(R.drawable.outline_equal_24)
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.orange))
                        chipTaskPriority.setChipIconTintResource(R.color.orange) // Also tint the icon
                    }
                    2 -> { // Low
                        chipTaskPriority.text = context.getString(R.string.priority_low)
                        chipTaskPriority.setChipIconResource(R.drawable.outline_keyboard_arrow_down_24)
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.green))
                        chipTaskPriority.setChipIconTintResource(R.color.green) // Also tint the icon
                    }
                    else -> {
                        chipTaskPriority.text = context.getString(R.string.priority_unknown)
                        chipTaskPriority.chipIcon = null
                        chipTaskPriority.setTextColor(ContextCompat.getColor(context, R.color.black))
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