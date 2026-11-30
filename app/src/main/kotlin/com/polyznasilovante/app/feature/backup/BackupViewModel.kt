package com.polyznasilovante.app.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polyznasilovante.core.data.repository.BackupRepository
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

/** Estado de la pantalla: en reposo, trabajando o con el resultado de la última operación. */
sealed interface BackupState {
    data object Idle : BackupState
    data object Working : BackupState
    data class Done(val message: String, val details: List<String> = emptyList()) : BackupState
    data class Failed(val error: AppError) : BackupState
}

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backup: BackupRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<BackupState>(BackupState.Idle)
    val state: StateFlow<BackupState> = _state.asStateFlow()

    /** Escribe la copia en el archivo que eligió el usuario. */
    fun export(open: () -> OutputStream?) = viewModelScope.launch {
        _state.value = BackupState.Working
        _state.value = when (val json = backup.export()) {
            is Outcome.Success -> withContext(Dispatchers.IO) {
                runCatching { open()?.use { it.write(json.value.encodeToByteArray()) } ?: error("no se pudo abrir el archivo") }
                    .fold(
                        onSuccess = { BackupState.Done("Copia guardada (${json.value.length / 1024 + 1} KB)") },
                        onFailure = { BackupState.Failed(AppError.Io(it.message ?: "escritura")) },
                    )
            }
            is Outcome.Failure -> BackupState.Failed(json.error)
        }
    }

    fun import(open: () -> InputStream?) = viewModelScope.launch {
        _state.value = BackupState.Working
        val text = withContext(Dispatchers.IO) { runCatching { open()?.use { it.readBytes().decodeToString() } }.getOrNull() }
        if (text.isNullOrBlank()) {
            _state.value = BackupState.Failed(AppError.Io("el archivo está vacío o no se pudo leer"))
            return@launch
        }
        _state.value = when (val report = backup.import(text)) {
            is Outcome.Success -> BackupState.Done(report.value.summary, report.value.skipped)
            is Outcome.Failure -> BackupState.Failed(report.error)
        }
    }
}
