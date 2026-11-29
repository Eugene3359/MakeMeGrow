package com.scipath.makemegrow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class SelectedCategoriesViewModel : ViewModel() {

    private val _selectedCategoryIds = MutableStateFlow<Set<Int?>>(emptySet())
    val selectedCategoryIds = _selectedCategoryIds.asLiveData()

    fun select(id: Int?) {
        _selectedCategoryIds.update { it + id }
    }

    fun deselect(id: Int?) {
        _selectedCategoryIds.update { it - id }
    }

    fun toggle(id: Int?) {
        if (_selectedCategoryIds.value.contains(id)) deselect(id)
        else select(id)
    }

    fun isSelected(id: Int?): Boolean {
        return id in _selectedCategoryIds.value
    }

    fun isEmpty(): Boolean {
        return _selectedCategoryIds.value.isEmpty()
    }

    fun clear() {
        _selectedCategoryIds.value = emptySet()
    }
}