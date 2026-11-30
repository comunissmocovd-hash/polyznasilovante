package com.polyznasilovante.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polyznasilovante.core.designsystem.LocalKeyboardPalette
import com.polyznasilovante.core.designsystem.PolyFonts
import com.polyznasilovante.core.model.emoji.EmojiEntry
import com.polyznasilovante.core.model.emoji.SkinTone
import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.tab.KeyboardTab
import kotlinx.coroutines.launch

private val CATEGORY_ROW_HEIGHT = 38.dp
private val EMOJI_FONT: FontFamily get() = PolyFonts.emojiFamily ?: FontFamily.Default

/** Elementos de la rejilla: cabecera de sección o emoji. */
private sealed interface EmojiGridItem {
    val key: String

    data class Header(val title: String, override val key: String) : EmojiGridItem
    data class Cell(val text: String, val entry: EmojiEntry?, override val key: String) : EmojiGridItem
}

/**
 * Celda de emoji: toque = escribir (con el tono por defecto); pulsación larga = elegir tono.
 */
@Composable
private fun EmojiCell(
    text: String,
    entry: EmojiEntry?,
    tone: SkinTone,
    popups: PopupController,
    actions: KeyboardActions,
    feedback: KeyFeedback,
    state: ImeUiState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalKeyboardPalette.current
    var bounds by remember { mutableStateOf(Rect.Zero) }
    var pressed by remember { mutableStateOf(false) }
    val minCell = with(LocalDensity.current) { 44.dp.toPx() }
    val latestText by rememberUpdatedState(entry?.withTone(tone) ?: text)
    val latestEntry by rememberUpdatedState(entry)
    val latestSettings by rememberUpdatedState(state.settings)

    val handler = remember(popups, actions, feedback) {
        object : KeyGestureHandler {
            override fun onDown() {
                pressed = true
            }

            // La vibración va al confirmar, no al tocar: así desplazar la lista no vibra.
            override fun onTap() {
                feedback.perform(FeedbackKind.STANDARD, latestSettings)
                actions.onEmoji(latestText)
            }

            override fun onLongPress(position: Offset) {
                val current = latestEntry
                if (current != null && current.supportsSkinTone) {
                    feedback.perform(FeedbackKind.STANDARD, latestSettings)
                    popups.open(listOf(current.value) + current.skinVariants, bounds, bounds.topLeft + position, minCell)
                }
            }

            override fun onLongDrag(position: Offset) = popups.moveTo(bounds.topLeft + position)

            override fun onLongRelease() {
                actions.onEmoji(popups.close() ?: latestText)
            }

            override fun onEnd() {
                pressed = false
                if (popups.popup != null) popups.close()
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) palette.keyPressed else palette.background)
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .semantics {
                contentDescription = entry?.displayName ?: text
                role = Role.Button
            }
            .keyGestures(state.settings.longPressDelayMs.toLong(), GestureMode.SCROLLABLE, handler),
    ) {
        Text(text = entry?.withTone(tone) ?: text, fontFamily = EMOJI_FONT, fontSize = 26.sp, maxLines = 1)
        if (entry?.supportsSkinTone == true) {
            // Marca pequeña: este emoji tiene tonos de piel.
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.hint),
            )
        }
    }
}

@Composable
fun EmojiPanel(
    content: PanelContent.Emoji,
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: Dp,
) {
    val palette = LocalKeyboardPalette.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val items: List<EmojiGridItem> = remember(content) {
        buildList {
            if (content.recents.isNotEmpty()) {
                add(EmojiGridItem.Header("Recientes", "h_recent"))
                content.recents.forEach { add(EmojiGridItem.Cell(it, null, "r_$it")) }
            }
            content.sections.forEach { section ->
                add(EmojiGridItem.Header(section.category.labelEs, "h_${section.category.name}"))
                section.entries.forEach { add(EmojiGridItem.Cell(it.value, it, "${section.category.name}_${it.value}")) }
            }
        }
    }
    // Índice de la cabecera de cada chip, para saltar a la sección.
    val headerIndex: List<Pair<String, Int>> = remember(items, content) {
        buildList {
            items.forEachIndexed { index, item ->
                if (item is EmojiGridItem.Header) {
                    val icon = if (item.key == "h_recent") "🕘" else content.sections
                        .firstOrNull { "h_${it.category.name}" == item.key }?.category?.icon ?: "•"
                    add(icon to index)
                }
            }
        }
    }
    val current by remember(headerIndex) {
        derivedStateOf {
            val first = gridState.firstVisibleItemIndex
            headerIndex.lastOrNull { it.second <= first }?.second ?: headerIndex.firstOrNull()?.second ?: 0
        }
    }

    val gridHeight = (keyHeight * 3 - CATEGORY_ROW_HEIGHT).coerceAtLeast(keyHeight)

    Column(Modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(CATEGORY_ROW_HEIGHT),
            contentPadding = PaddingValues(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "search") {
                Chip("🔍", false, "Buscar emoji", { actions.onEmojiSearch(true) }, fontSize = 16)
            }
            items(headerIndex, key = { it.second }) { (icon, index) ->
                Chip(icon, index == current, "Ir a la sección", {
                    scope.launch { gridState.scrollToItem(index) }
                }, fontSize = 18)
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 44.dp),
            modifier = Modifier.fillMaxWidth().height(gridHeight).padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(
                items = items,
                key = { it.key },
                span = { item -> if (item is EmojiGridItem.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
            ) { item ->
                when (item) {
                    is EmojiGridItem.Header -> Text(
                        text = item.title,
                        color = palette.hint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp),
                    )
                    is EmojiGridItem.Cell -> EmojiCell(
                        text = item.text,
                        entry = item.entry,
                        tone = content.tone,
                        popups = popups,
                        actions = actions,
                        feedback = feedback,
                        state = state,
                    )
                }
            }
        }

        PanelKeyRow(
            keys = listOf(
                ActionKey(KeyAction.TAB_LETTERS, label = "ABC", width = 1.5f),
                ActionKey(KeyAction.SPACE, width = 5f),
                ActionKey(KeyAction.BACKSPACE, width = 1.5f),
                ActionKey(KeyAction.ENTER, width = 1.5f),
            ),
            state = state, actions = actions, popups = popups, feedback = feedback, keyHeight = keyHeight,
        )
    }
}

/** Búsqueda: barra con lo tecleado, resultados en una fila y teclado latino debajo. */
@Composable
fun EmojiSearchPanel(
    content: PanelContent.EmojiSearch,
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: Dp,
    keyGrid: @Composable (PanelContent.Keys) -> Unit,
) {
    val palette = LocalKeyboardPalette.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(palette.key)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🔍", fontSize = 14.sp)
            Text(
                text = content.query.ifEmpty { "Buscar emoji (español o inglés)…" } + if (content.query.isNotEmpty()) "▏" else "",
                color = if (content.query.isEmpty()) palette.hint else palette.label,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.CenterStart) {
            when {
                content.query.isBlank() -> Text(
                    "Escribe para buscar · ✕ para volver",
                    color = palette.hint, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp),
                )
                content.results.isEmpty() -> Text(
                    "Sin resultados para «${content.query.trim()}»",
                    color = palette.hint, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp),
                )
                else -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(content.results, key = { it.value }) { entry ->
                        EmojiCell(
                            text = entry.value,
                            entry = entry,
                            tone = content.tone,
                            popups = popups,
                            actions = actions,
                            feedback = feedback,
                            state = state,
                            modifier = Modifier.width(46.dp),
                        )
                    }
                }
            }
        }

        keyGrid(PanelContent.Keys(content.keys, KeyboardTab.LATIN, Script.LATIN))
    }
}
