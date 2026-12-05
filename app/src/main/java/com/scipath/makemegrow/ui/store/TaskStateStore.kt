package com.scipath.makemegrow.ui.store

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TaskStateStore {

    private val _selectedTaskIds = MutableStateFlow<Set<Int>>(emptySet())
    private val _unfoldedTaskIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedTaskIds = _selectedTaskIds.asStateFlow()
    val unfoldedTaskIds = _unfoldedTaskIds.asStateFlow()

    // Selected
    fun select(taskId: Int) {
        _selectedTaskIds.update { it + taskId }
    }

    fun deselect(taskId: Int) {
        _selectedTaskIds.update { it - taskId }
    }

    fun toggleSelection(taskId: Int) {
        if (_selectedTaskIds.value.contains(taskId)) deselect(taskId)
        else select(taskId)
    }

    fun isSelected(taskId: Int): Boolean {
        return taskId in _selectedTaskIds.value
    }

    fun isSelectedEmpty(): Boolean {
        return _selectedTaskIds.value.isEmpty()
    }

    // Unfolded
    fun unfold(taskId: Int) {
        _unfoldedTaskIds.update { it + taskId }
    }

    fun fold(taskId: Int) {
        _unfoldedTaskIds.update { it - taskId }
    }

    fun toggleFolding(taskId: Int) {
        if (_unfoldedTaskIds.value.contains(taskId)) fold(taskId)
        else unfold(taskId)
    }

    fun isUnfolded(taskId: Int): Boolean {
        return taskId in _unfoldedTaskIds.value
    }

    fun isUnfoldedEmpty(): Boolean {
        return _unfoldedTaskIds.value.isEmpty()
    }

    // Common
    fun clear() {
        _selectedTaskIds.value = emptySet()
        _unfoldedTaskIds.value = emptySet()
    }
}