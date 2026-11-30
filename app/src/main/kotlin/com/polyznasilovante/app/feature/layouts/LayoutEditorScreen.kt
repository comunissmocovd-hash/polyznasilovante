package com.polyznasilovante.app.feature.layouts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.SliderRow
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.core.layouts.KeyPosition
import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeySpec
import com.polyznasilovante.core.model.layout.SpacerKey

private fun KeySpec.editorLabel(): String = when (this) {
    is CharKey -> label ?: text
    is ActionKey -> label ?: when (action.name) {
        "SHIFT" -> "⇧"
        "BACKSPACE" -> "⌫"
        "ENTER" -> "↵"
        "SPACE" -> "␣"
        else -> action.name.take(4).lowercase()
    }
    is SpacerKey -> "·"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutEditorScreen(onBack: () -> Unit, viewModel: LayoutEditorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmReset by remember { mutableStateOf(false) }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Editor de teclas") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                actions = {
                    val ui = (state as? com.polyznasilovante.core.model.state.UiState.Success)?.data
                    IconButton(onClick = viewModel::undo, enabled = ui?.canUndo == true) { Icon(Icons.AutoMirrored.Filled.Undo, "Deshacer") }
                    IconButton(onClick = { confirmReset = true }, enabled = ui?.customized == true) {
                        Icon(Icons.Outlined.RestartAlt, "Restablecer la original")
                    }
                    TextButton(onClick = { viewModel.save() }, enabled = ui?.dirty == true) { Text("Guardar") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        StateContent(state, Modifier.padding(padding), onRetry = { viewModel.load() }) { ui ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Text(
                    if (ui.swapFrom != null) "Toca la tecla con la que intercambiar" else "Toca una tecla para editarla",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ui.swapFrom != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )

                // Rejilla de la distribución.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(4.dp),
                ) {
                    ui.draft.rows.forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth().height(48.dp)) {
                            row.keys.forEachIndexed { index, key ->
                                val position = KeyPosition(rowIndex, index)
                                val selected = ui.selected == position
                                val swapSource = ui.swapFrom == position
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(key.width)
                                        .fillMaxSize()
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                swapSource -> MaterialTheme.colorScheme.tertiaryContainer
                                                selected -> MaterialTheme.colorScheme.primaryContainer
                                                key is SpacerKey -> MaterialTheme.colorScheme.surfaceContainer
                                                key is ActionKey -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            },
                                        )
                                        .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)) else Modifier)
                                        .semantics { contentDescription = "Fila ${rowIndex + 1}, tecla ${index + 1}: ${key.editorLabel()}" }
                                        .clickable { viewModel.tap(position) },
                                ) {
                                    Text(key.editorLabel(), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Clip)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()

                val selected = ui.selected
                val key = selected?.let { ui.draft.rows.getOrNull(it.row)?.keys?.getOrNull(it.index) }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                    if (selected == null || key == null) {
                        Text(
                            "Puedes mover teclas, cambiar lo que escriben y sus variantes, ajustar anchos o añadir teclas nuevas. " +
                                "Los cambios se aplican al teclado al guardar; «Restablecer» recupera la original.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                        Button(onClick = viewModel::insertAfterSelected, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Icon(Icons.Outlined.Add, null)
                            Text("Añadir tecla al final de la fila 1", modifier = Modifier.padding(start = 6.dp))
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            FilledTonalIconButton(onClick = { viewModel.moveSelected(0, -1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mover a la izquierda") }
                            FilledTonalIconButton(onClick = { viewModel.moveSelected(0, 1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Mover a la derecha") }
                            FilledTonalIconButton(onClick = { viewModel.moveSelected(-1, 0) }) { Icon(Icons.Filled.KeyboardArrowUp, "Mover a la fila de arriba") }
                            FilledTonalIconButton(onClick = { viewModel.moveSelected(1, 0) }) { Icon(Icons.Filled.KeyboardArrowDown, "Mover a la fila de abajo") }
                            if (ui.swapFrom == null) {
                                FilledTonalIconButton(onClick = viewModel::startSwap) { Icon(Icons.Outlined.SwapHoriz, "Intercambiar con otra tecla") }
                            } else {
                                TextButton(onClick = viewModel::cancelSwap) { Text("Cancelar") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                            Button(onClick = viewModel::insertAfterSelected) {
                                Icon(Icons.Outlined.Add, null)
                                Text("Insertar después", modifier = Modifier.padding(start = 6.dp))
                            }
                            Button(onClick = viewModel::deleteSelected) {
                                Icon(Icons.Outlined.Delete, null)
                                Text("Borrar", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                        SliderRow("Ancho", key.width, 0.5f..4f, viewModel::setWidth, steps = 13, format = { "%.2f".format(it) })
                        if (key is CharKey) {
                            CharKeyFields(key = key, onApply = viewModel::editSelected, resetKey = selected)
                        }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("¿Restablecer la original?") },
            text = { Text("Se perderán los cambios guardados de esta distribución.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    viewModel.resetToOriginal()
                }) { Text("Restablecer") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancelar") } },
        )
    }
}

/** Campos de una tecla de letra: lo que escribe, con Mayús y las variantes (separadas por espacios). */
@Composable
private fun CharKeyFields(key: CharKey, onApply: (String, String, String) -> Unit, resetKey: KeyPosition) {
    var text by remember(resetKey, key) { mutableStateOf(key.text) }
    var shifted by remember(resetKey, key) { mutableStateOf(key.shifted.orEmpty()) }
    var popup by remember(resetKey, key) { mutableStateOf(key.popup.joinToString(" ")) }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(text, { text = it }, label = { Text("Escribe") }, singleLine = true, isError = text.isEmpty(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(shifted, { shifted = it }, label = { Text("Con Mayús (vacío = automática)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(popup, { popup = it }, label = { Text("Variantes de pulsación larga (separadas por espacios)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onApply(text, shifted, popup) }, enabled = text.isNotEmpty()) { Text("Aplicar a la tecla") }
    }
}
