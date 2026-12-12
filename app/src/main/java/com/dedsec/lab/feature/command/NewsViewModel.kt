package com.dedsec.lab.feature.command

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NewsUiState(
    val loading: Boolean = false,
    val items: List<NewsItem> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class NewsViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(NewsUiState())
    val ui: StateFlow<NewsUiState> = _ui

    init {
        refresh()
    }

    fun refresh() {
        if (_ui.value.loading) return
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null)
            runCatching { repository.fetch() }
                .onSuccess { _ui.value = NewsUiState(loading = false, items = it) }
                .onFailure { _ui.value = NewsUiState(loading = false, error = it.message) }
        }
    }
}
