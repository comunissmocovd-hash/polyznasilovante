package com.polyznasilovante.app.feature.macros

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.app.ui.components.SwitchRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacrosScreen(onBack: () -> Unit, viewModel: MacrosViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val editing by viewModel.editing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Macros de texto") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.startNew() }) { Icon(Icons.Outlined.Add, "Nueva macro") }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        StateContent(state, Modifier.padding(padding)) { ui ->
            LazyColumn(Modifier.padding(padding)) {
                item {
                    SwitchRow("Expandir macros", ui.enabled, viewModel::setEnabled, "Escribe el atajo y pulsa espacio: «;sh␣» → «ʃ »")
                }
                if (ui.macros.isEmpty()) {
                    item {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Todavía no hay macros.", style = MaterialTheme.typography.bodyLarge)
                            OutlinedButton(onClick = { viewModel.addStarterPack() }) { Text("Añadir pack de AFI (ʃ ʒ ŋ ə θ ð ː ˈ…)") }
                        }
                    }
                }
                items(ui.macros, key = { it.trigger }) { macro ->
                    ListItem(
                        headlineContent = { Text(macro.trigger, style = MaterialTheme.typography.titleMedium) },
                        supportingContent = { Text("→ ${macro.expansion}", maxLines = 2) },
                        trailingContent = {
                            Row {
                                Switch(checked = macro.enabled, onCheckedChange = { viewModel.toggle(macro) })
                                IconButton(onClick = { viewModel.delete(macro) }) { Icon(Icons.Outlined.Delete, "Borrar") }
                            }
                        },
                        modifier = Modifier.clickable { viewModel.startEdit(macro) },
                    )
                }
            }
        }
    }

    editing?.let { macro ->
        var trigger by remember(macro) { mutableStateOf(macro.trigger) }
        var expansion by remember(macro) { mutableStateOf(macro.expansion) }
        AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(if (macro.expansion.isEmpty() && macro.trigger == ";") "Nueva macro" else "Editar macro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(trigger, { trigger = it }, label = { Text("Atajo (sin espacios)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(expansion, { expansion = it }, label = { Text("Se convierte en") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.save(trigger, expansion) }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text("Cancelar") } },
        )
    }
}
