package com.polyznasilovante.ime.service

import com.polyznasilovante.core.data.repository.AppMemoryRepository
import com.polyznasilovante.core.data.repository.ClipboardRepository
import com.polyznasilovante.core.model.content.ClipItem
import com.polyznasilovante.core.model.tab.SymbolSection
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.data.repository.MacroRepository
import com.polyznasilovante.core.data.repository.RecentsRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.core.layouts.LayoutLoader
import com.polyznasilovante.core.layouts.LoadedLayout
import com.polyznasilovante.core.model.content.AppTabMemory
import com.polyznasilovante.core.model.content.RecentItem
import com.polyznasilovante.core.model.content.RecentPanel
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.DiacriticMode
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.ime.engine.EditorContext
import com.polyznasilovante.ime.engine.FieldKind
import com.polyznasilovante.ime.engine.TextSink
import com.polyznasilovante.ime.keys.SystemRows
import com.polyznasilovante.ime.ui.PanelContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardControllerTest {

    private class Settings : SettingsRepository {
        val state = MutableStateFlow(KeyboardSettings())
        override val settings: Flow<KeyboardSettings> = state
        override suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings): Outcome<KeyboardSettings> {
            state.value = transform(state.value); return Outcome.Success(state.value)
        }
        override suspend fun reset() = update { KeyboardSettings() }
    }

    private class Themes : ThemeRepository {
        override val themes: Flow<List<KeyboardTheme>> = flowOf(BuiltInThemes.all)
        override val activeTheme: Flow<KeyboardTheme> = flowOf(BuiltInThemes.Midnight)
        override suspend fun select(id: String) = Outcome.Success(Unit)
        override suspend fun save(theme: KeyboardTheme) = Outcome.Success(theme)
        override suspend fun delete(id: String) = Outcome.Success(Unit)
        override suspend fun exportJson(id: String) = Outcome.Success("{}")
        override suspend fun importJson(json: String): Outcome<KeyboardTheme> = Outcome.Failure(AppError.Io("no"))
    }

    private class Layouts : LayoutRepository {
        private val loader = LayoutLoader()
        override fun observe(id: String): Flow<LoadedLayout> = flowOf(loader.loadOrFallback(id))
        override suspend fun bundled(id: String) = loader.loadOrFallback(id)
        override val customizedIds: Flow<Set<String>> = flowOf(emptySet())
        override suspend fun saveUserLayout(layout: KeyboardLayout) = Outcome.Success(layout)
        override suspend fun resetUserLayout(id: String) = Outcome.Success(Unit)
    }

    private class Macros : MacroRepository {
        override val macros: Flow<List<TextMacro>> = flowOf(listOf(TextMacro(";a", "ɑ")))
        override suspend fun save(macro: TextMacro) = Outcome.Success(macro)
        override suspend fun delete(trigger: String) = Outcome.Success(Unit)
    }

    private class Memory : AppMemoryRepository {
        val stored = mutableMapOf<String, KeyboardTab>()
        var recalls = 0
        override val enabled: Flow<Boolean> = flowOf(true)
        override val entries: Flow<List<AppTabMemory>> = flowOf(emptyList())
        override suspend fun remember(packageName: String?, tab: KeyboardTab): Outcome<Unit> {
            if (packageName != null) stored[packageName] = tab
            return Outcome.Success(Unit)
        }
        override suspend fun recall(packageName: String?): KeyboardTab? { recalls++; return packageName?.let { stored[it] } }
        override suspend fun setEnabled(enabled: Boolean) = Outcome.Success(Unit)
        override suspend fun forget(packageName: String) = Outcome.Success(Unit)
        override suspend fun clearAll() = Outcome.Success(Unit)
    }

    private class Recents : RecentsRepository {
        val items = MutableStateFlow<List<RecentItem>>(emptyList())
        override fun observe(panel: RecentPanel): Flow<List<RecentItem>> = items
        override suspend fun record(panel: RecentPanel, value: String): Outcome<Unit> {
            items.value = listOf(RecentItem(panel, value, 0L)) + items.value.filterNot { it.value == value }
            return Outcome.Success(Unit)
        }
        override suspend fun remove(panel: RecentPanel, value: String) = Outcome.Success(Unit)
        override suspend fun clear(panel: RecentPanel) = Outcome.Success(Unit)
    }

    private class Clips : ClipboardRepository {
        val state = MutableStateFlow<List<ClipItem>>(emptyList())
        override val items: Flow<List<ClipItem>> = state
        override suspend fun add(text: String?, isSensitive: Boolean): Outcome<Boolean> {
            if (text.isNullOrBlank() || isSensitive) return Outcome.Success(false)
            state.value = listOf(ClipItem(state.value.size + 1L, text, 0L)) + state.value
            return Outcome.Success(true)
        }
        override suspend fun setPinned(id: Long, pinned: Boolean): Outcome<Unit> {
            state.value = state.value.map { if (it.id == id) it.copy(pinned = pinned) else it }
            return Outcome.Success(Unit)
        }
        override suspend fun delete(id: Long): Outcome<Unit> { state.value = state.value.filterNot { it.id == id }; return Outcome.Success(Unit) }
        override suspend fun clearUnpinned(): Outcome<Unit> { state.value = state.value.filter { it.pinned }; return Outcome.Success(Unit) }
        override suspend fun clearAll(): Outcome<Unit> { state.value = emptyList(); return Outcome.Success(Unit) }
    }

    private class Sink : TextSink {
        val text = StringBuilder()
        override fun commitText(text: String) { this.text.append(text) }
        override fun deleteBefore(chars: Int) { text.setLength((text.length - chars).coerceAtLeast(0)) }
        override fun textBefore(maxChars: Int) = text.takeLast(maxChars).toString()
        override fun hasSelection() = false
        override fun sendBackspaceKey() {}
        override fun sendEnterKey() {}
        override fun moveCursor(steps: Int) {}
        override fun performEditorAction(actionId: Int) {}
        override fun capsModeAtCursor() = false
    }

    private object Platform : PlatformActions {
        override fun switchToNextIme() {}
        override fun showImePicker() {}
        override fun hideKeyboard() {}
        override fun openSettings() {}
        var regionChanges = 0
        override fun onTouchRegionChanged() { regionChanges++ }
    }

    private val settings = Settings()
    private val recentsRepo = Recents()
    private val clips = Clips()

    private fun withController(block: (KeyboardController, Memory, Sink) -> Unit) {
        val scope = CoroutineScope(Dispatchers.Unconfined + Job())
        val memory = Memory()
        val sink = Sink()
        val controller = KeyboardController(
            scope, sink, Platform, settings, Themes(), Layouts(), Macros(), memory, recentsRepo, clips,
            clock = { 0L }, background = Dispatchers.Unconfined,
        )
        try {
            block(controller, memory, sink)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun latinTabShowsKeysAndUsesActiveTheme() = withController { controller, _, _ ->
        controller.startInput(EditorContext(packageName = "a.b"))
        val state = controller.uiState.value
        assertEquals(BuiltInThemes.Midnight, state.theme)
        val keys = (state.panel as UiState.Success).data as PanelContent.Keys
        assertEquals("latin", keys.loaded.layout.id)
        assertTrue(!keys.loaded.isFallback)
        // 3 filas de la distribución + fila del sistema.
        assertEquals(4, SystemRows.compose(keys.loaded.layout, keys.tab, showNumberRow = false).size)
        assertEquals(5, SystemRows.compose(keys.loaded.layout, keys.tab, showNumberRow = true).size)
    }

    @Test
    fun everyTabHasContentAndMissingLayoutsFallBack() = withController { controller, _, _ ->
        controller.startInput(EditorContext.Default)
        for (tab in KeyboardTab.entries) {
            controller.onTabSelected(tab)
            assertTrue("$tab: ${controller.uiState.value.panel}", controller.uiState.value.panel is UiState.Success)
        }

        controller.onTabSelected(KeyboardTab.NUMBERS)
        val numbers = (controller.uiState.value.panel as UiState.Success).data as PanelContent.Keys
        assertEquals("numbers", numbers.loaded.layout.id)

        // Una distribución que no existe nunca deja el teclado en blanco.
        val missing = LayoutLoader().loadOrFallback("klingon")
        assertTrue(missing.isFallback && missing.problem is AppError.NotFound)
    }

    @Test
    fun perAppMemoryRestoresAndRecords() = withController { controller, memory, _ ->
        controller.startInput(EditorContext(packageName = "org.telegram"))
        controller.onTabSelected(KeyboardTab.CYRILLIC)
        assertEquals(KeyboardTab.CYRILLIC, memory.stored["org.telegram"])

        controller.onTabSelected(KeyboardTab.LATIN)
        memory.stored["org.telegram"] = KeyboardTab.GREEK
        controller.startInput(EditorContext(packageName = "org.telegram"))
        assertEquals(KeyboardTab.GREEK, controller.uiState.value.engine.tab)
    }

    @Test
    fun passwordFieldsNeitherReadNorWriteMemoryNorExpandMacros() = withController { controller, memory, sink ->
        controller.startInput(EditorContext(packageName = "bank", kind = FieldKind.PASSWORD))
        assertEquals(0, memory.recalls)
        controller.onTabSelected(KeyboardTab.GREEK)
        assertTrue(memory.stored.isEmpty())

        controller.onText(";a")
        controller.onAction(KeyAction.SPACE)
        assertEquals(";a ", sink.text.toString())
    }

    @Test
    fun polyglotPanelShowsChosenScriptWithHomologs() = withController { controller, _, _ ->
        controller.startInput(EditorContext.Default)
        controller.onTabSelected(KeyboardTab.POLYGLOT)
        controller.onPolyglotScript(Script.GREEK)
        val keys = (controller.uiState.value.panel as UiState.Success).data as PanelContent.Keys
        assertEquals("greek", keys.loaded.layout.id)
        assertEquals(Script.GREEK, keys.script)
        val alpha = keys.loaded.layout.rows.flatMap { it.keys }.filterIsInstance<CharKey>().first { it.text == "α" }
        assertEquals(listOf("a", "ɑ", "а", "ა"), alpha.popup.take(4))
        // ⊕ en la fila inferior.
        val bottom = SystemRows.compose(keys.loaded.layout, KeyboardTab.POLYGLOT, false).last()
        assertTrue(bottom.keys.any { (it as? com.polyznasilovante.core.model.layout.ActionKey)?.action == KeyAction.NEXT_SCRIPT })
    }

    @Test
    fun diacriticsPanelStripRecentsAndModeToggle() = withController { controller, _, sink ->
        controller.startInput(EditorContext.Default)
        assertTrue(controller.uiState.value.diacriticStrip.first() == "\u0301")

        controller.onText("n")
        controller.onDiacritic("\u0303")
        assertEquals("ñ", sink.text.toString())
        // El reciente pasa al principio de la barra.
        assertEquals("\u0303", controller.uiState.value.diacriticStrip.first())

        controller.onTabSelected(KeyboardTab.DIACRITICS)
        val panel = (controller.uiState.value.panel as UiState.Success).data as PanelContent.Diacritics
        assertTrue(panel.catalog.marks.size > 250)
        assertEquals(listOf("\u0303"), panel.recents)

        // El árabe tiene su propia barra (harakat, carón ٚ y circunflejo ٛ árabes); hebreo y hangul no tienen barra.
        controller.onTabSelected(KeyboardTab.ARABIC)
        val arabicStrip = controller.uiState.value.diacriticStrip
        assertTrue("\u065A" in arabicStrip && "\u065B" in arabicStrip && "\u064E" in arabicStrip)
        controller.onTabSelected(KeyboardTab.HEBREW)
        assertTrue(controller.uiState.value.diacriticStrip.isEmpty())

        controller.onAction(KeyAction.DEAD_KEY_TOGGLE)
        assertEquals(DiacriticMode.DEAD_KEY, settings.state.value.diacriticMode)
    }

    @Test
    fun symbolSectionsSwitchLayouts() = withController { controller, _, _ ->
        controller.startInput(EditorContext.Default)
        controller.onAction(KeyAction.TAB_SYMBOLS)
        for (section in SymbolSection.entries) {
            controller.onSymbolSection(section)
            val keys = (controller.uiState.value.panel as UiState.Success).data as PanelContent.Keys
            assertEquals(section.layoutId, keys.loaded.layout.id)
            assertEquals(section, keys.symbolSection)
            assertTrue(!keys.loaded.isFallback)
        }
    }

    @Test
    fun emojiPanelSearchAndRecents() = withController { controller, _, sink ->
        controller.startInput(EditorContext.Default)
        controller.onTabSelected(KeyboardTab.EMOJI)
        val emoji = (controller.uiState.value.panel as UiState.Success).data as PanelContent.Emoji
        assertEquals("18.0", emoji.emojiVersion)
        assertEquals(9, emoji.sections.size)

        controller.onEmojiSearch(true)
        "faro".forEach { controller.onText(it.toString()) }
        val search = (controller.uiState.value.panel as UiState.Success).data as PanelContent.EmojiSearch
        assertEquals("faro", search.query)
        assertEquals("🛙", search.results.first().value)
        assertEquals("emoji_search", search.keys.layout.id)
        assertEquals("", sink.text.toString())

        controller.onEmoji("🛙")
        assertEquals("🛙", sink.text.toString())
        controller.onAction(KeyAction.ENTER)
        val back = (controller.uiState.value.panel as UiState.Success).data as PanelContent.Emoji
        assertEquals(listOf("🛙"), back.recents)
    }

    @Test
    fun clipboardSkipsSensitiveAndPastesRaw() = withController { controller, _, sink ->
        controller.startInput(EditorContext.Default)
        controller.onPrimaryClipChanged("hola", markedSensitive = false)
        controller.onPrimaryClipChanged("secreto", markedSensitive = true)
        controller.startInput(EditorContext(kind = FieldKind.PASSWORD))
        controller.onPrimaryClipChanged("clave", markedSensitive = false)
        assertEquals(listOf("hola"), clips.state.value.map { it.text })

        controller.startInput(EditorContext.Default)
        controller.onTabSelected(KeyboardTab.CLIPBOARD)
        val panel = (controller.uiState.value.panel as UiState.Success).data as PanelContent.Clipboard
        assertEquals(1, panel.items.size)
        controller.onClipPaste(panel.items.first().text)
        assertEquals("hola", sink.text.toString())
        controller.onClipPin(1L, true)
        controller.onClipClearUnpinned()
        assertEquals(1, clips.state.value.size)
    }

    @Test
    fun floatingRegionAndPositionArePersisted() = withController { controller, _, _ ->
        controller.onFloatingBounds(com.polyznasilovante.ime.ui.FloatingRegion(10, 20, 300, 400))
        controller.onFloatingBounds(com.polyznasilovante.ime.ui.FloatingRegion(10, 20, 300, 400))
        assertEquals(1, Platform.regionChanges)
        controller.onFloatingMoved(0.2f, 150)
        assertEquals(0.2f, settings.state.value.floatingOffsetX)
        assertEquals(150, settings.state.value.floatingBottomDp)
        controller.onFloatingBounds(null)
        assertEquals(null, controller.floatingRegion)
    }
}
