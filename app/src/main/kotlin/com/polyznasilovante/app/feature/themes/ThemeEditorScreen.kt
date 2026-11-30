package com.polyznasilovante.app.feature.themes

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.ChoiceRow
import com.polyznasilovante.app.ui.components.KeyboardPreview
import com.polyznasilovante.app.ui.components.SectionHeader
import com.polyznasilovante.app.ui.components.SliderRow
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.app.ui.components.SwitchRow
import com.polyznasilovante.core.model.theme.Argb
import com.polyznasilovante.core.model.theme.ColorRole
import com.polyznasilovante.core.model.theme.KeyFont
import com.polyznasilovante.core.model.theme.KeyShape
import com.polyznasilovante.core.model.theme.ThemeBackground
import com.polyznasilovante.core.model.theme.ThemeColors
import com.polyznasilovante.core.model.theme.get
import kotlin.math.roundToInt

/** Fondo contra el que se mide el contraste de cada color de texto. */
private fun surfaceFor(role: ColorRole, colors: ThemeColors): Argb? = when (role) {
    ColorRole.LABEL, ColorRole.HINT -> colors.key
    ColorRole.FUNCTION_LABEL -> colors.functionKey
    ColorRole.ACCENT_LABEL -> colors.accentKey
    ColorRole.POPUP_LABEL -> colors.popupBackground
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeEditorScreen(onBack: () -> Unit, viewModel: ThemeEditorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var editing by remember { mutableStateOf<ColorRole?>(null) }

    LaunchedEffect(saved) { if (saved) onBack() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            // Permiso persistente: el teclado lo leerá en cada arranque.
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            viewModel.setBackground(ThemeBackground.Image(uri.toString(), blurRadiusDp = 8, dimPercent = 35))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Editor de tema") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver sin guardar") } },
                actions = {
                    TextButton(onClick = { viewModel.save(andSelect = false) }) { Text("Guardar") }
                    TextButton(onClick = { viewModel.save(andSelect = true) }) { Text("Guardar y usar") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        StateContent(state, Modifier.padding(padding), onRetry = { viewModel.load() }) { ui ->
            val theme = ui.draft
            Column(Modifier.fillMaxSize().padding(padding)) {
                KeyboardPreview(settings = ui.settings, theme = theme, layout = ui.preview)
                HorizontalDivider()
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = theme.name,
                        onValueChange = viewModel::setName,
                        label = { Text("Nombre") },
                        singleLine = true,
                        isError = theme.name.isBlank(),
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )

                    if (ui.warnings.isNotEmpty()) {
                        ListItem(
                            leadingContent = { Icon(Icons.Outlined.Warning, null, tint = MaterialTheme.colorScheme.error) },
                            headlineContent = { Text("Contraste bajo") },
                            supportingContent = { Text(ui.warnings.joinToString()) },
                            trailingContent = {
                                OutlinedButton(onClick = viewModel::fixContrast) {
                                    Icon(Icons.Outlined.AutoFixHigh, null, modifier = Modifier.size(18.dp))
                                    Text("Arreglar", modifier = Modifier.padding(start = 6.dp))
                                }
                            },
                        )
                    }

                    SectionHeader("Colores")
                    ColorRole.entries.forEach { role ->
                        val color = theme.colors.get(role)
                        ListItem(
                            headlineContent = { Text(role.labelEs) },
                            supportingContent = { Text(color.toHex()) },
                            trailingContent = {
                                Box(
                                    Modifier
                                        .size(36.dp)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        .background(Color(color.asInt), CircleShape),
                                )
                            },
                            modifier = Modifier.clickable { editing = role },
                        )
                    }

                    SectionHeader("Teclas")
                    ChoiceRow(
                        "Forma",
                        listOf(KeyShape.ROUNDED to "Redondeada", KeyShape.PILL to "Píldora", KeyShape.SQUARE to "Cuadrada", KeyShape.FLAT to "Plana"),
                        theme.keyShape,
                        viewModel::setShape,
                    )
                    ChoiceRow(
                        "Fuente",
                        listOf(KeyFont.SYSTEM to "Noto", KeyFont.SERIF to "Serifa", KeyFont.MONOSPACE to "Mono"),
                        if (theme.font == KeyFont.ROUNDED) KeyFont.SYSTEM else theme.font,
                        viewModel::setFont,
                    )
                    SwitchRow("Bordes", theme.keyBorders, viewModel::setBorders)
                    SwitchRow("Sombras", theme.keyShadows, viewModel::setShadows)
                    SwitchRow("Tema oscuro", theme.darkVariant, viewModel::setDark, "Para apps que adaptan su aspecto al teclado")

                    SectionHeader("Fondo")
                    val background = theme.background
                    ChoiceRow(
                        "Tipo",
                        listOf("solid" to "Color", "gradient" to "Degradado", "image" to "Imagen"),
                        when (background) {
                            ThemeBackground.Solid -> "solid"
                            is ThemeBackground.Gradient -> "gradient"
                            is ThemeBackground.Image -> "image"
                        },
                    ) { type ->
                        when (type) {
                            "solid" -> viewModel.setBackground(ThemeBackground.Solid)
                            "gradient" -> viewModel.setBackground(ThemeBackground.Gradient(theme.colors.background, theme.colors.functionKey, 90))
                            "image" -> imagePicker.launch(arrayOf("image/*"))
                        }
                    }
                    when (background) {
                        is ThemeBackground.Gradient -> {
                            SliderRow("Ángulo", background.angleDegrees.toFloat(), 0f..360f, { v ->
                                viewModel.setBackground(background.copy(angleDegrees = v.roundToInt()))
                            }, format = { "${it.roundToInt()}°" })
                            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Colores del degradado: ", modifier = Modifier.weight(1f))
                                Box(Modifier.size(28.dp).background(Color(background.start.asInt), CircleShape))
                                Text(" → ")
                                Box(Modifier.size(28.dp).background(Color(background.end.asInt), CircleShape))
                            }
                        }
                        is ThemeBackground.Image -> {
                            SliderRow("Desenfoque (Android 12+)", background.blurRadiusDp.toFloat(), 0f..40f, { v ->
                                viewModel.setBackground(background.copy(blurRadiusDp = v.roundToInt()))
                            }, format = { "${it.roundToInt()} dp" })
                            SliderRow("Oscurecer", background.dimPercent.toFloat(), 0f..90f, { v ->
                                viewModel.setBackground(background.copy(dimPercent = v.roundToInt()))
                            }, format = { "${it.roundToInt()} %" })
                            Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text("Cambiar imagen")
                            }
                            Text(
                                "Consejo: da a las teclas algo de transparencia (opacidad) para que se vea la imagen.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                        ThemeBackground.Solid -> Unit
                    }
                }
            }

            editing?.let { role ->
                ColorPickerDialog(
                    title = role.labelEs,
                    initial = theme.colors.get(role),
                    against = surfaceFor(role, theme.colors),
                    onDismiss = { editing = null },
                    onConfirm = { color ->
                        viewModel.setColor(role, color)
                        editing = null
                    },
                )
            }
        }
    }
}
