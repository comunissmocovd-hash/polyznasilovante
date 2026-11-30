package com.polyznasilovante.app.feature.themes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.theme.KeyboardTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ThemesUi(val themes: List<KeyboardTheme>, val activeId: String)

/** Eventos puntuales hacia la pantalla. */
sealed interface ThemesEvent {
    data class Message(val text: String) : ThemesEvent
    /** JSON listo para compartir. */
    data class Export(val themeName: String, val json: String) : ThemesEvent
}

@HiltViewModel
class ThemesViewModel @Inject constructor(
    private val themes: ThemeRepository,
    settings: SettingsRepository,
) : ViewModel() {

    private val _event = MutableStateFlow<ThemesEvent?>(null)
    val event: StateFlow<ThemesEvent?> = _event.asStateFlow()

    val state: StateFlow<UiState<ThemesUi>> = combine(themes.themes, settings.settings.map { it.themeId }) { list, active ->
        val ui: UiState<ThemesUi> = if (list.isEmpty()) UiState.Empty else UiState.Success(ThemesUi(list, active))
        ui
    }
        .catch { emit(UiState.Error(AppError.Unexpected(it.message ?: "temas"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun report(outcome: Outcome<*>, success: String? = null) {
        when (outcome) {
            is Outcome.Failure -> _event.value = ThemesEvent.Message(outcome.error.message)
            is Outcome.Success -> success?.let { _event.value = ThemesEvent.Message(it) }
        }
    }

    fun select(id: String) = viewModelScope.launch { report(themes.select(id)) }

    fun delete(id: String) = viewModelScope.launch { report(themes.delete(id), "Tema borrado") }

    fun export(theme: KeyboardTheme) = viewModelScope.launch {
        when (val json = themes.exportJson(theme.id)) {
            is Outcome.Success -> _event.value = ThemesEvent.Export(theme.name, json.value)
            is Outcome.Failure -> _event.value = ThemesEvent.Message(json.error.message)
        }
    }

    fun import(json: String) = viewModelScope.launch {
        when (val result = themes.importJson(json)) {
            is Outcome.Success -> _event.value = ThemesEvent.Message("Importado «${result.value.name}»")
            is Outcome.Failure -> _event.value = ThemesEvent.Message(result.error.message)
        }
    }

    fun consumeEvent() {
        _event.value = null
    }
}
