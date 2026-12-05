package com.scipath.makemegrow.ui.adapter

import android.annotation.SuppressLint
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.RecyclerView
import com.scipath.makemegrow.R
import com.scipath.makemegrow.data.converter.DateAndTimeConverter
import com.scipath.makemegrow.data.model.Task
import com.scipath.makemegrow.data.model.Task.RepeatType.*
import com.scipath.makemegrow.data.repository.SettingsRepository.Companion.DEFAULT_TIME_FORMAT_24
import com.scipath.makemegrow.databinding.LayoutTaskBinding
import java.time.LocalDate
import java.time.LocalTime
import androidx.core.view.isVisible
import com.scipath.makemegrow.data.model.Category
import com.scipath.makemegrow.ui.mapper.CategoryColorMapper.toResourceId
import com.scipath.makemegrow.ui.viewmodel.TaskStateViewModel

class TaskAdapter(
    private var tasks: List<Task>,
    private val taskStateViewModel: TaskStateViewModel,
    private val onTaskClick: (task: Task) -> Unit,
    private val onTaskCheck: (
        task: Task,
        isChecked: Boolean,
        onCancel: () -> Unit
    ) -> Unit
) : RecyclerView.Adapter<TaskAdapter.ViewHolder>() {

    private var categories: List<Category> = emptyList()
    private var isTimeFormat24: Boolean = DEFAULT_TIME_FORMAT_24

    class ViewHolder(val binding: LayoutTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val iconFold = AppCompatResources.getDrawable(
            itemView.context,
            R.drawable.ic_fold
        )

        val iconUnfold = AppCompatResources.getDrawable(
            itemView.context,
            R.drawable.ic_unfold
        )
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {
        val binding = LayoutTaskBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {
        val context = holder.itemView.context
        val task = tasks[position]

        // Name
        holder.binding.textName.text = task.name
        holder.binding.textName.paintFlags =
            if (task.isCompleted) {
                holder.binding.textName.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                holder.binding.textName.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

        // Description
        val hasDescription = task.description.isNotEmpty()
        val isUnfolded = taskStateViewModel.isUnfolded(task.id)
        holder.binding.textDescription.apply {
            isVisible = hasDescription && isUnfolded
            text = task.description
        }
        holder.binding.buttonDescription.apply {
            isVisible = hasDescription
            foreground =
                if (isUnfolded) holder.iconFold
                else holder.iconUnfold
            setOnClickListener {
                taskStateViewModel.toggleFolding(task.id)
                notifyItemChanged(position)
            }
        }

        // Deadline
        if (task.deadlineDate == DateAndTimeConverter.NO_DATE) {
            holder.binding.textDeadline.visibility = View.GONE
        } else {
            val deadline: String = DateAndTimeConverter.dateAndTimeToString(
                date = DateAndTimeConverter.secondsToDate(task.deadlineDate),
                time = DateAndTimeConverter.secondsToTime(task.deadlineTime),
                isTimeFormat24 = isTimeFormat24,
                context = context
            )
            holder.binding.textDeadline.visibility = View.VISIBLE
            holder.binding.textDeadline.text = deadline
            holder.binding.textDeadline.setTextColor(
                if (task.isCompleted || !isDeadlineMissed(task)) {
                    context.getColor(R.color.white)
                } else {
                    context.getColor(R.color.red)
                }
            )
        }

        // Repeat Icon
        if (task.repeatType == NO_REPEAT) {
           holder.binding.imageRepeat.visibility = View.GONE
        } else {
            holder.binding.imageRepeat.visibility = View.VISIBLE
        }

        // Completed
        holder.binding.checkbox.setOnCheckedChangeListener(null)
        holder.binding.checkbox.isChecked = task.isCompleted
        holder.binding.checkbox.setOnCheckedChangeListener { checkbox, isChecked ->
            onTaskCheck(task, isChecked) {
                // OnCompletionCancel
                checkbox.isChecked = false
            }
        }

        // Category Indicator
        holder.binding.indicatorCategory.setBackgroundColor(
            context.getColor(
                categories.find { it.id == task.categoryId }?.color?.toResourceId() ?:
                Category.Color.BLACK.toResourceId()
            )
        )

        // Selection
        holder.itemView.setBackgroundColor(
            if (taskStateViewModel.isSelected(task.id))
                context.getColor(R.color.white)
            else
                context.getColor(R.color.dark_gray)
        )

        // OnClick
        holder.itemView.setOnClickListener {
            if (taskStateViewModel.isSelectedEmpty()) {
                onTaskClick(task)
            } else {
                taskStateViewModel.toggleSelection(task.id)
                notifyItemChanged(position)
            }
        }

        // OnLongClick
        holder.itemView.setOnLongClickListener {
            taskStateViewModel.toggleSelection(task.id)
            notifyItemChanged(position)
            return@setOnLongClickListener true
        }
    }

    override fun getItemCount(): Int {
        return tasks.size
    }

    @SuppressLint("NotifyDataSetChanged")
    fun updateTasks(newTasks: List<Task>, onUpdate: (() -> Unit)? = null) {
        tasks = newTasks
        notifyDataSetChanged()
        onUpdate?.invoke()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun updateCategories(newCategories: List<Category>) {
        categories = newCategories
        notifyDataSetChanged()
    }

    fun updateTimeFormat(isTimeFormat24: Boolean) {
        this.isTimeFormat24 = isTimeFormat24
        for (index in tasks.indices) {
            val task: Task = tasks[index]
            if (task.deadlineTime != DateAndTimeConverter.NO_TIME) {
                notifyItemChanged(index)
            }
        }
    }

    fun deselectTasks() {
        taskStateViewModel.selectedTaskIds.value?.forEach { id ->
            val position: Int = tasks.indexOfFirst { it.id == id }
            if (position != -1) {
                taskStateViewModel.deselect(id)
                notifyItemChanged(position)
            }
        }
    }

    fun foldTasks() {
        taskStateViewModel.unfoldedTaskIds.value?.forEach { id ->
            val position: Int = tasks.indexOfFirst { it.id == id }
            if (position != -1) {
                taskStateViewModel.fold(id)
                notifyItemChanged(position)
            }
        }
    }

    private fun isDeadlineMissed(task: Task): Boolean {
        val currentDate: Long = DateAndTimeConverter.dateToSeconds(LocalDate.now())
        val currentTime: Int = DateAndTimeConverter.timeToSeconds(LocalTime.now())
        return  task.deadlineDate < currentDate ||
                task.deadlineDate == currentDate &&
                task.deadlineTime < currentTime
    }
}