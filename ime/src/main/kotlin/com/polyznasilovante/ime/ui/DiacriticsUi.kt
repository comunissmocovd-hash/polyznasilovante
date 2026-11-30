package com.polyznasilovante.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polyznasilovante.core.designsystem.LocalKeyFontFamily
import com.polyznasilovante.core.designsystem.LocalKeyboardPalette
import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.DiacriticMode
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.unicode.CombiningMark
import com.polyznasilovante.core.unicode.DiacriticComposer
import com.polyznasilovante.core.unicode.MarkSection
import com.polyznasilovante.ime.engine.EnterAction

private val STRIP_HEIGHT = 36.dp
private val CHIP_ROW_HEIGHT = 34.dp
private const val DOTTED_CIRCLE = "◌"

/** Rótulo corto del modo: «+» = después de la letra, «→» = tecla muerta. */
private fun modeLabel(mode: DiacriticMode): String =
    if (mode == DiacriticMode.DEAD_KEY) "$DOTTED_CIRCLÉ→" else "+$DOTTED_CIRCLÉ"

private fun modeDescription(mode: DiacriticMode): String =
    if (mode == DiacriticMode.DEAD_KEY) "Modo tecla muerta: la marca se aplica a la siguiente letra"
    else "Modo combinante: la marca se añade a la letra anterior"

/** Una ficha redondeada pulsable, común a barras y selectores. */
@Composable
internal fun Chip(
    text: String,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 18,
) {
    val palette = LocalKeyboardPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(30.dp)
            .widthIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accentKey else palette.key)
            .semantics {
                contentDescription = description
                role = Role.Button
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Text(
            text = text,
            color = if (selected) palette.accentLabel else palette.label,
            fontFamily = LocalKeyFontFamily.current,
            fontSize = fontSize.sp,
            maxLines = 1,
        )
    }
}

/** Barra rápida sobre las letras: modo, marcas recientes y habituales, y acceso al panel completo. */
@Composable
fun DiacriticStrip(
    marks: List<String>,
    pending: List<String>,
    mode: DiacriticMode,
    actions: KeyboardActions,
    feedback: KeyFeedback,
    settings: KeyboardSettings,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(STRIP_HEIGHT).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Chip(
            text = modeLabel(mode),
            selected = mode == DiacriticMode.DEAD_KEY,
            description = modeDescription(mode),
            onClick = { actions.onAction(KeyAction.DEAD_KEY_TOGGLE) },
            fontSize = 14,
        )
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(marks, key = { it }) { mark ->
                Chip(
                    text = DiacriticComposer.displayOf(mark),
                    selected = mark in pending,
                    description = "Diacrítico U+" + Integer.toHexString(mark.codePointAt(0)).uppercase().padStart(4, '0'),
                    onClick = {
                        feedback.perform(FeedbackKind.STANDARD, settings)
                        actions.onDiacritic(mark)
                    },
                )
            }
        }
        Chip(
            text = "⋯",
            selected = false,
            description = "Todos los diacríticos",
            onClick = { actions.onAction(KeyAction.TAB_DIACRITICS) },
        )
    }
}

/** Selector de alfabeto del modo Políglota. */
@Composable
fun ScriptChips(
    scripts: List<Script>,
    selected: Script,
    onSelect: (Script) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().height(CHIP_ROW_HEIGHT),
        contentPadding = PaddingValues(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(scripts, key = { it.name }) { script ->
            Chip(
                text = KeyboardTab.forScript(script)?.defaultLabel ?: script.isoCode,
                selected = script == selected,
                description = script.nativeName,
                onClick = { onSelect(script) },
                fontSize = 15,
            )
        }
    }
}

/**
 * Panel completo: secciones (recientes, encima, debajo, superpuestos, dobles, cirílicos),
 * nombre Unicode de la última marca y una fila inferior para volver, cambiar de modo,
 * escribir espacios y borrar.
 */
@Composable
fun DiacriticsPanel(
    content: PanelContent.Diacritics,
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: Dp,
) {
    val palette = LocalKeyboardPalette.current
    val catalog = content.catalog
    val recentMarks = remember(content.recents, catalog) { content.recents.mapNotNull(catalog::find) }
    // null = pestaña de recientes.
    var section by remember { mutableStateOf(if (recentMarks.isEmpty()) MarkSection.ABOVE else null) }
    var lastMark by remember { mutableStateOf<CombiningMark?>(null) }
    val currentSection = section
    val marks = if (currentSection == null) recentMarks else catalog.bySection[currentSection].orEmpty()
    val pending = state.engine.pendingMarks
    val mode = state.settings.diacriticMode

    val infoHeight = 18.dp
    val gridHeight = (keyHeight * 3 - CHIP_ROW_HEIGHT - infoHeight).coerceAtLeast(keyHeight)

    Column(Modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(CHIP_ROW_HEIGHT),
            contentPadding = PaddingValues(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (recentMarks.isNotEmpty()) {
                item(key = "recent") {
                    Chip("Recientes", section == null, "Recientes", { section = null }, fontSize = 13)
                }
            }
            items(catalog.bySection.keys.toList(), key = { it.name }) { s ->
                Chip(s.labelEs, section == s, s.labelEs, { section = s }, fontSize = 13)
            }
        }

        Text(
            text = lastMark?.let { "${it.display}  ${it.codeLabel} · ${it.name.lowercase()}" }
                ?: "${modeDescription(mode)} · Unicode ${catalog.unicodeVersion}",
            color = palette.hint,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().height(infoHeight).padding(horizontal = 10.dp),
        )

        if (marks.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(gridHeight), contentAlignment = Alignment.Center) {
                Text("Aún no has usado ningún diacrítico", color = palette.hint, fontSize = 13.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 46.dp),
                modifier = Modifier.fillMaxWidth().height(gridHeight).padding(horizontal = 4.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(marks, key = { it.hex }) { mark ->
                    val isPending = mark.text in pending
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isPending) palette.accentKey else palette.key)
                            .then(if (state.theme.keyBorders) Modifier.border(1.dp, palette.border, RoundedCornerShape(8.dp)) else Modifier)
                            .semantics {
                                contentDescription = "${mark.name.lowercase()}, ${mark.codeLabel}"
                                role = Role.Button
                            }
                            .clickable {
                                feedback.perform(FeedbackKind.STANDARD, state.settings)
                                lastMark = mark
                                actions.onDiacritic(mark.text)
                            },
                    ) {
                        Text(
                            text = mark.display,
                            color = if (isPending) palette.accentLabel else palette.label,
                            fontFamily = LocalKeyFontFamily.current,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        val bottomKeys = remember(mode) {
            listOf(
                ActionKey(KeyAction.TAB_LETTERS, label = "ABC", width = 1.5f),
                ActionKey(KeyAction.DEAD_KEY_TOGGLE, label = modeLabel(mode), width = 1.5f),
                ActionKey(KeyAction.SPACE, width = 5f),
                ActionKey(KeyAction.BACKSPACE, width = 2f),
            )
        }
        val context = KeyContext(
            shift = state.engine.shift,
            script = null,
            settings = state.settings,
            theme = state.theme,
            enterAction = EnterAction.NEWLINE,
            spaceLabel = "espacio",
        )
        Row(Modifier.fillMaxWidth().height(keyHeight).padding(horizontal = 2.dp)) {
            bottomKeys.forEach { key ->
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
}
