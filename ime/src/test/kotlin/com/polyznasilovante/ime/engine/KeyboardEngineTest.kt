package com.polyznasilovante.ime.engine

import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.layout.ShiftState
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.DiacriticMode
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.tab.KeyboardTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Campo de texto en memoria con el cursor siempre al final. */
private class FakeSink : TextSink {
    val text = StringBuilder()
    var selection = false
    var backspaceKeys = 0
    var enterKeys = 0
    var editorActions = mutableListOf<Int>()
    var cursorMoves = 0
    /** Simula TYPE_TEXT_FLAG_CAP_SENTENCES. */
    var capSentences = true

    override fun commitText(text: String) {
        if (selection) selection = false
        this.text.append(text)
    }
    override fun deleteBefore(chars: Int) { text.setLength((text.length - chars).coerceAtLeast(0)) }
    override fun textBefore(maxChars: Int): String = text.takeLast(maxChars).toString()
    override fun hasSelection() = selection
    override fun sendBackspaceKey() { backspaceKeys++ }
    override fun sendEnterKey() { enterKeys++; text.append('\n') }
    override fun moveCursor(steps: Int) { cursorMoves += steps }
    override fun performEditorAction(actionId: Int) { editorActions += actionId }
    override fun capsModeAtCursor(): Boolean {
        if (!capSentences) return false
        val t = text.toString().trimEnd(' ')
        return t.isEmpty() || t.endsWith('.') || t.endsWith('!') || t.endsWith('?') || t.endsWith('\n')
    }
}

private class FakeHost : ImeHost {
    val remembered = mutableListOf<KeyboardTab>()
    var switched = 0
    var picker = 0
    override fun switchToNextIme() { switched++ }
    override fun showImePicker() { picker++ }
    override fun hideKeyboard() {}
    override fun openSettings() {}
    override fun onLettersTabSelected(tab: KeyboardTab) { remembered += tab }
    var modeToggles = 0
    val usedMarks = mutableListOf<String>()
    override fun toggleDiacriticMode() { modeToggles++ }
    override fun onDiacriticUsed(mark: String) { usedMarks += mark }
    val usedEmoji = mutableListOf<String>()
    override fun onEmojiUsed(emoji: String) { usedEmoji += emoji }
}

class KeyboardEngineTest {

    private var now = 10_000L
    private val sink = FakeSink()
    private val host = FakeHost()
    private val engine = KeyboardEngine(sink, host) { now }.apply { startInput(EditorContext.Default, null) }

    private fun type(s: String) = s.forEach { engine.onText(it.toString()) }

    @Test
    fun autoCapitalizesStartOfSentenceOnly() {
        assertEquals(ShiftState.ONCE, engine.state.value.shift)
        type("h")
        assertEquals(ShiftState.OFF, engine.state.value.shift)
        type("ola.")
        engine.onAction(KeyAction.SPACE)
        assertEquals(ShiftState.ONCE, engine.state.value.shift)
    }

    @Test
    fun noAutoCapsWhenFieldDoesNotAskOrSettingOff() {
        sink.capSentences = false
        engine.startInput(EditorContext.Default, null)
        assertEquals(ShiftState.OFF, engine.state.value.shift)

        sink.capSentences = true
        engine.updateSettings(KeyboardSettings(autoCapitalize = false))
        engine.startInput(EditorContext.Default, null)
        assertEquals(ShiftState.OFF, engine.state.value.shift)
    }

    @Test
    fun doubleTapShiftLocks() {
        type("a")
        engine.onAction(KeyAction.SHIFT)
        now += 100
        engine.onAction(KeyAction.SHIFT)
        assertEquals(ShiftState.LOCKED, engine.state.value.shift)
        type("ab")
        assertEquals(ShiftState.LOCKED, engine.state.value.shift)
        engine.onAction(KeyAction.SHIFT)
        assertEquals(ShiftState.OFF, engine.state.value.shift)
    }

    @Test
    fun slowSecondShiftTapTurnsOff() {
        type("a")
        engine.onAction(KeyAction.SHIFT)
        now += 2_000
        engine.onAction(KeyAction.SHIFT)
        assertEquals(ShiftState.OFF, engine.state.value.shift)
    }

    @Test
    fun backspaceRemovesMarksOneByOneButEmojiWhole() {
        sink.text.append("kẹ́") // e + acento agudo + punto inferior
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("ké", sink.text.toString())
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("ke", sink.text.toString())

        sink.text.setLength(0)
        sink.text.append("a👩‍💻")
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("a", sink.text.toString())

        sink.text.setLength(0)
        sink.text.append("x👋🏽")
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("x", sink.text.toString())

        sink.text.setLength(0)
        sink.text.append("가") // ᄀ + ᅡ (jamo): se borran de uno en uno
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("ᄀ", sink.text.toString())
    }

    @Test
    fun backspaceOnEmptyFieldSendsKeyEventAndSelectionIsReplaced() {
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals(1, sink.backspaceKeys)
        sink.text.append("abc")
        sink.selection = true
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("abc", sink.text.toString()) // el falso solo limpia la selección
        assertEquals(1, sink.backspaceKeys)
    }

    @Test
    fun deleteWordSwipe() {
        sink.text.append("hola mundo  ")
        engine.onDeleteWord()
        assertEquals("hola ", sink.text.toString())
    }

    @Test
    fun doubleSpaceInsertsPeriodOnce() {
        type("hola")
        engine.onAction(KeyAction.SPACE)
        now += 200
        engine.onAction(KeyAction.SPACE)
        assertEquals("hola. ", sink.text.toString())
        now += 200
        engine.onAction(KeyAction.SPACE)
        assertEquals("hola.  ", sink.text.toString())
    }

    @Test
    fun doubleSpaceNotInPasswordOrWhenSlow() {
        engine.startInput(EditorContext(kind = FieldKind.EMAIL), null)
        type("a")
        engine.onAction(KeyAction.SPACE)
        now += 100
        engine.onAction(KeyAction.SPACE)
        assertEquals("a  ", sink.text.toString())

        sink.text.setLength(0)
        engine.startInput(EditorContext.Default, null)
        type("b")
        engine.onAction(KeyAction.SPACE)
        now += 5_000
        engine.onAction(KeyAction.SPACE)
        assertEquals("b  ", sink.text.toString())
    }

    @Test
    fun macrosExpandOnSpaceExceptInSensitiveFields() {
        engine.updateMacros(listOf(TextMacro(";sh", "ʃ")))
        type("ve;sh")
        engine.onAction(KeyAction.SPACE)
        // ";sh" no es una palabra aparte: no se expande.
        assertEquals("ve;sh ", sink.text.toString())

        type(";sh")
        engine.onAction(KeyAction.SPACE)
        assertEquals("ve;sh ʃ ", sink.text.toString())

        sink.text.setLength(0)
        engine.startInput(EditorContext(kind = FieldKind.PASSWORD), null)
        type(";sh")
        engine.onAction(KeyAction.SPACE)
        assertEquals(";sh ", sink.text.toString())
    }

    @Test
    fun enterUsesEditorActionOrNewline() {
        engine.onAction(KeyAction.ENTER)
        assertEquals(1, sink.enterKeys)
        engine.startInput(EditorContext(enterAction = EnterAction.SEARCH, actionId = 3), null)
        engine.onAction(KeyAction.ENTER)
        assertEquals(listOf(3), sink.editorActions)
    }

    @Test
    fun tabsLettersMemoryAndNumberFields() {
        engine.selectTab(KeyboardTab.GREEK)
        engine.onAction(KeyAction.TAB_NUMBERS)
        assertEquals(KeyboardTab.NUMBERS, engine.state.value.tab)
        engine.onAction(KeyAction.TAB_LETTERS)
        assertEquals(KeyboardTab.GREEK, engine.state.value.tab)
        assertEquals(listOf(KeyboardTab.GREEK, KeyboardTab.GREEK), host.remembered)

        engine.startInput(EditorContext(kind = FieldKind.PHONE), KeyboardTab.CYRILLIC)
        assertEquals(KeyboardTab.NUMBERS, engine.state.value.tab)
        assertEquals(KeyboardTab.CYRILLIC, engine.state.value.lettersTab)

        engine.startInput(EditorContext.Default, KeyboardTab.CYRILLIC)
        assertEquals(KeyboardTab.CYRILLIC, engine.state.value.tab)
    }

    @Test
    fun hiddenTabsAreNeverRestored() {
        engine.updateSettings(KeyboardSettings(hiddenTabs = setOf(KeyboardTab.CYRILLIC)).sanitized())
        engine.startInput(EditorContext.Default, KeyboardTab.CYRILLIC)
        assertTrue(engine.state.value.tab != KeyboardTab.CYRILLIC)

        engine.selectTab(KeyboardTab.GREEK)
        engine.updateSettings(KeyboardSettings(hiddenTabs = setOf(KeyboardTab.GREEK)).sanitized())
        assertTrue(engine.state.value.tab != KeyboardTab.GREEK)
    }

    @Test
    fun spaceGesturesRespectSettings() {
        engine.onCursorSteps(-3)
        assertEquals(-3, sink.cursorMoves)
        engine.updateSettings(KeyboardSettings(spaceSwipeMovesCursor = false))
        engine.onCursorSteps(5)
        assertEquals(-3, sink.cursorMoves)
        engine.onSpaceLongPress()
        assertEquals(1, host.picker)
    }

    @Test
    fun hangulTabComposesAndDeletesByJamo() {
        engine.selectTab(KeyboardTab.HANGUL)
        listOf("\u1112", "\u1161", "\u1102", "\u1100", "\u1173", "\u1105").forEach(engine::onText)
        assertEquals("한글", sink.text.toString())
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("한그", sink.text.toString())

        // Con la composición apagada quedan jamo conjuntivos del bloque Hangul Jamo.
        sink.text.setLength(0)
        engine.updateSettings(KeyboardSettings(composeHangulSyllables = false))
        listOf("\u1112", "\u1161", "\u1102").forEach(engine::onText)
        assertEquals("\u1112\u1161\u11AB", sink.text.toString())

        // Fuera de la pestaña hangul, los jamo se escriben tal cual.
        sink.text.setLength(0)
        engine.selectTab(KeyboardTab.LATIN)
        listOf("\u1112", "\u1161").forEach(engine::onText)
        assertEquals("\u1112\u1161", sink.text.toString())
    }

    @Test
    fun diacriticAfterLetterComposesAndBackspaceUndoesIt() {
        type("cafe")
        engine.onDiacritic("\u0301")
        assertEquals("café", sink.text.toString())
        assertEquals(listOf("\u0301"), host.usedMarks)
        engine.onDiacritic("\u0323")
        assertEquals("caf\u1EB9\u0301", sink.text.toString())
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("caf\u1EB9", sink.text.toString())
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("cafe", sink.text.toString())
        // Ya no quedan marcas: ⌫ normal.
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("caf", sink.text.toString())
    }

    @Test
    fun diacriticWithoutNfcKeepsCombiningSequence() {
        engine.updateSettings(KeyboardSettings(normalizeToNfc = false))
        type("e")
        engine.onDiacritic("\u0301")
        assertEquals("e\u0301", sink.text.toString())
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("e", sink.text.toString())
    }

    @Test
    fun deadKeysWaitForTheNextLetter() {
        engine.updateSettings(KeyboardSettings(diacriticMode = DiacriticMode.DEAD_KEY))
        engine.onDiacritic("\u0308")
        engine.onDiacritic("\u0301")
        assertEquals(listOf("\u0308", "\u0301"), engine.state.value.pendingMarks)
        assertEquals("", sink.text.toString())
        type("u")
        assertEquals("ǘ", sink.text.toString())
        assertTrue(engine.state.value.pendingMarks.isEmpty())

        // Tocar la misma marca dos veces la quita; ⌫ cancela sin borrar texto.
        engine.onDiacritic("\u0303")
        engine.onDiacritic("\u0303")
        assertTrue(engine.state.value.pendingMarks.isEmpty())
        engine.onDiacritic("\u0303")
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("ǘ", sink.text.toString())

        // Tecla muerta + espacio = acento suelto.
        engine.onDiacritic("\u0301")
        engine.onAction(KeyAction.SPACE)
        assertEquals("ǘ´", sink.text.toString())
    }

    @Test
    fun deadKeyToggleClearsPendingAndAsksHost() {
        engine.updateSettings(KeyboardSettings(diacriticMode = DiacriticMode.DEAD_KEY))
        engine.onDiacritic("\u0301")
        engine.onAction(KeyAction.DEAD_KEY_TOGGLE)
        assertTrue(engine.state.value.pendingMarks.isEmpty())
        assertEquals(1, host.modeToggles)
    }

    @Test
    fun polyglotCyclesScriptsAndUsesTheirCase() {
        engine.selectTab(KeyboardTab.POLYGLOT)
        assertEquals(Script.LATIN, engine.state.value.effectiveScript)
        engine.onAction(KeyAction.NEXT_SCRIPT)
        assertEquals(Script.IPA, engine.state.value.effectiveScript)
        // El AFI no tiene mayúsculas: no hay Mayús automática.
        assertEquals(ShiftState.OFF, engine.state.value.shift)
        engine.selectPolyglotScript(Script.GEORGIAN)
        assertEquals(ShiftState.ONCE, engine.state.value.shift) // campo vacío, mtavruli disponible
        engine.onAction(KeyAction.NEXT_SCRIPT)
        assertEquals(Script.LATIN, engine.state.value.polyglotScript)

        // Si el alfabeto se quita de los ajustes, se vuelve al primero disponible.
        engine.selectPolyglotScript(Script.GREEK)
        engine.updateSettings(KeyboardSettings(polyglotScripts = listOf(Script.CYRILLIC, Script.LATIN)))
        assertEquals(Script.CYRILLIC, engine.state.value.polyglotScript)
        engine.selectPolyglotScript(Script.GREEK) // ya no está: se ignora
        assertEquals(Script.CYRILLIC, engine.state.value.polyglotScript)
    }

    @Test
    fun emojiSearchTypesIntoTheQueryNotTheField() {
        type("hola")
        engine.startEmojiSearch()
        assertEquals(KeyboardTab.EMOJI, engine.state.value.tab)
        type("faro")
        engine.onAction(KeyAction.SPACE)
        type("x")
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("faro ", engine.state.value.emojiSearch)
        assertEquals("hola", sink.text.toString())

        // Elegir un resultado escribe en el campo y sigue buscando.
        engine.onEmoji("🛙")
        assertEquals("hola🛙", sink.text.toString())
        assertEquals(listOf("🛙"), host.usedEmoji)
        assertTrue(engine.state.value.isSearchingEmoji)

        // Intro termina la búsqueda; ⌫ vuelve a borrar en el campo.
        engine.onAction(KeyAction.ENTER)
        assertEquals(null, engine.state.value.emojiSearch)
        engine.onAction(KeyAction.BACKSPACE)
        assertEquals("hola", sink.text.toString())
    }

    @Test
    fun changingTabEndsEmojiSearchAndPasteIsRaw() {
        engine.startEmojiSearch()
        engine.onAction(KeyAction.TAB_EMOJI)
        assertEquals(null, engine.state.value.emojiSearch)
        engine.startEmojiSearch()
        engine.selectTab(KeyboardTab.LATIN)
        assertEquals(null, engine.state.value.emojiSearch)

        engine.updateMacros(listOf(TextMacro(";sh", "ʃ")))
        engine.onPaste(";sh")
        assertEquals(";sh", sink.text.toString())
    }
}
