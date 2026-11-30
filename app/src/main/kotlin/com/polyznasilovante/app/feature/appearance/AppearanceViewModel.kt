package com.polyznasilovante.app.feature.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.core.layouts.LoadedLayout
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.theme.KeyboardTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppearanceUi(
    val settings: KeyboardSettings,
    val theme: KeyboardTheme,
    val preview: LoadedLayout,
)

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    themeRepository: ThemeRepository,
    layoutRepository: LayoutRepository,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    /** Mensaje de error puntual (se muestra en un Snackbar y se consume). */
    val message: StateFlow<String?> = _message.asStateFlow()

    val state: StateFlow<UiState<AppearanceUi>> = combine(
        settingsRepository.settings,
        themeRepository.activeTheme,
        flow { emit(layoutRepository.bundled("latin")) },
    ) { settings, theme, preview ->
        val ui: UiState<AppearanceUi> = UiState.Success(AppearanceUi(settings, theme, preview))
        ui
    }
        .catch { emit(UiState.Error(com.polyznasilovante.core.model.result.AppError.Unexpected(it.message ?: "apariencia"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun update(transform: (KeyboardSettings) -> KeyboardSettings) {
        viewModelScope.launch {
            val result = settingsRepository.update(transform)
            if (result is Outcome.Failure) _message.value = result.error.message
        }
    }

    fun resetAll() = viewModelScope.launch {
        val result = settingsRepository.reset()
        if (result is Outcome.Failure) _message.value = result.error.message
    }

    fun consumeMessage() {
        _message.value = null
    }
}
