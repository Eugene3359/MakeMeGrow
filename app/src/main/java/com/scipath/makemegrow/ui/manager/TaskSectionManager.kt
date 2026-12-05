package com.scipath.makemegrow.ui.manager

import android.graphics.Color
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.scipath.makemegrow.R
import com.scipath.makemegrow.data.model.Task
import com.scipath.makemegrow.databinding.ActivityMainBinding
import com.scipath.makemegrow.ui.adapter.TaskAdapter
import com.scipath.makemegrow.ui.viewmodel.CategoryViewModel
import com.scipath.makemegrow.ui.viewmodel.TaskStateViewModel
import com.scipath.makemegrow.ui.viewmodel.SettingsViewModel
import com.scipath.makemegrow.ui.viewmodel.TaskViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class TaskSectionManager(
    private val activity: AppCompatActivity,
    private val binding: ActivityMainBinding,
    private val taskViewModel: TaskViewModel,
    private val taskStateViewModel: TaskStateViewModel,
    private val categoryViewModel: CategoryViewModel,
    private val settingsViewModel: SettingsViewModel,
    private val onTaskClick: (Task) -> Unit,
    private val onTaskCheck: (Task, Boolean, () -> Unit) -> Unit
) {

    data class TaskSection(
        val liveData: LiveData<List<Task>>,
        val parentLayout: LinearLayout,
        val recyclerView: RecyclerView,
        val adapter: TaskAdapter
    )

    private val taskSections: MutableList<TaskSection> = mutableListOf()
    private var pendingFocusTaskId: Int? = null
    var displayCompletedTasks: Boolean = false

    private fun createTaskSection(
        liveData: LiveData<List<Task>>,
        parentLayout: LinearLayout,
        recyclerView: RecyclerView
    ): TaskSection {
        val adapter = TaskAdapter(
            tasks = emptyList(),
            taskStateViewModel = taskStateViewModel,
            onTaskClick = onTaskClick,
            onTaskCheck = onTaskCheck
        )

        recyclerView.layoutManager = LinearLayoutManager(activity)
        recyclerView.adapter = adapter
        recyclerView.isNestedScrollingEnabled = false

        return TaskSection(
            liveData,
            parentLayout,
            recyclerView,
            adapter
        )
    }

    fun setupSections() {
        taskSections.clear()
        taskSections.addAll(listOf(
            // Overdue
            createTaskSection(
                taskViewModel.overdueTasks,
                binding.layoutOverdueTasks,
                binding.viewOverdueTasks
            ),
            // Today
            createTaskSection(
                taskViewModel.todayTasks,
                binding.layoutTodayTasks,
                binding.viewTodayTasks
            ),
            // Tomorrow
            createTaskSection(
                taskViewModel.tomorrowTasks,
                binding.layoutTomorrowTasks,
                binding.viewTomorrowTasks
            ),
            // This Week
            createTaskSection(
                taskViewModel.thisWeekTasks,
                binding.layoutThisWeekTasks,
                binding.viewThisWeekTasks
            ),
            // Next Week
            createTaskSection(
                taskViewModel.nextWeekTasks,
                binding.layoutNextWeekTasks,
                binding.viewNextWeekTasks
            ),
            // This Month
            createTaskSection(
                taskViewModel.thisMonthTasks,
                binding.layoutThisMonthTasks,
                binding.viewThisMonthTasks
            ),
            // Next Month
            createTaskSection(
                taskViewModel.nextMonthTasks,
                binding.layoutNextMonthTasks,
                binding.viewNextMonthTasks
            ),
            // Later
            createTaskSection(
                taskViewModel.laterTasks,
                binding.layoutLaterTasks,
                binding.viewLaterTasks
            ),
            // Completed
            createTaskSection(
                taskViewModel.completedTasks,
                binding.layoutCompletedTasks,
                binding.viewCompletedTasks
            )
        ))

        taskSections.forEach { section ->
            section.liveData.observe(activity) {
                updateSection(section)
            }
        }

        categoryViewModel.allCategories.observe(activity) { categories ->
            taskSections.forEach { section ->
                section.adapter.updateCategories(categories)
            }
        }

        settingsViewModel.timeFormat24.observe(activity) { timeFormat24 ->
            taskSections.forEach { section ->
                section.adapter.updateTimeFormat(timeFormat24)
            }
        }
    }

    fun updateSections() {
        taskSections.forEach { section ->
            updateSection(section)
        }
    }

    private fun updateSection(taskSection: TaskSection) {
        val filteredTasks = taskViewModel.filterTasksByCategory(
            taskSection.liveData,
            categoryViewModel.selectedCategoryId.value
        )

        val shouldShow = filteredTasks.isNotEmpty() &&
                filteredTasks.first().isCompleted == displayCompletedTasks

        taskSection.parentLayout.isVisible = shouldShow

        if (pendingFocusTaskId != null && taskSection === taskSections.firstOrNull()) {
            taskSection.adapter.updateTasks(filteredTasks) {
                pendingFocusTaskId?.let(::focusTask)
            }
        } else {
            taskSection.adapter.updateTasks(filteredTasks)
        }
    }

    fun deselectTasks() {
        taskSections.forEach { section ->
            section.adapter.deselectTasks()
        }
    }

    fun foldTasks() {
        taskSections.forEach { section ->
            section.adapter.foldTasks()
        }
    }

    fun focusTask(taskId: Int) {
        pendingFocusTaskId = taskId

        val taskSection = taskSections[0]
        taskSection.liveData.observe(activity, object: Observer<List<Task>> {
            override fun onChanged(value: List<Task>) {
                taskSection.liveData.removeObserver(this)

                val filteredTasks = taskViewModel.filterTasksByCategory(
                    taskSection.liveData,
                    categoryViewModel.selectedCategoryId.value
                )

                val position = filteredTasks.indexOfFirst { it.id == taskId }
                if (position == -1) return

                taskSection.recyclerView.scrollToPosition(position)
                taskSection.recyclerView.doOnPreDraw {
                    val viewHolder = taskSection.recyclerView
                        .findViewHolderForAdapterPosition(position)
                    viewHolder?.let {
                        blinkItem(it.itemView)
                        pendingFocusTaskId = null
                    }
                }
            }
        })
    }

    private fun blinkItem(itemView: View) {
        val delayTime = 50L // 50ms

        activity.lifecycleScope.launch {
            repeat(2) { // 2000ms
                for (i in 1..10) { // 500ms
                    delay(delayTime)
                    val chanelValue = (i * 25.5).roundToInt()
                    itemView.setBackgroundColor(
                        Color.rgb(chanelValue, chanelValue, chanelValue)
                    )
                }

                for (i in 10 downTo 1) { // 500ms
                    delay(delayTime)
                    val chanelValue = (i * 25.5).roundToInt()
                    itemView.setBackgroundColor(
                        Color.rgb(chanelValue, chanelValue, chanelValue)
                    )
                }
            }

            itemView.setBackgroundColor(activity.getColor(R.color.dark_gray))
        }
    }
}