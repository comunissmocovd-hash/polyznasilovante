package com.polyznasilovante.app.feature.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.data.repository.AppMemoryRepository
import com.polyznasilovante.core.data.repository.ClipboardRepository
import com.polyznasilovante.core.data.repository.RecentsRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.model.content.AppTabMemory
import com.polyznasilovante.core.model.content.RecentPanel
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.settings.KeyboardSettings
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

data class PrivacyUi(
    val settings: KeyboardSettings,
    val remembered: List<AppTabMemory>,
    val clipCount: Int,
)

@HiltViewModel
class PrivacyViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val appMemory: AppMemoryRepository,
    private val clipboard: ClipboardRepository,
    private val recents: RecentsRepository,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val state: StateFlow<UiState<PrivacyUi>> = combine(settings.settings, appMemory.entries, clipboard.items) { s, entries, clips ->
        val ui: UiState<PrivacyUi> = UiState.Success(PrivacyUi(s, entries, clips.size))
        ui
    }
        .catch { emit(UiState.Error(AppError.Unexpected(it.message ?: "privacidad"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun run(done: String? = null, block: suspend () -> Outcome<*>) = viewModelScope.launch {
        when (val result = block()) {
            is Outcome.Failure -> _message.value = result.error.message
            is Outcome.Success -> done?.let { _message.value = it }
        }
    }

    /** Al desactivar la memoria por app se borra todo lo recordado. */
    fun setMemoryEnabled(enabled: Boolean) =
        run(if (enabled) null else "Memoria por app desactivada y borrada") { appMemory.setEnabled(enabled) }

    fun forget(packageName: String) = run { appMemory.forget(packageName) }
    fun clearMemory() = run("Memoria por app borrada") { appMemory.clearAll() }

    fun setClipboardEnabled(enabled: Boolean) = run { settings.update { it.copy(clipboardHistoryEnabled = enabled) } }
    fun setClipboardLimit(limit: Int) = run { settings.update { it.copy(clipboardHistoryLimit = limit) } }
    fun clearClipboard() = run("Historial del portapapeles borrado") { clipboard.clearAll() }

    fun clearRecents() = run("Recientes borrados") {
        val a = recents.clear(RecentPanel.EMOJI)
        val b = recents.clear(RecentPanel.DIACRITICS)
        val c = recents.clear(RecentPanel.SYMBOLS)
        listOf(a, b, c).firstOrNull { it is Outcome.Failure } ?: Outcome.Success(Unit)
    }

    fun consumeMessage() {
        _message.value = null
    }
}
