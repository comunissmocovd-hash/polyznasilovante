package com.polyznasilovante.app.feature.layouts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.polyznasilovante.app.navigation.LayoutEditorRoute
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.layouts.KeyPosition
import com.polyznasilovante.core.layouts.LayoutEditor
import com.polyznasilovante.core.layouts.LayoutIndex
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LayoutSummary(val id: String, val name: String, val customized: Boolean, val problem: String?)

@HiltViewModel
class LayoutsViewModel @Inject constructor(
    private val layouts: LayoutRepository,
) : ViewModel() {

    val state: StateFlow<UiState<List<LayoutSummary>>> = layouts.customizedIds
        .map { customized ->
            val list = LayoutIndex.bundled.map { id ->
                val loaded = layouts.bundled(id)
                LayoutSummary(id, loaded.layout.name, id in customized, loaded.problem?.message)
            }
            val ui: UiState<List<LayoutSummary>> = if (list.isEmpty()) UiState.Empty else UiState.Success(list)
            ui
        }
        .catch { emit(UiState.Error(AppError.Unexpected(it.message ?: "distribuciones"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
}

/** Estado del editor: borrador, selección y modo «intercambiar con…». */
data class LayoutEditorUi(
    val draft: KeyboardLayout,
    val selected: KeyPosition? = null,
    val swapFrom: KeyPosition? = null,
    val canUndo: Boolean = false,
    val dirty: Boolean = false,
    val customized: Boolean = false,
)

@HiltViewModel
class LayoutEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val layouts: LayoutRepository,
) : ViewModel() {

    private val layoutId: String = savedStateHandle.toRoute<LayoutEditorRoute>().layoutId
    private val history = ArrayDeque<KeyboardLayout>()

    private val _state = MutableStateFlow<UiState<LayoutEditorUi>>(UiState.Loading)
    val state: StateFlow<UiState<LayoutEditorUi>> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        load()
    }

    fun load() = viewModelScope.launch {
        _state.value = UiState.Loading
        val loaded = runCatching { layouts.observe(layoutId).first() }.getOrNull()
        if (loaded == null) {
            _state.value = UiState.Error(AppError.NotFound("distribución «$layoutId»"))
            return@launch
        }
        val customized = runCatching { layoutId in layouts.customizedIds.first() }.getOrDefault(false)
        history.clear()
        _state.value = UiState.Success(LayoutEditorUi(draft = loaded.layout, customized = customized))
        loaded.problem?.let { _message.value = "Se cargó con avisos: ${it.message}" }
    }

    private fun current(): LayoutEditorUi? = (_state.value as? UiState.Success)?.data

    private fun apply(result: Outcome<KeyboardLayout>, select: KeyPosition? = current()?.selected) {
        val ui = current() ?: return
        when (result) {
            is Outcome.Success -> {
                history.addLast(ui.draft)
                while (history.size > MAX_UNDO) history.removeFirst()
                _state.value = UiState.Success(ui.copy(draft = result.value, selected = select, swapFrom = null, canUndo = true, dirty = true))
            }
            is Outcome.Failure -> _message.value = result.error.message
        }
    }

    fun tap(position: KeyPosition) {
        val ui = current() ?: return
        val from = ui.swapFrom
        if (from != null) {
            apply(LayoutEditor.swap(ui.draft, from, position), select = position)
        } else {
            _state.update { UiState.Success(ui.copy(selected = if (ui.selected == position) null else position)) }
        }
    }

    fun startSwap() {
        val ui = current() ?: return
        _state.value = UiState.Success(ui.copy(swapFrom = ui.selected))
    }

    fun cancelSwap() {
        val ui = current() ?: return
        _state.value = UiState.Success(ui.copy(swapFrom = null))
    }

    /** Mueve la tecla elegida: a izquierda/derecha dentro de su fila, o a la fila de arriba/abajo. */
    fun moveSelected(dRow: Int, dIndex: Int) {
        val ui = current() ?: return
        val from = ui.selected ?: return
        val rows = ui.draft.rows
        val to = if (dRow == 0) {
            val index = from.index + dIndex
            if (index !in rows[from.row].keys.indices) return
            KeyPosition(from.row, index)
        } else {
            val row = from.row + dRow
            if (row !in rows.indices) return
            KeyPosition(row, from.index.coerceAtMost(rows[row].keys.size))
        }
        apply(LayoutEditor.move(ui.draft, from, to), select = to)
    }

    fun editSelected(text: String, shifted: String, popupText: String) {
        val ui = current() ?: return
        val at = ui.selected ?: return
        val popup = popupText.split(' ', '\n', '\t').filter { it.isNotBlank() }
        apply(LayoutEditor.editChar(ui.draft, at, text, shifted.ifBlank { null }, popup))
    }

    fun setWidth(width: Float) {
        val ui = current() ?: return
        val at = ui.selected ?: return
        apply(LayoutEditor.setWidth(ui.draft, at, (width * 4).toInt() / 4f))
    }

    fun insertAfterSelected() {
        val ui = current() ?: return
        val at = ui.selected ?: KeyPosition(0, ui.draft.rows.firstOrNull()?.keys?.size ?: 0)
        val target = KeyPosition(at.row, at.index + 1)
        apply(LayoutEditor.insert(ui.draft, target, CharKey(text = "?")), select = target)
    }

    fun deleteSelected() {
        val ui = current() ?: return
        val at = ui.selected ?: return
        apply(LayoutEditor.remove(ui.draft, at), select = null)
    }

    fun undo() {
        val ui = current() ?: return
        val previous = history.removeLastOrNull() ?: return
        _state.value = UiState.Success(ui.copy(draft = previous, selected = null, swapFrom = null, canUndo = history.isNotEmpty(), dirty = true))
    }

    fun save() = viewModelScope.launch {
        val ui = current() ?: return@launch
        when (val result = layouts.saveUserLayout(ui.draft)) {
            is Outcome.Success -> {
                _state.value = UiState.Success(ui.copy(dirty = false, customized = true))
                _message.value = "Guardada: el teclado ya la usa"
            }
            is Outcome.Failure -> _message.value = result.error.message
        }
    }

    fun resetToOriginal() = viewModelScope.launch {
        when (val result = layouts.resetUserLayout(layoutId)) {
            is Outcome.Success -> {
                load()
                _message.value = "Restablecida la distribución original"
            }
            is Outcome.Failure -> _message.value = result.error.message
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    private companion object {
        const val MAX_UNDO = 40
    }
}
