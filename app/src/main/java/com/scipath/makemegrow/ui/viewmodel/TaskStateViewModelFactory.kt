package com.scipath.makemegrow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.scipath.makemegrow.ui.store.TaskStateStore

class TaskStateViewModelFactory(
    private val store: TaskStateStore
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskStateViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskStateViewModel(store) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}