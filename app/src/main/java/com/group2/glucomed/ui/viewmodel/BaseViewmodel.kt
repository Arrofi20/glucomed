package com.group2.glucomed.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiEvent {
    data class TampilkanPesan(val pesan: String) : UiEvent
    data class NavigasiKe(val rute: String) : UiEvent
}

abstract class BaseViewModel : ViewModel() {
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        _isLoading.value = false
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.TampilkanPesan(throwable.message ?: "Terjadi kesalahan sistem."))
        }
    }

    protected fun jalankanTugasAman(blok: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO + exceptionHandler) {
            _isLoading.value = true
            try {
                blok()
            } finally {
                _isLoading.value = false
            }
        }
    }

    protected suspend fun kirimEvent(event: UiEvent) {
        _uiEvent.emit(event)
    }
}
