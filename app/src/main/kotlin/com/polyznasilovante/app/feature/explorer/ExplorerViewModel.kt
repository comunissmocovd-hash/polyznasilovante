package com.polyznasilovante.app.feature.explorer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.unicode.CharInfo
import com.polyznasilovante.core.unicode.UnicodeBlockInfo
import com.polyznasilovante.core.unicode.UnicodeBlocks
import com.polyznasilovante.core.unicode.UnicodeExplorer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ExplorerUi(val title: String, val characters: List<CharInfo>)

@HiltViewModel
class ExplorerViewModel @Inject constructor() : ViewModel() {

    private val explorer = UnicodeExplorer()

    val blocks: List<UnicodeBlockInfo> = UnicodeBlocks.all

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _block = MutableStateFlow(blocks.first { it.id == "ipa" })
    val block: StateFlow<UnicodeBlockInfo> = _block.asStateFlow()

    private val _selected = MutableStateFlow<CharInfo?>(null)
    val selected: StateFlow<CharInfo?> = _selected.asStateFlow()

    @OptIn(FlowPreview::class)
    val state: StateFlow<UiState<ExplorerUi>> = combine(_query.debounce(200), _block) { q, b -> q to b }
        .map { (q, b) ->
            val ui: UiState<ExplorerUi> = if (q.isBlank()) {
                UiState.Success(ExplorerUi(b.labelEs, explorer.charactersIn(b)))
            } else {
                val results = explorer.search(q)
                if (results.isEmpty()) UiState.Empty else UiState.Success(ExplorerUi("Resultados para «${q.trim()}»", results))
            }
            ui
        }
        .flowOn(Dispatchers.Default)
        .catch { emit(UiState.Error(AppError.Unexpected(it.message ?: "explorador"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun setQuery(text: String) {
        _query.value = text.take(60)
    }

    fun selectBlock(block: UnicodeBlockInfo) {
        _query.value = ""
        _block.value = block
    }

    fun select(info: CharInfo?) {
        _selected.value = info
    }
}
