package com.polyznasilovante.app.feature.privacy

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.feature.tabs.labelEs
import com.polyznasilovante.app.ui.components.SectionHeader
import com.polyznasilovante.app.ui.components.SliderRow
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.app.ui.components.SwitchRow
import kotlin.math.roundToInt

/** Nombre visible de una app; si no está instalada o no se puede leer, el paquete. */
private fun PackageManager.labelOf(packageName: String): String = runCatching {
    getApplicationLabel(getApplicationInfo(packageName, 0)).toString()
}.getOrDefault(packageName)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(onBack: () -> Unit, viewModel: PrivacyViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val packageManager = LocalContext.current.packageManager
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacidad y memoria") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        StateContent(state, Modifier.padding(padding)) { ui ->
            val s = ui.settings
            Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
                Text(
                    "Polyznasilovante no tiene permiso de Internet: nada de lo que escribes sale del dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )

                SectionHeader("Memoria por app")
                SwitchRow(
                    "Recordar la pestaña de cada app",
                    s.perAppMemoryEnabled,
                    viewModel::setMemoryEnabled,
                    "Al volver a una app, el teclado abre el último alfabeto que usaste en ella. Al desactivarlo se borra lo guardado.",
                )
                if (s.perAppMemoryEnabled) {
                    if (ui.remembered.isEmpty()) {
                        Text("Aún no hay apps recordadas.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
                    } else {
                        ui.remembered.forEach { entry ->
                            ListItem(
                                headlineContent = { Text(packageManager.labelOf(entry.packageName)) },
                                supportingContent = { Text("${entry.tab.defaultLabel} · ${entry.tab.labelEs()}") },
                                trailingContent = {
                                    IconButton(onClick = { viewModel.forget(entry.packageName) }) { Icon(Icons.Outlined.Delete, "Olvidar") }
                                },
                            )
                        }
                        OutlinedButton(onClick = { viewModel.clearMemory() }, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text("Olvidar todas")
                        }
                    }
                }

                SectionHeader("Portapapeles")
                SwitchRow(
                    "Historial del portapapeles",
                    s.clipboardHistoryEnabled,
                    viewModel::setClipboardEnabled,
                    "Nunca guarda lo que Android marca como sensible ni lo copiado en contraseñas o modo incógnito",
                )
                SliderRow("Elementos guardados", s.clipboardHistoryLimit.toFloat(), 5f..200f, { v -> viewModel.setClipboardLimit(v.roundToInt()) }, enabled = s.clipboardHistoryEnabled)
                OutlinedButton(onClick = { viewModel.clearClipboard() }, enabled = ui.clipCount > 0, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("Borrar historial (${ui.clipCount})")
                }

                SectionHeader("Recientes")
                OutlinedButton(onClick = { viewModel.clearRecents() }, modifier = Modifier.padding(16.dp)) {
                    Text("Borrar emoji, diacríticos y símbolos recientes")
                }
            }
        }
    }
}
