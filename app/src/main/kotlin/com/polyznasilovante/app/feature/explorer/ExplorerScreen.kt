package com.polyznasilovante.app.feature.explorer

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.core.designsystem.rememberKeyFontFamily
import com.polyznasilovante.core.model.theme.KeyFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerScreen(onBack: () -> Unit, viewModel: ExplorerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val block by viewModel.block.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Misma cadena de fuentes Noto que el teclado: se ven todos los bloques.
    val font = rememberKeyFontFamily(KeyFont.SYSTEM)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Explorador Unicode") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                placeholder = { Text("Nombre, U+0283 o pega un carácter") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(viewModel.blocks, key = { it.id }) { b ->
                    FilterChip(selected = b == block && query.isBlank(), onClick = { viewModel.selectBlock(b) }, label = { Text(b.labelEs) })
                }
            }
            StateContent(state, emptyText = "Sin resultados. Prueba con palabras en inglés («small letter esh») o en español («agudo», «cirílica»).") { ui ->
                Column {
                    Text(
                        "${ui.title} · ${ui.characters.size}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(52.dp),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(ui.characters, key = { it.codePoint }) { info ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .semantics { contentDescription = "${info.name.lowercase()}, ${info.codeLabel}" }
                                    .clickable { viewModel.select(info) },
                            ) {
                                Text(info.display, fontFamily = font, fontSize = 24.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    selected?.let { info ->
        AlertDialog(
            onDismissRequest = { viewModel.select(null) },
            title = { Text(info.codeLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(info.display, fontFamily = font, fontSize = 64.sp)
                    Text(info.name, style = MaterialTheme.typography.titleMedium)
                    info.block?.let { Text(it.labelEs, style = MaterialTheme.typography.bodyMedium) }
                    if (info.decomposition.isNotEmpty()) {
                        Text(
                            "Se descompone en: " + info.decomposition.joinToString(" + ") { part ->
                                "U+" + Integer.toHexString(part.codePointAt(0)).uppercase().padStart(4, '0')
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (info.isMark) Text("Marca combinante: se aplica a la letra anterior.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    runCatching { clipboard?.setPrimaryClip(ClipData.newPlainText(info.codeLabel, info.text)) }
                    viewModel.select(null)
                }) { Text("Copiar") }
            },
            dismissButton = { TextButton(onClick = { viewModel.select(null) }) { Text("Cerrar") } },
        )
    }
}
