package com.polyznasilovante.app.feature.tabs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.SectionHeader
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.tab.KeyboardTab

/** Nombre legible de cada pestaña. */
fun KeyboardTab.labelEs(): String = when (this) {
    KeyboardTab.LATIN -> "Latino"
    KeyboardTab.IPA -> "Alfabeto Fonético Internacional"
    KeyboardTab.GREEK -> "Griego"
    KeyboardTab.CYRILLIC -> "Cirílico"
    KeyboardTab.GEORGIAN -> "Mjedruli (georgiano)"
    KeyboardTab.POLYGLOT -> "Políglota"
    KeyboardTab.ARABIC -> "Árabe"
    KeyboardTab.HEBREW -> "Hebreo"
    KeyboardTab.HANGUL -> "Hangul jamo"
    KeyboardTab.DIACRITICS -> "Diacríticos"
    KeyboardTab.NUMBERS -> "Números"
    KeyboardTab.SYMBOLS -> "Símbolos"
    KeyboardTab.EMOJI -> "Emoji"
    KeyboardTab.CLIPBOARD -> "Portapapeles"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabsScreen(onBack: () -> Unit, viewModel: TabsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pestañas y alfabetos") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                actions = { IconButton(onClick = { viewModel.reset() }) { Icon(Icons.Outlined.RestartAlt, "Restablecer") } },
            )
        },
    ) { padding ->
        StateContent(state, Modifier.padding(padding)) { settings ->
            LazyColumn(Modifier.padding(padding)) {
                item { SectionHeader("Orden y visibilidad") }
                itemsIndexed(settings.tabOrder, key = { _, tab -> tab.name }) { index, tab ->
                    val visible = tab !in settings.hiddenTabs
                    ListItem(
                        leadingContent = { Text(tab.defaultLabel, style = MaterialTheme.typography.titleMedium) },
                        headlineContent = { Text(tab.labelEs()) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { viewModel.move(tab, -1) }, enabled = index > 0) {
                                    Icon(Icons.Filled.KeyboardArrowUp, "Subir")
                                }
                                IconButton(onClick = { viewModel.move(tab, 1) }, enabled = index < settings.tabOrder.lastIndex) {
                                    Icon(Icons.Filled.KeyboardArrowDown, "Bajar")
                                }
                                Switch(checked = visible, onCheckedChange = { viewModel.setVisible(tab, it) })
                            }
                        },
                    )
                }
                item {
                    SectionHeader("Alfabetos del modo Políglota")
                    Text(
                        "Al menos uno debe quedar activo. El orden es el del selector ⊕.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                Script.polyglotMembers.forEach { script ->
                    item(key = "poly_${script.name}") {
                        val member = script in settings.polyglotScripts
                        ListItem(
                            headlineContent = { Text(script.nativeName) },
                            supportingContent = { Text(KeyboardTab.forScript(script)?.labelEs() ?: script.name) },
                            trailingContent = { Checkbox(checked = member, onCheckedChange = { viewModel.setPolyglot(script, it) }) },
                        )
                    }
                }
            }
        }
    }
}
