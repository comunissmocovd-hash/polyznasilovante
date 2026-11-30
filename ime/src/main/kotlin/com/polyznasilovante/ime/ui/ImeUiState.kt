package com.polyznasilovante.ime.ui

import com.polyznasilovante.core.layouts.LoadedLayout
import com.polyznasilovante.core.model.content.ClipItem
import com.polyznasilovante.core.model.emoji.EmojiCategory
import com.polyznasilovante.core.model.emoji.EmojiEntry
import com.polyznasilovante.core.model.emoji.SkinTone
import com.polyznasilovante.core.model.tab.SymbolSection
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.core.unicode.CombiningCatalogData
import com.polyznasilovante.ime.engine.EngineState

/** Contenido del cuerpo del teclado bajo la barra de pestañas. */
sealed interface PanelContent {
    /** Cuadrícula de teclas (letras o números). */
    data class Keys(
        val loaded: LoadedLayout,
        val tab: KeyboardTab,
        val script: Script?,
        /** Subpestaña activa si es el panel de símbolos. */
        val symbolSection: SymbolSection? = null,
    ) : PanelContent

    /** Panel completo de diacríticos, por secciones, con los recientes primero. */
    data class Diacritics(val catalog: CombiningCatalogData, val recents: List<String>) : PanelContent

    data class EmojiSection(val category: EmojiCategory, val entries: List<EmojiEntry>)

    /** Panel de emoji por categorías, con recientes (tal como se escribieron, con su tono). */
    data class Emoji(
        val sections: List<EmojiSection>,
        val recents: List<String>,
        val tone: SkinTone,
        val emojiVersion: String,
    ) : PanelContent

    /** Búsqueda de emoji: lo que se teclea va a [query]; [keys] es el teclado latino de búsqueda. */
    data class EmojiSearch(
        val query: String,
        val results: List<EmojiEntry>,
        val keys: LoadedLayout,
        val tone: SkinTone,
    ) : PanelContent

    data class Clipboard(val items: List<ClipItem>, val historyEnabled: Boolean) : PanelContent
}

/** Todo lo que necesita la UI para pintarse, en un único objeto inmutable. */
data class ImeUiState(
    val settings: KeyboardSettings = KeyboardSettings(),
    val theme: KeyboardTheme = BuiltInThemes.Dynamic,
    val engine: EngineState = EngineState(),
    /** Loading mientras se lee la distribución; Empty si la pestaña aún no tiene contenido. */
    val panel: UiState<PanelContent> = UiState.Loading,
    /** Barra rápida de diacríticos (vacía si la pestaña no los admite o está desactivada). */
    val diacriticStrip: List<String> = emptyList(),
)

/** Rectángulo del teclado flotante en coordenadas de la ventana del teclado (píxeles). */
data class FloatingRegion(val left: Int, val top: Int, val right: Int, val bottom: Int)

/** Eventos de la UI hacia el controlador. */
interface KeyboardActions {
    fun onText(text: String)
    fun onAction(action: KeyAction)
    fun onTabSelected(tab: KeyboardTab)
    fun onCursorSteps(steps: Int)
    fun onSpaceLongPress()
    fun onDeleteWord()
    fun onRetryPanel()
    fun onDiacritic(mark: String)
    fun onPolyglotScript(script: Script)
    fun onSymbolSection(section: SymbolSection)
    fun onEmoji(emoji: String)
    fun onEmojiSearch(active: Boolean)
    fun onClipPaste(text: String)
    fun onClipPin(id: Long, pinned: Boolean)
    fun onClipDelete(id: Long)
    fun onClipClearUnpinned()

    /** El usuario soltó el teclado flotante en una nueva posición. */
    fun onFloatingMoved(offsetX: Float, bottomDp: Int)

    /** Zona táctil del teclado flotante; `null` cuando no está flotando. */
    fun onFloatingBounds(region: FloatingRegion?)
}
