package com.scipath.makemegrow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.scipath.makemegrow.ui.store.TaskStateStore

class TaskStateViewModel(
    private val store: TaskStateStore
) : ViewModel() {

    val selectedTaskIds = store.selectedTaskIds.asLiveData()
    val unfoldedTaskIds = store.unfoldedTaskIds.asLiveData()

    // Selected
    fun select(taskId: Int) {
        store.select(taskId)
    }

    fun deselect(taskId: Int) {
        store.deselect(taskId)
    }

    fun toggleSelection(taskId: Int) {
        store.toggleSelection(taskId)
    }

    fun isSelected(taskId: Int): Boolean {
        return store.isSelected(taskId)
    }

    fun isSelectedEmpty(): Boolean {
        return store.isSelectedEmpty()
    }

    // Unfolded
    fun unfold(taskId: Int) {
        store.unfold(taskId)
    }

    fun fold(taskId: Int) {
        store.fold(taskId)
    }

    fun toggleFolding(taskId: Int) {
        store.toggleFolding(taskId)
    }

    fun isUnfolded(taskId: Int): Boolean {
        return store.isUnfolded(taskId)
    }

    fun isUnfoldedEmpty(): Boolean {
        return store.isUnfoldedEmpty()
    }

    // Common
    fun clear() {
        store.clear()
    }
}