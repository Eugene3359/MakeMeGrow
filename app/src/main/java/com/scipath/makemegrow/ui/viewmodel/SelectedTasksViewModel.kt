package com.scipath.makemegrow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.scipath.makemegrow.ui.store.TaskSelectionStore

class SelectedTasksViewModel(
    private val store: TaskSelectionStore
) : ViewModel() {

    val selectedTaskIds = store.selectedTaskIds.asLiveData()

    fun select(taskId: Int) {
        store.select(taskId)
    }

    fun deselect(taskId: Int) {
        store.deselect(taskId)
    }

    fun toggle(taskId: Int) {
        store.toggle(taskId)
    }

    fun isSelected(taskId: Int): Boolean {
        return store.isSelected(taskId)
    }

    fun isEmpty(): Boolean {
        return store.isEmpty()
    }

    fun clear() {
        store.clear()
    }
}