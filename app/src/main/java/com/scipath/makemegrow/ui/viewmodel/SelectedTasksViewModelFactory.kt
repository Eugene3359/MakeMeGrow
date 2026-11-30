package com.scipath.makemegrow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.scipath.makemegrow.ui.store.TaskSelectionStore

class SelectedTasksViewModelFactory(
    private val store: TaskSelectionStore
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SelectedTasksViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SelectedTasksViewModel(store) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}