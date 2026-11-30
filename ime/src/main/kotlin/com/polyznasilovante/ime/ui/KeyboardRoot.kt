package com.polyznasilovante.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.res.Configuration
import com.polyznasilovante.core.designsystem.KeyboardPalette
import com.polyznasilovante.core.designsystem.LocalKeyboardPalette
import com.polyznasilovante.core.designsystem.brushFor
import com.polyznasilovante.core.designsystem.rememberKeyboardPalette
import com.polyznasilovante.core.designsystem.LocalKeyFontFamily
import com.polyznasilovante.core.designsystem.rememberKeyFontFamily
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.settings.HandMode
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.tab.SymbolSection
import com.polyznasilovante.core.model.theme.ThemeBackground
import com.polyznasilovante.ime.keys.SystemRows
import coil3.compose.AsyncImage
import kotlin.math.roundToInt

private val TAB_BAR_HEIGHT = 40.dp
private const val PLACEHOLDER_ROWS = 4

@Composable
fun KeyboardRoot(state: ImeUiState, actions: KeyboardActions) {
    val palette = rememberKeyboardPalette(state.theme)
    val popups = remember { PopupController() }
    val feedback = rememberKeyFeedback()
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val settings = state.settings
    val keyHeight = settings.keyHeightDp(landscape).dp
    val keyFont = rememberKeyFontFamily(state.theme.font)

    // Las distribuciones se escriben en orden visual: siempre de izquierda a derecha,
    // también en árabe y hebreo. El texto de cada tecla conserva su propia dirección.
    CompositionLocalProvider(
        LocalKeyboardPalette provides palette,
        LocalKeyFontFamily provides keyFont,
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { popups.containerWidth = it.width.toFloat() },
        ) {
            if (settings.handMode == HandMode.FLOATING) {
                FloatingFrame(state, actions) {
                    KeyboardSurface(state, actions, popups, feedback, keyHeight, floating = true)
                }
            } else {
                // Fuera del modo flotante, toda la ventana es táctil.
                LaunchedEffect(Unit) { actions.onFloatingBounds(null) }
                KeyboardSurface(state, actions, popups, feedback, keyHeight, floating = false)
            }
            OverlayLayer(popups, palette, state)
        }
    }
}

/** Fondo (color, degradado o imagen) + barra de pestañas + cuerpo. */
@Composable
private fun KeyboardSurface(
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: androidx.compose.ui.unit.Dp,
    floating: Boolean,
) {
    val palette = LocalKeyboardPalette.current
    val settings = state.settings
    val background = state.theme.background
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.background)
            .then(
                if (background is ThemeBackground.Gradient) {
                    Modifier.drawBehind { drawRect(background.brushFor(size)) }
                } else {
                    Modifier
                },
            ),
    ) {
        if (background is ThemeBackground.Image) {
            // La imagen la eligió el usuario en la app (permiso de lectura persistente).
            AsyncImage(
                model = background.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(background.blurRadiusDp.coerceIn(0, 40).dp),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = background.dimPercent.coerceIn(0, 90) / 100f)),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (floating) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                .padding(bottom = if (floating) 4.dp else settings.bottomPaddingDp.dp),
        ) {
            TabBar(
                tabs = settings.visibleTabs,
                selected = state.engine.tab,
                onSelect = actions::onTabSelected,
                onSettings = { actions.onAction(KeyAction.OPEN_SETTINGS) },
                onHide = { actions.onAction(KeyAction.HIDE_KEYBOARD) },
            )
            HandModeBox(settings.handMode, settings.oneHandedWidthPercent) {
                Body(state, actions, popups, feedback, keyHeight)
            }
        }
    }
}

/**
 * Teclado flotante: tarjeta más estrecha que se arrastra por el asa superior.
 * La ventana mide siempre lo mismo (tarjeta + recorrido vertical máximo) y solo la tarjeta
 * recibe toques: el servicio fija esa zona en `onComputeInsets`.
 */
@Composable
private fun FloatingFrame(
    state: ImeUiState,
    actions: KeyboardActions,
    content: @Composable () -> Unit,
) {
    val settings = state.settings
    val palette = LocalKeyboardPalette.current
    val density = LocalDensity.current
    // Un único estado durante toda la vida del marco (el gesto lo captura); se sincroniza con los ajustes.
    var offsetX by remember { mutableFloatStateOf(settings.floatingOffsetX) }
    var bottomDp by remember { mutableFloatStateOf(settings.floatingBottomDp.toFloat()) }
    LaunchedEffect(settings.floatingOffsetX, settings.floatingBottomDp) {
        offsetX = settings.floatingOffsetX
        bottomDp = settings.floatingBottomDp.toFloat()
    }
    val maxBottom = KeyboardSettings.FLOATING_MAX_BOTTOM_DP.toFloat()
    val latestActions by rememberUpdatedState(actions)
    val shape = RoundedCornerShape(18.dp)

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cardWidth = maxWidth * (settings.floatingWidthPercent / 100f)
        val freeWidthPx = with(density) { (maxWidth - cardWidth).toPx() }
        Column(Modifier.fillMaxWidth()) {
            Spacer(Modifier.height((maxBottom - bottomDp).coerceAtLeast(0f).dp))
            Column(
                modifier = Modifier
                    .offset { IntOffset((freeWidthPx * offsetX).roundToInt(), 0) }
                    .width(cardWidth)
                    .shadow(10.dp, shape)
                    .clip(shape)
                    .background(palette.background)
                    .onGloballyPositioned { coordinates ->
                        val r = coordinates.boundsInWindow()
                        latestActions.onFloatingBounds(
                            FloatingRegion(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt()),
                        )
                    },
            ) {
                // Asa para arrastrar.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .semantics { contentDescription = "Mover el teclado flotante" }
                        .pointerInput(freeWidthPx) {
                            detectDragGestures(
                                onDragEnd = { latestActions.onFloatingMoved(offsetX, bottomDp.roundToInt()) },
                            ) { change, drag ->
                                change.consume()
                                if (freeWidthPx > 0f) offsetX = (offsetX + drag.x / freeWidthPx).coerceIn(0f, 1f)
                                bottomDp = (bottomDp - drag.y / density.density).coerceIn(0f, maxBottom)
                            }
                        },
                ) {
                    Box(
                        Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.hint),
                    )
                }
                content()
            }
            Spacer(Modifier.height(bottomDp.dp))
            Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun HandModeBox(mode: HandMode, widthPercent: Int, content: @Composable () -> Unit) {
    when (mode) {
        HandMode.LEFT, HandMode.RIGHT -> Box(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(widthPercent / 100f)
                    .align(if (mode == HandMode.LEFT) Alignment.CenterStart else Alignment.CenterEnd),
            ) { content() }
        }
        // En flotante el ancho lo da la tarjeta.
        HandMode.FULL, HandMode.FLOATING -> content()
    }
}

@Composable
private fun Body(
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: androidx.compose.ui.unit.Dp,
) {
    val placeholderHeight = keyHeight * PLACEHOLDER_ROWS
    Column(Modifier.fillMaxWidth()) {
        when (val panel = state.panel) {
            UiState.Loading -> PanelMessage(height = placeholderHeight) {
                CircularProgressIndicator(color = LocalKeyboardPalette.current.accentKey, modifier = Modifier.size(28.dp))
            }

            UiState.Empty -> PanelMessage(height = placeholderHeight) {
                MessageContent(
                    icon = { Icon(Icons.Outlined.HourglassEmpty, null, tint = LocalKeyboardPalette.current.hint) },
                    title = "${state.engine.tab.defaultLabel} · sin contenido",
                    body = "No hay nada que mostrar en esta pestaña.",
                    actionLabel = "Volver a letras",
                    onAction = { actions.onAction(KeyAction.TAB_LETTERS) },
                )
            }

            is UiState.Error -> PanelMessage(height = placeholderHeight) {
                MessageContent(
                    icon = { Icon(Icons.Outlined.ErrorOutline, null, tint = LocalKeyboardPalette.current.accentKey) },
                    title = "No se pudo cargar esta pestaña",
                    body = panel.error.message,
                    actionLabel = "Reintentar",
                    onAction = actions::onRetryPanel,
                )
            }

            is UiState.Success -> when (val content = panel.data) {
                is PanelContent.Keys -> {
                    val problem: AppError? = content.loaded.problem
                    if (problem != null) FallbackBanner(problem)
                    if (content.tab == KeyboardTab.SYMBOLS) {
                        SymbolSectionChips(content.symbolSection ?: SymbolSection.PUNCTUATION, actions::onSymbolSection)
                    }
                    if (content.tab == KeyboardTab.POLYGLOT) {
                        ScriptChips(
                            scripts = state.settings.polyglotScripts,
                            selected = state.engine.polyglotScript,
                            onSelect = actions::onPolyglotScript,
                        )
                    }
                    if (state.diacriticStrip.isNotEmpty()) {
                        DiacriticStrip(
                            marks = state.diacriticStrip,
                            pending = state.engine.pendingMarks,
                            mode = state.settings.diacriticMode,
                            actions = actions,
                            feedback = feedback,
                            settings = state.settings,
                        )
                    }
                    KeyGrid(content, state, actions, popups, feedback, keyHeight)
                }
                is PanelContent.Diacritics -> DiacriticsPanel(content, state, actions, popups, feedback, keyHeight)
                is PanelContent.Emoji -> EmojiPanel(content, state, actions, popups, feedback, keyHeight)
                is PanelContent.EmojiSearch -> EmojiSearchPanel(content, state, actions, popups, feedback, keyHeight) { keys ->
                    KeyGrid(keys, state, actions, popups, feedback, keyHeight)
                }
                is PanelContent.Clipboard -> ClipboardPanel(content, state, actions, popups, feedback, keyHeight)
            }
        }
    }
}

@Composable
private fun KeyGrid(
    content: PanelContent.Keys,
    state: ImeUiState,
    actions: KeyboardActions,
    popups: PopupController,
    feedback: KeyFeedback,
    keyHeight: androidx.compose.ui.unit.Dp,
) {
    val settings = state.settings
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val split = landscape && settings.splitInLandscape && settings.handMode != HandMode.FLOATING
    val rows = remember(content, settings.showNumberRow, split) {
        val composed = SystemRows.compose(content.loaded.layout, content.tab, settings.showNumberRow)
        if (split) SystemRows.split(composed) else composed
    }
    val context = KeyContext(
        shift = state.engine.shift,
        script = content.script,
        settings = settings,
        theme = state.theme,
        enterAction = state.engine.editor.enterAction,
        spaceLabel = content.script?.nativeName ?: content.loaded.layout.name,
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().height(keyHeight * row.height)) {
                row.keys.forEach { spec ->
                    KeyView(
                        spec = spec,
                        context = context,
                        popups = popups,
                        actions = actions,
                        feedback = feedback,
                        modifier = Modifier.weight(spec.width).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SymbolSectionChips(selected: SymbolSection, onSelect: (SymbolSection) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().height(34.dp),
        contentPadding = PaddingValues(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(SymbolSection.entries, key = { it.name }) { section ->
            Chip(
                text = section.defaultLabel,
                selected = section == selected,
                description = when (section) {
                    SymbolSection.PUNCTUATION -> "Puntuación"
                    SymbolSection.UNITS -> "Unidades"
                    SymbolSection.MATH -> "Matemáticas"
                    SymbolSection.CURRENCY -> "Monedas"
                    SymbolSection.ORDINALS -> "Ordenantes textuales"
                },
                onClick = { onSelect(section) },
                fontSize = 15,
            )
        }
    }
}

@Composable
private fun TabBar(
    tabs: List<KeyboardTab>,
    selected: KeyboardTab,
    onSelect: (KeyboardTab) -> Unit,
    onSettings: () -> Unit,
    onHide: () -> Unit,
) {
    val palette = LocalKeyboardPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().height(TAB_BAR_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(tabs, key = { it.name }) { tab ->
                val isSelected = tab == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (isSelected) palette.tabSelected.copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.Transparent)
                        .semantics {
                            this.selected = isSelected
                            role = Role.Tab
                            contentDescription = tab.name.lowercase()
                        }
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = tab.defaultLabel,
                        color = if (isSelected) palette.tabSelected else palette.functionLabel,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
        BarIcon(onSettings, "Ajustes") { Icon(Icons.Filled.Settings, null, tint = palette.functionLabel) }
        BarIcon(onHide, "Ocultar teclado") { Icon(Icons.Filled.KeyboardHide, null, tint = palette.functionLabel) }
    }
}

@Composable
private fun BarIcon(onClick: () -> Unit, description: String, icon: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(TAB_BAR_HEIGHT)
            .clip(RoundedCornerShape(50))
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(onClick = onClick),
    ) { icon() }
}

@Composable
private fun PanelMessage(height: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().height(height).padding(16.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun MessageContent(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val palette = LocalKeyboardPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        icon()
        Text(title, color = palette.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(body, color = palette.hint, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 3)
        TextButton(onClick = onAction, colors = ButtonDefaults.textButtonColors(contentColor = palette.accentKey)) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun FallbackBanner(problem: AppError) {
    val palette = LocalKeyboardPalette.current
    Text(
        text = "⚠ Distribución de respaldo · ${problem.message}",
        color = palette.hint,
        fontSize = 11.sp,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

/** Vista previa de la tecla y rejilla de variantes, por encima de todo. */
@Composable
private fun OverlayLayer(popups: PopupController, palette: KeyboardPalette, state: ImeUiState) {
    val density = LocalDensity.current
    val shape = RoundedCornerShape(10.dp)
    val font = LocalKeyFontFamily.current

    popups.preview?.let { preview ->
        val anchor = preview.anchor
        if (anchor.width > 0f) {
            val width = anchor.width * 1.1f
            val height = anchor.height * 1.15f
            val left = (anchor.center.x - width / 2f).coerceIn(0f, (popups.containerWidth - width).coerceAtLeast(0f))
            val top = (anchor.top - height).coerceAtLeast(0f)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .size(with(density) { width.toDp() }, with(density) { height.toDp() })
                    .shadow(4.dp, shape)
                    .clip(shape)
                    .background(palette.popupBackground),
            ) {
                Text(preview.text, color = palette.popupLabel, fontSize = 26.sp, fontFamily = font)
            }
        }
    }

    popups.popup?.let { popup ->
        val frame = popup.frame
        Column(
            modifier = Modifier
                .offset { IntOffset(frame.left.roundToInt(), frame.top.roundToInt()) }
                .size(with(density) { frame.width.toDp() }, with(density) { frame.height.toDp() })
                .shadow(6.dp, shape)
                .clip(shape)
                .background(palette.popupBackground),
        ) {
            popup.variants.chunked(popup.columns).forEachIndexed { rowIndex, rowVariants ->
                Row(Modifier.height(with(density) { popup.cellHeight.toDp() })) {
                    rowVariants.forEachIndexed { columnIndex, variant ->
                        val index = rowIndex * popup.columns + columnIndex
                        val isSelected = index == popup.selected
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(with(density) { popup.cellWidth.toDp() })
                                .fillMaxHeight()
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) palette.accentKey else palette.popupBackground),
                        ) {
                            Text(
                                text = variant,
                                color = if (isSelected) palette.accentLabel else palette.popupLabel,
                                fontFamily = font,
                                fontSize = 20.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
