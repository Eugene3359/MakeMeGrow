package com.scipath.makemegrow.ui.activity

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.scipath.makemegrow.app.MakeMeGrowApp
import com.scipath.makemegrow.data.model.Category
import com.scipath.makemegrow.data.model.Task
import com.scipath.makemegrow.databinding.ActivityMainBinding
import com.scipath.makemegrow.ui.dialog.AddCategoryDialog
import com.scipath.makemegrow.ui.dialog.DeleteTasksDialog
import com.scipath.makemegrow.ui.dialog.TaskCompletionDialog
import com.scipath.makemegrow.ui.manager.MainTaskBarManager
import com.scipath.makemegrow.ui.manager.TaskSectionManager
import com.scipath.makemegrow.ui.viewmodel.TaskStateViewModel
import com.scipath.makemegrow.ui.viewmodel.CategoryViewModel
import com.scipath.makemegrow.ui.viewmodel.SettingsViewModel
import com.scipath.makemegrow.ui.viewmodel.TaskViewModel
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TASK_ID = "task_id"
    }

    private lateinit var taskViewModel: TaskViewModel
    private lateinit var taskStateViewModel: TaskStateViewModel
    private lateinit var categoryViewModel: CategoryViewModel
    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var binding: ActivityMainBinding
    private lateinit var taskBarManager: MainTaskBarManager
    private lateinit var taskSectionManager: TaskSectionManager
    private var onTaskCompletionCancel: (() -> Unit)? = null
    private var hasResumedBefore = false

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val app = application as MakeMeGrowApp
        taskViewModel = ViewModelProvider(this, app.taskFactory)[TaskViewModel::class.java].apply {
            allTasks.observe(this@MainActivity) {}
            refreshTasks()
        }
        taskStateViewModel = ViewModelProvider(this, app.taskStateFactory)[TaskStateViewModel::class.java].apply {
            selectedTaskIds.observe(this@MainActivity) {
                taskBarManager.updateVisibilities(!taskStateViewModel.isSelectedEmpty())
            }
            unfoldedTaskIds.observe(this@MainActivity) {}
        }
        categoryViewModel = ViewModelProvider(this, app.categoryFactory)[CategoryViewModel::class.java].apply {
            selectedCategoryId.observe(this@MainActivity) {
                taskBarManager.updateCategorySpinner()
                taskSectionManager.updateSections()
            }
        }
        settingsViewModel = ViewModelProvider(this, app.settingsFactory)[SettingsViewModel::class.java].apply {
            confirmationOfCompletion.observe(this@MainActivity) {}
            timeFormat24.observe(this@MainActivity) {}
        }

        if (false && savedInstanceState == null) {
            // Clear and seed DB
            categoryViewModel.seedDatabase()
            taskViewModel.seedDatabase()
        }

        // Notification permission
        if (!app.notificationManager.isNotificationsPermitted()) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        // Alarm exact schedule permission
        val alarmManager = getSystemService(AlarmManager::class.java)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarmManager.canScheduleExactAlarms()
        ) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = "package:$packageName".toUri()
            }
            startActivity(intent)
        }

        taskBarManager = MainTaskBarManager(
            activity = this,
            binding = binding,
            taskViewModel = taskViewModel,
            taskStateViewModel = taskStateViewModel,
            categoryViewModel = categoryViewModel,
            settingsViewModel = settingsViewModel,
            onCompletionFilterChange = ::onCompletionFilterChange,
            deselectTasks = ::deselectTasks
        )

        taskSectionManager = TaskSectionManager(
            activity = this,
            binding = binding,
            taskViewModel = taskViewModel,
            taskStateViewModel = taskStateViewModel,
            categoryViewModel = categoryViewModel,
            settingsViewModel = settingsViewModel,
            onTaskClick = ::onTaskClick,
            onTaskCheck = ::onTaskCheck
        )

        taskBarManager.setupTaskbar()
        taskSectionManager.setupSections()

        binding.buttonNewTask.setOnClickListener {
            startActivity(Intent(this, TaskActivity::class.java))
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!taskStateViewModel.isSelectedEmpty()) {
                    deselectTasks()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        setupDialogListeners()
        handleIntent(intent)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    val currentTime = System.currentTimeMillis()
                    val millisIntoMinute = currentTime % 60_000L
                    val delayLength = if (millisIntoMinute < 1_000L) {
                        1_000L - millisIntoMinute
                    } else {
                        61_000L - millisIntoMinute
                    }
                    delay(delayLength)
                    taskViewModel.refreshTasks()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (hasResumedBefore) {
            taskViewModel.refreshTasks()
        }

        hasResumedBefore = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
        if (taskId == -1) return

        taskSectionManager.focusTask(taskId)
    }

    private fun onTaskClick(task: Task) {
        val intent = Intent(this, TaskActivity::class.java).apply {
            putExtra("task", task)
        }
        startActivity(intent)
    }

    private fun onTaskCheck(task: Task, isChecked: Boolean, onCancel: () -> Unit) {
        if (settingsViewModel.isConfirmationOfCompletionEnabled() && isChecked) {
            onTaskCompletionCancel = onCancel
            TaskCompletionDialog
                .newInstance(task)
                .show(supportFragmentManager, "TaskCompletionDialog")
        } else {
            taskViewModel.completeTask(task, isChecked)
        }
    }

    private fun onCompletionFilterChange(isChecked: Boolean) {
        taskSectionManager.displayCompletedTasks = isChecked
        taskSectionManager.updateSections()
    }

    private fun deselectTasks() {
        taskSectionManager.deselectTasks()
    }

    private fun foldTasks() {
        taskSectionManager.foldTasks()
    }

    private fun setupDialogListeners() {
        // Add Category
        supportFragmentManager.setFragmentResultListener(
            AddCategoryDialog.REQUEST_KEY,
            this,
            { _, bundle ->
                val category = bundle.getSerializable(
                    AddCategoryDialog.RESULT_KEY
                ) as Category
                categoryViewModel.addCategory(category)
            }
        )

        // Complete Task
        supportFragmentManager.setFragmentResultListener(
            TaskCompletionDialog.REQUEST_KEY,
            this,
            { _, bundle ->
                val isConfirmed = bundle.getBoolean(TaskCompletionDialog.RESULT_KEY)
                if (isConfirmed) {
                    val task = bundle.getSerializable(
                        TaskCompletionDialog.ARG_TASK
                    ) as Task
                    taskViewModel.completeTask(task, true)
                } else {
                    onTaskCompletionCancel?.invoke()
                }
                onTaskCompletionCancel = null
            }
        )

        // Delete Tasks
        supportFragmentManager.setFragmentResultListener(
            DeleteTasksDialog.REQUEST_KEY,
            this,
            { _, bundle ->
                val isConfirmed = bundle.getBoolean(DeleteTasksDialog.RESULT_KEY)
                if (isConfirmed) {
                    taskStateViewModel.selectedTaskIds.value?.let {
                        taskViewModel.deleteTasks(it)
                        deselectTasks()
                        foldTasks()
                    }
                }
            }
        )
    }
}