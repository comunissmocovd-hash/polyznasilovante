package com.polyznasilovante.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.polyznasilovante.core.layouts.LoadedLayout
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.tab.SymbolSection
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.ime.engine.EngineState
import com.polyznasilovante.ime.ui.FloatingRegion
import com.polyznasilovante.ime.ui.ImeUiState
import com.polyznasilovante.ime.ui.KeyboardActions
import com.polyznasilovante.ime.ui.KeyboardRoot
import com.polyznasilovante.ime.ui.PanelContent

/** Acciones vacías: en la vista previa las teclas responden visualmente pero no escriben. */
private object PreviewActions : KeyboardActions {
    override fun onText(text: String) = Unit
    override fun onAction(action: KeyAction) = Unit
    override fun onTabSelected(tab: KeyboardTab) = Unit
    override fun onCursorSteps(steps: Int) = Unit
    override fun onSpaceLongPress() = Unit
    override fun onDeleteWord() = Unit
    override fun onRetryPanel() = Unit
    override fun onDiacritic(mark: String) = Unit
    override fun onPolyglotScript(script: Script) = Unit
    override fun onSymbolSection(section: SymbolSection) = Unit
    override fun onEmoji(emoji: String) = Unit
    override fun onEmojiSearch(active: Boolean) = Unit
    override fun onClipPaste(text: String) = Unit
    override fun onClipPin(id: Long, pinned: Boolean) = Unit
    override fun onClipDelete(id: Long) = Unit
    override fun onClipClearUnpinned() = Unit
    override fun onFloatingMoved(offsetX: Float, bottomDp: Int) = Unit
    override fun onFloatingBounds(region: FloatingRegion?) = Unit
}

/** El teclado real (mismo código que el IME) pintado con los ajustes y el tema indicados. */
@Composable
fun KeyboardPreview(
    settings: KeyboardSettings,
    theme: KeyboardTheme,
    layout: LoadedLayout,
    modifier: Modifier = Modifier,
) {
    val state = remember(settings, theme, layout) {
        ImeUiState(
            settings = settings,
            theme = theme,
            engine = EngineState(tab = KeyboardTab.LATIN, lettersTab = KeyboardTab.LATIN),
            panel = UiState.Success(PanelContent.Keys(layout, KeyboardTab.LATIN, Script.LATIN)),
            diacriticStrip = emptyList(),
        )
    }
    Box(modifier.fillMaxWidth().clipToBounds()) {
        KeyboardRoot(state = state, actions = PreviewActions)
    }
}
