package com.polyznasilovante.app.feature.tabs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.settings.TabEditing
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.tab.KeyboardTab
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TabsViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<UiState<KeyboardSettings>> = settings.settings
        .map<KeyboardSettings, UiState<KeyboardSettings>> { UiState.Success(it) }
        .catch { emit(UiState.Error(AppError.Unexpected(it.message ?: "pestañas"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun edit(transform: (KeyboardSettings) -> KeyboardSettings) = viewModelScope.launch { settings.update(transform) }

    fun move(tab: KeyboardTab, delta: Int) = edit { TabEditing.move(it, tab, delta) }
    fun setVisible(tab: KeyboardTab, visible: Boolean) = edit { TabEditing.setVisible(it, tab, visible) }
    fun setPolyglot(script: Script, member: Boolean) = edit { TabEditing.setPolyglotMember(it, script, member) }
    fun reset() = edit { TabEditing.resetTabs(it) }
}
