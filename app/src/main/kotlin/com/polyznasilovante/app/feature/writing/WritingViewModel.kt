package com.polyznasilovante.app.feature.writing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WritingViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<UiState<KeyboardSettings>> = settings.settings
        .map<KeyboardSettings, UiState<KeyboardSettings>> { UiState.Success(it) }
        .catch { emit(UiState.Error(AppError.Unexpected(it.message ?: "escritura"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun update(transform: (KeyboardSettings) -> KeyboardSettings) {
        viewModelScope.launch { settings.update(transform) }
    }
}
