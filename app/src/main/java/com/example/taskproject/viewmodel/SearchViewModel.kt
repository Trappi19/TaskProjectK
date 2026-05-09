package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.SearchDao
import com.example.taskproject.data.model.SearchResults
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {

    private val _results = MutableStateFlow<SearchResults?>(null)
    val results: StateFlow<SearchResults?> = _results.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var searchJob: Job? = null

    fun search(query: String, userId: String) {
        if (query.trim().length < 2) { _results.value = null; return }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300) // debounce
            _isLoading.value = true
            try {
                _results.value = SearchDao.search(query.trim(), userId)
            } catch (e: Exception) { } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearResults() { _results.value = null }
}
