package com.polyznasilovante.app.feature.themes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.polyznasilovante.app.navigation.ThemeEditorRoute
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.core.layouts.LoadedLayout
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.theme.Argb
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.ColorRole
import com.polyznasilovante.core.model.theme.KeyFont
import com.polyznasilovante.core.model.theme.KeyShape
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.core.model.theme.ThemeBackground
import com.polyznasilovante.core.model.theme.duplicate
import com.polyznasilovante.core.model.theme.fixContrast
import com.polyznasilovante.core.model.theme.with
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ThemeEditorUi(
    val draft: KeyboardTheme,
    val settings: KeyboardSettings,
    val preview: LoadedLayout,
    val dirty: Boolean = false,
) {
    val warnings: List<String> get() = draft.contrastWarnings()
}

@HiltViewModel
class ThemeEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val themes: ThemeRepository,
    private val settingsRepository: SettingsRepository,
    private val layouts: LayoutRepository,
) : ViewModel() {

    private val route: ThemeEditorRoute = savedStateHandle.toRoute()

    private val _state = MutableStateFlow<UiState<ThemeEditorUi>>(UiState.Loading)
    val state: StateFlow<UiState<ThemeEditorUi>> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** `true` cuando se ha guardado: la pantalla vuelve atrás. */
    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        load()
    }

    fun load() = viewModelScope.launch {
        _state.value = UiState.Loading
        val all = runCatching { themes.themes.first() }.getOrDefault(BuiltInThemes.all)
        val draft = when {
            route.themeId != null -> all.firstOrNull { it.id == route.themeId }
            route.baseId != null -> all.firstOrNull { it.id == route.baseId }?.duplicate()
            else -> BuiltInThemes.Midnight.duplicate("Mi tema")
        }
        if (draft == null) {
            _state.value = UiState.Error(AppError.NotFound("tema «${route.themeId ?: route.baseId}»"), retryable = false)
            return@launch
        }
        val settings = runCatching { settingsRepository.settings.first() }.getOrDefault(KeyboardSettings())
        _state.value = UiState.Success(ThemeEditorUi(draft, settings, layouts.bundled("latin")))
    }

    private fun edit(transform: (KeyboardTheme) -> KeyboardTheme) {
        _state.update { current ->
            if (current is UiState.Success) UiState.Success(current.data.copy(draft = transform(current.data.draft), dirty = true)) else current
        }
    }

    fun setName(name: String) = edit { it.copy(name = name.take(40)) }
    fun setColor(role: ColorRole, color: Argb) = edit { it.copy(colors = it.colors.with(role, color)) }
    fun setShape(shape: KeyShape) = edit { it.copy(keyShape = shape) }
    fun setFont(font: KeyFont) = edit { it.copy(font = font) }
    fun setBorders(on: Boolean) = edit { it.copy(keyBorders = on) }
    fun setShadows(on: Boolean) = edit { it.copy(keyShadows = on) }
    fun setDark(on: Boolean) = edit { it.copy(darkVariant = on) }
    fun setBackground(background: ThemeBackground) = edit { it.copy(background = background) }
    fun fixContrast() = edit { it.fixContrast() }

    fun save(andSelect: Boolean) = viewModelScope.launch {
        val current = (_state.value as? UiState.Success)?.data ?: return@launch
        when (val result = themes.save(current.draft)) {
            is Outcome.Success -> {
                if (andSelect) themes.select(result.value.id)
                _saved.value = true
            }
            is Outcome.Failure -> _message.value = result.error.message
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
