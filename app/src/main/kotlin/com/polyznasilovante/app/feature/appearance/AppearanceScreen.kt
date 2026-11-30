package com.polyznasilovante.app.feature.appearance

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.ChoiceRow
import com.polyznasilovante.app.ui.components.KeyboardPreview
import com.polyznasilovante.app.ui.components.SectionHeader
import com.polyznasilovante.app.ui.components.SliderRow
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.app.ui.components.SwitchRow
import com.polyznasilovante.core.model.settings.HandMode
import com.polyznasilovante.core.model.settings.KeySound
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(onBack: () -> Unit, viewModel: AppearanceViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Apariencia y tacto") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                actions = { IconButton(onClick = { viewModel.resetAll() }) { Icon(Icons.Outlined.RestartAlt, "Restablecer todo") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        StateContent(state, Modifier.padding(padding)) { ui ->
            val s = ui.settings
            Column(Modifier.fillMaxSize().padding(padding)) {
                // Vista previa fija arriba: el teclado real con los ajustes actuales.
                KeyboardPreview(settings = s, theme = ui.theme, layout = ui.preview)
                HorizontalDivider()
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SectionHeader("Tamaño")
                    SliderRow("Altura de tecla (vertical)", s.keyHeightPortraitDp.toFloat(), 34f..80f, { v -> viewModel.update { it.copy(keyHeightPortraitDp = v.roundToInt()) } }, format = { "${it.roundToInt()} dp" })
                    SliderRow("Altura de tecla (horizontal)", s.keyHeightLandscapeDp.toFloat(), 34f..80f, { v -> viewModel.update { it.copy(keyHeightLandscapeDp = v.roundToInt()) } }, format = { "${it.roundToInt()} dp" })
                    SliderRow("Separación entre teclas", s.keyGapDp, 0f..12f, { v -> viewModel.update { it.copy(keyGapDp = v) } }, format = { "%.1f dp".format(it) })
                    SliderRow("Redondeo de esquinas", s.keyCornerRadiusDp, 0f..28f, { v -> viewModel.update { it.copy(keyCornerRadiusDp = v) } }, format = { "${it.roundToInt()} dp" })
                    SliderRow("Tamaño de los rótulos", s.labelScale, 0.6f..1.6f, { v -> viewModel.update { it.copy(labelScale = v) } }, format = { "${(it * 100).roundToInt()} %" })
                    SliderRow("Margen inferior", s.bottomPaddingDp.toFloat(), 0f..48f, { v -> viewModel.update { it.copy(bottomPaddingDp = v.roundToInt()) } }, format = { "${it.roundToInt()} dp" })

                    SectionHeader("Disposición")
                    ChoiceRow(
                        "Modo",
                        listOf(HandMode.FULL to "Completo", HandMode.LEFT to "Mano izq.", HandMode.RIGHT to "Mano der.", HandMode.FLOATING to "Flotante"),
                        s.handMode,
                    ) { mode -> viewModel.update { it.copy(handMode = mode) } }
                    if (s.handMode == HandMode.LEFT || s.handMode == HandMode.RIGHT) {
                        SliderRow("Ancho a una mano", s.oneHandedWidthPercent.toFloat(), 60f..95f, { v -> viewModel.update { it.copy(oneHandedWidthPercent = v.roundToInt()) } }, format = { "${it.roundToInt()} %" })
                    }
                    if (s.handMode == HandMode.FLOATING) {
                        SliderRow("Ancho flotante", s.floatingWidthPercent.toFloat(), 50f..95f, { v -> viewModel.update { it.copy(floatingWidthPercent = v.roundToInt()) } }, format = { "${it.roundToInt()} %" })
                    }
                    SwitchRow("Partir en horizontal", s.splitInLandscape, { v -> viewModel.update { it.copy(splitInLandscape = v) } }, "Hueco central en las filas de letras, para escribir con los pulgares")
                    SwitchRow("Fila de números", s.showNumberRow, { v -> viewModel.update { it.copy(showNumberRow = v) } })
                    SwitchRow("Pistas en las esquinas", s.showHints, { v -> viewModel.update { it.copy(showHints = v) } }, "Primera variante de cada tecla")
                    SwitchRow("Vista previa al pulsar", s.showKeyPreview, { v -> viewModel.update { it.copy(showKeyPreview = v) } })

                    SectionHeader("Respuesta")
                    SwitchRow("Vibración", s.hapticsEnabled, { v -> viewModel.update { it.copy(hapticsEnabled = v) } })
                    SliderRow("Intensidad de vibración", s.hapticStrength.toFloat(), 1f..100f, { v -> viewModel.update { it.copy(hapticStrength = v.roundToInt()) } }, enabled = s.hapticsEnabled)
                    ChoiceRow("Sonido", listOf(KeySound.OFF to "No", KeySound.SYSTEM to "Sistema", KeySound.SOFT_CLICK to "Propio"), s.keySound) { sound ->
                        viewModel.update { it.copy(keySound = sound) }
                    }
                    SliderRow("Volumen", s.soundVolumePercent.toFloat(), 0f..100f, { v -> viewModel.update { it.copy(soundVolumePercent = v.roundToInt()) } }, enabled = s.keySound == KeySound.SOFT_CLICK, format = { "${it.roundToInt()} %" })
                    SliderRow("Retardo de pulsación larga", s.longPressDelayMs.toFloat(), 150f..1000f, { v -> viewModel.update { it.copy(longPressDelayMs = v.roundToInt()) } }, format = { "${it.roundToInt()} ms" })

                    SectionHeader("Gestos")
                    SwitchRow("Deslizar el espacio mueve el cursor", s.spaceSwipeMovesCursor, { v -> viewModel.update { it.copy(spaceSwipeMovesCursor = v) } })
                    SwitchRow("Deslizar ⌫ a la izquierda borra palabras", s.backspaceSwipeDeletesWords, { v -> viewModel.update { it.copy(backspaceSwipeDeletesWords = v) } })
                }
            }
        }
    }
}
