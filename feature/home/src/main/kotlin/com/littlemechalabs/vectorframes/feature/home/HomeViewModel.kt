package com.littlemechalabs.vectorframes.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.littlemechalabs.vectorframes.core.data.DocumentRepository
import com.littlemechalabs.vectorframes.core.data.DocumentSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val documents: List<DocumentSummary> = emptyList(),
)

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val repository: DocumentRepository,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(HomeUiState())
        val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

        init {
            refresh()
        }

        fun refresh() {
            viewModelScope.launch {
                mutableState.value = HomeUiState(loading = false, documents = repository.list())
            }
        }

        fun createDocument(onCreated: (String) -> Unit) {
            viewModelScope.launch {
                val id = repository.create(name = "Untitled")
                refresh()
                onCreated(id)
            }
        }
    }
