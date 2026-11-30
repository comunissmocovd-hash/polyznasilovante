package com.polyznasilovante.app.feature.themes

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.core.model.theme.KeyboardTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(
    onBack: () -> Unit,
    onEdit: (themeId: String) -> Unit,
    onDuplicate: (baseId: String) -> Unit,
    viewModel: ThemesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Importar: el usuario elige un .json con un tema exportado.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()
            if (text.isNullOrBlank()) viewModel.consumeEvent() else viewModel.import(text)
        }
    }

    LaunchedEffect(event) {
        when (val e = event) {
            is ThemesEvent.Message -> snackbar.showSnackbar(e.text)
            is ThemesEvent.Export -> {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "Tema «${e.themeName}» de Polyznasilovante")
                    putExtra(Intent.EXTRA_TEXT, e.json)
                }
                runCatching { context.startActivity(Intent.createChooser(share, "Exportar tema")) }
            }
            null -> Unit
        }
        if (event != null) viewModel.consumeEvent()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Temas") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                actions = {
                    IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }) {
                        Icon(Icons.Outlined.FileOpen, "Importar tema")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        StateContent(state, Modifier.padding(padding), emptyText = "No hay temas") { ui ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(ui.themes, key = { it.id }) { theme ->
                    ThemeCard(
                        theme = theme,
                        active = theme.id == ui.activeId,
                        onSelect = { viewModel.select(theme.id) },
                        onEdit = { onEdit(theme.id) },
                        onDuplicate = { onDuplicate(theme.id) },
                        onDelete = { viewModel.delete(theme.id) },
                        onExport = { viewModel.export(theme) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: KeyboardTheme,
    active: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
) {
    val c = theme.colors
    Card(
        onClick = onSelect,
        colors = CardDefaults.cardColors(),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (active) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier),
    ) {
        // Miniatura: tres filas de «teclas» con los colores del tema.
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(c.background.asInt))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(8) {
                        Box(
                            Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(c.key.asInt)),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1.5f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(c.functionKey.asInt)))
                Box(Modifier.weight(5f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(c.key.asInt)))
                Box(Modifier.weight(1.5f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(c.accentKey.asInt)))
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (active) Icon(Icons.Filled.CheckCircle, "Activo", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f).padding(start = if (active) 8.dp else 0.dp, top = 8.dp, bottom = 8.dp)) {
                Text(theme.name, style = MaterialTheme.typography.titleMedium)
                val warnings = theme.contrastWarnings()
                Text(
                    when {
                        theme.useDynamicColor -> "Colores del fondo de pantalla (Android 12+)"
                        warnings.isNotEmpty() -> "Contraste bajo: ${warnings.joinToString()}"
                        theme.isBuiltIn -> "Incluido"
                        else -> "Personalizado"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (warnings.isNotEmpty() && !theme.useDynamicColor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!theme.isBuiltIn) IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Editar") }
            IconButton(onClick = onDuplicate) { Icon(Icons.Outlined.ContentCopy, "Duplicar y editar") }
            IconButton(onClick = onExport) { Icon(Icons.Outlined.Share, "Exportar") }
            if (!theme.isBuiltIn) IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Borrar") }
        }
    }
}
