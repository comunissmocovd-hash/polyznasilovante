package com.polyznasilovante.ime.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.polyznasilovante.core.model.layout.KeySpec
import com.polyznasilovante.core.model.script.Script

/** Fila de teclas para los paneles que no son cuadrículas (emoji, portapapeles…). */
@Composable
internal fun PanelKeyRow(
    keys: List<KeySpec>,
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: Dp,
    script: Script? = null,
) {
    val context = KeyContext(
        shift = state.engine.shift,
        script = script,
        settings = state.settings,
        theme = state.theme,
        enterAction = state.engine.editor.enterAction,
        spaceLabel = "espacio",
    )
    Row(Modifier.fillMaxWidth().height(keyHeight).padding(horizontal = 2.dp)) {
        keys.forEach { key ->
            KeyView(
                spec = key,
                context = context,
                popups = popups,
                actions = actions,
                feedback = feedback,
                modifier = Modifier.weight(key.width).fillMaxHeight(),
            )
        }
    }
}
