package com.polyznasilovante.app.feature.writing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polyznasilovante.app.ui.components.ChoiceRow
import com.polyznasilovante.app.ui.components.SectionHeader
import com.polyznasilovante.app.ui.components.SliderRow
import com.polyznasilovante.app.ui.components.StateContent
import com.polyznasilovante.app.ui.components.SwitchRow
import com.polyznasilovante.core.model.emoji.SkinTone
import com.polyznasilovante.core.model.settings.DiacriticMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WritingScreen(onBack: () -> Unit, viewModel: WritingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escritura") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
    ) { padding ->
        StateContent(state, Modifier.padding(padding)) { s ->
            Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
                SectionHeader("Diacríticos")
                ChoiceRow(
                    "Modo",
                    listOf(DiacriticMode.COMBINING_AFTER to "Después de la letra", DiacriticMode.DEAD_KEY to "Tecla muerta"),
                    s.diacriticMode,
                ) { mode -> viewModel.update { it.copy(diacriticMode = mode) } }
                SwitchRow("Normalizar a NFC", s.normalizeToNfc, { v -> viewModel.update { it.copy(normalizeToNfc = v) } }, "e + ◌́ → é (un solo carácter). Desactívalo para conservar la secuencia combinante.")
                SwitchRow("Barra rápida de diacríticos", s.showDiacriticStrip, { v -> viewModel.update { it.copy(showDiacriticStrip = v) } }, "Sobre las letras en latín, AFI, griego, cirílico, mjedruli y Políglota")

                SectionHeader("Hangul")
                SwitchRow("Componer sílabas", s.composeHangulSyllables, { v -> viewModel.update { it.copy(composeHangulSyllables = v) } }, "Activado: 한글. Desactivado: jamo conjuntivos del bloque Hangul Jamo (한글).")

                SectionHeader("Ayudas")
                SwitchRow("Mayúscula automática", s.autoCapitalize, { v -> viewModel.update { it.copy(autoCapitalize = v) } }, "Al empezar frase, si el campo lo pide")
                SwitchRow("Punto con doble espacio", s.doubleSpacePeriod, { v -> viewModel.update { it.copy(doubleSpacePeriod = v) } })
                SwitchRow("Macros de texto", s.macrosEnabled, { v -> viewModel.update { it.copy(macrosEnabled = v) } }, "Se expanden al pulsar espacio (nunca en contraseñas)")

                SectionHeader("Emoji")
                ChoiceRow(
                    "Tono de piel por defecto",
                    listOf(
                        SkinTone.NONE to "👋", SkinTone.LIGHT to "👋🏻", SkinTone.MEDIUM_LIGHT to "👋🏼",
                        SkinTone.MEDIUM to "👋🏽", SkinTone.MEDIUM_DARK to "👋🏾", SkinTone.DARK to "👋🏿",
                    ),
                    s.defaultSkinTone,
                ) { tone -> viewModel.update { it.copy(defaultSkinTone = tone) } }
                SwitchRow("Ocultar emoji no compatibles", s.hideUnsupportedEmoji, { v -> viewModel.update { it.copy(hideUnsupportedEmoji = v) } }, "Solo afecta a Android 8–12; desde Android 13 el teclado trae todos los de Emoji 18.0")
                SliderRow("Recientes guardados", s.recentsLimit.toFloat(), 8f..120f, { v -> viewModel.update { it.copy(recentsLimit = v.roundToInt()) } })
            }
        }
    }
}
