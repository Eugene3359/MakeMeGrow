package com.scipath.makemegrow.ui.store

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TaskSelectionStore {

    private val _selectedTaskIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedTaskIds = _selectedTaskIds.asStateFlow()

    fun select(taskId: Int) {
        _selectedTaskIds.update { it + taskId }
    }

    fun deselect(taskId: Int) {
        _selectedTaskIds.update { it - taskId }
    }

    fun toggle(taskId: Int) {
        if (_selectedTaskIds.value.contains(taskId)) deselect(taskId)
        else select(taskId)
    }

    fun isSelected(taskId: Int): Boolean {
        return taskId in _selectedTaskIds.value
    }

    fun isEmpty(): Boolean {
        return _selectedTaskIds.value.isEmpty()
    }

    fun clear() {
        _selectedTaskIds.value = emptySet()
    }
}