package com.example.tasklyy.CalendarScreen

import android.graphics.Color
import android.os.Build
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.tasklyy.R
import com.example.tasklyy.databinding.CalendarDayLayoutBinding
import java.time.LocalDate


@RequiresApi(Build.VERSION_CODES.O)
class CalendarAdapter(
    private val onDateClick: (LocalDate?) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {

    private val days = mutableListOf<LocalDate?>()
    private var daysWithTasks = setOf<LocalDate>()
    var selectedDate: LocalDate? = LocalDate.now()
    private val today: LocalDate = LocalDate.now()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val binding = CalendarDayLayoutBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        holder.bind(days[position])
    }

    override fun getItemCount(): Int = days.size

    fun setDays(newDays: List<LocalDate?>, newDaysWithTasks: Set<LocalDate>) {
        days.clear()
        days.addAll(newDays)
        this.daysWithTasks = newDaysWithTasks
        notifyDataSetChanged()
    }

    inner class DayViewHolder(private val binding: CalendarDayLayoutBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                days.getOrNull(adapterPosition)?.let { date ->
                    val newSelectedDate = if (selectedDate == date) null else date
                    onDateClick(newSelectedDate)                }
            }
        }

        fun bind(date: LocalDate?) {
            binding.calendarDayText.text = date?.dayOfMonth?.toString() ?: ""
            binding.dayHasTaskIndicator.isVisible = date != null && daysWithTasks.contains(date)

            binding.calendarDayText.background = null
            binding.calendarDayText.setTextColor(ContextCompat.getColor(itemView.context, android.R.color.primary_text_light))

            if (date != null) {
                when {
                    date == selectedDate -> {
                        binding.calendarDayText.setBackgroundResource(R.drawable.calendar_selected_day_bg)
                        binding.calendarDayText.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                    }
                    date == today -> {
                        binding.calendarDayText.setTextColor(ContextCompat.getColor(itemView.context, R.color.primaryColor))
                    }
                }
            }
        }
    }
}
