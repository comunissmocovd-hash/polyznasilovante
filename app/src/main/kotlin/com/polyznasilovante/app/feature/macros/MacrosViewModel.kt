package com.polyznasilovante.app.feature.macros

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.data.repository.MacroRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MacrosUi(val macros: List<TextMacro>, val enabled: Boolean)

@HiltViewModel
class MacrosViewModel @Inject constructor(
    private val macros: MacroRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Macro en edición en el diálogo (`null` = cerrado). */
    private val _editing = MutableStateFlow<TextMacro?>(null)
    val editing: StateFlow<TextMacro?> = _editing.asStateFlow()
    private var originalTrigger: String? = null

    val state: StateFlow<UiState<MacrosUi>> = combine(macros.macros, settings.settings) { list, s ->
        val ui: UiState<MacrosUi> = UiState.Success(MacrosUi(list, s.macrosEnabled))
        ui
    }
        .catch { emit(UiState.Error(AppError.Unexpected(it.message ?: "macros"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun startNew(prefill: String = "") {
        originalTrigger = null
        _editing.value = TextMacro(trigger = ";", expansion = prefill)
    }

    fun startEdit(macro: TextMacro) {
        originalTrigger = macro.trigger
        _editing.value = macro
    }

    fun dismiss() {
        _editing.value = null
    }

    fun save(trigger: String, expansion: String) = viewModelScope.launch {
        val macro = TextMacro(trigger.trim(), expansion, enabled = _editing.value?.enabled ?: true)
        when (val result = macros.save(macro)) {
            is Outcome.Success -> {
                // Si se cambió el atajo, se borra el antiguo.
                originalTrigger?.takeIf { it != macro.trigger }?.let { macros.delete(it) }
                _editing.value = null
            }
            is Outcome.Failure -> _message.value = result.error.message
        }
    }

    fun toggle(macro: TextMacro) = viewModelScope.launch { macros.save(macro.copy(enabled = !macro.enabled)) }
    fun delete(macro: TextMacro) = viewModelScope.launch { macros.delete(macro.trigger) }
    fun setEnabled(enabled: Boolean) = viewModelScope.launch { settings.update { it.copy(macrosEnabled = enabled) } }

    /** Pack inicial útil para AFI y diacríticos. */
    fun addStarterPack() = viewModelScope.launch {
        val pack = listOf(
            TextMacro(";sh", "ʃ"), TextMacro(";zh", "ʒ"), TextMacro(";ng", "ŋ"), TextMacro(";schwa", "ə"),
            TextMacro(";th", "θ"), TextMacro(";dh", "ð"), TextMacro(";ae", "æ"), TextMacro(";oe", "œ"),
            TextMacro(";:", "ː"), TextMacro(";'", "ˈ"), TextMacro(";,", "ˌ"), TextMacro(";tie", "͡"),
        )
        pack.forEach { macros.save(it) }
        _message.value = "Añadidas ${pack.size} macros"
    }

    fun consumeMessage() {
        _message.value = null
    }
}
