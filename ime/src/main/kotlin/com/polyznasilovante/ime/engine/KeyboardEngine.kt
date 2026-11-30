package com.polyznasilovante.ime.engine

import com.polyznasilovante.core.data.policy.MacroPolicy
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.layout.ShiftState
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.DiacriticMode
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.tab.SymbolSection
import com.polyznasilovante.core.unicode.DiacriticComposer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado visible del motor. */
data class EngineState(
    val tab: KeyboardTab = KeyboardTab.LATIN,
    /** Última pestaña de letras: a ella vuelve «ABC». */
    val lettersTab: KeyboardTab = KeyboardTab.LATIN,
    val shift: ShiftState = ShiftState.OFF,
    val symbolSection: SymbolSection = SymbolSection.PUNCTUATION,
    val editor: EditorContext = EditorContext.Default,
    /** Alfabeto activo dentro del modo Políglota. */
    val polyglotScript: Script = Script.LATIN,
    /** Marcas de tecla muerta esperando a la siguiente letra. */
    val pendingMarks: List<String> = emptyList(),
    /** Texto de la búsqueda de emoji; `null` si no se está buscando. Lo tecleado va aquí, no al campo. */
    val emojiSearch: String? = null,
) {
    val isSearchingEmoji: Boolean get() = emojiSearch != null

    /** Alfabeto cuyas letras se ven ahora (en Políglota, el elegido en el selector). */
    val effectiveScript: Script?
        get() = if (tab == KeyboardTab.POLYGLOT) polyglotScript else tab.script
}

/**
 * Lógica de escritura, sin Android. Se usa siempre desde el hilo principal.
 *
 * @param clock milisegundos monotónicos (doble toque de Mayús, doble espacio).
 */
class KeyboardEngine(
    private val sink: TextSink,
    private val host: ImeHost,
    private val clock: () -> Long,
) {
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    var settings: KeyboardSettings = KeyboardSettings()
        private set
    private var macros: List<TextMacro> = emptyList()

    private var lastShiftTapAt = Long.MIN_VALUE / 2
    private var lastSpaceAt = Long.MIN_VALUE / 2

    /** El último cambio fue poner un diacrítico: ⌫ lo quita aunque NFC lo haya fundido con la letra. */
    private var lastWasDiacritic = false

    fun updateSettings(newSettings: KeyboardSettings) {
        settings = newSettings
        // Si la pestaña actual se ocultó, vuelve a una visible.
        if (_state.value.polyglotScript !in newSettings.polyglotScripts) {
            _state.update { it.copy(polyglotScript = newSettings.polyglotScripts.firstOrNull() ?: Script.LATIN) }
        }
        val current = _state.value
        val visible = newSettings.visibleTabs
        if (current.tab !in visible) {
            val fallback = visible.firstOrNull { it.isLetters } ?: visible.first()
            _state.update { it.copy(tab = fallback, lettersTab = if (fallback.isLetters) fallback else it.lettersTab) }
        }
    }

    fun updateMacros(newMacros: List<TextMacro>) {
        macros = newMacros
    }

    /**
     * Nuevo campo de texto. [rememberedTab] viene de la memoria por app (ya filtrada
     * por el ajuste); solo se usa si sigue visible.
     */
    fun startInput(editor: EditorContext, rememberedTab: KeyboardTab?) {
        val visible = settings.visibleTabs
        val current = _state.value
        val letters = rememberedTab?.takeIf { it.isLetters && it in visible }
            ?: current.lettersTab.takeIf { it in visible }
            ?: visible.firstOrNull { it.isLetters }
            ?: KeyboardTab.LATIN
        val tab = if (editor.prefersNumbers && KeyboardTab.NUMBERS in visible) KeyboardTab.NUMBERS else letters
        _state.value = current.copy(tab = tab, lettersTab = letters, editor = editor, shift = ShiftState.OFF)
        refreshAutoShift()
    }

    /** El cursor se movió (toque en el texto, otra app escribió…). */
    fun onSelectionChanged() = refreshAutoShift()

    /** Texto de una tecla o de una variante. */
    fun onText(text: String) {
        if (text.isEmpty()) return
        lastWasDiacritic = false
        _state.value.emojiSearch?.let { query ->
            _state.update { it.copy(emojiSearch = (query + text).take(MAX_SEARCH), shift = it.shift.afterCharacter()) }
            return
        }
        val pending = _state.value.pendingMarks
        if (pending.isNotEmpty() && !DiacriticComposer.isOnlyMarks(text)) {
            sink.commitText(DiacriticComposer.applyDead(text, pending, settings.normalizeToNfc))
            _state.update { it.copy(pendingMarks = emptyList()) }
        } else if (_state.value.tab == KeyboardTab.HANGUL && HangulComposer.handles(text)) {
            val before = sink.textBefore(HANGUL_LOOKBACK).orEmpty()
            val edit = HangulComposer.input(before, text, settings.composeHangulSyllables)
            applyEdit(edit.deleteChars, edit.insert)
        } else {
            sink.commitText(text)
        }
        _state.update { it.copy(shift = it.shift.afterCharacter()) }
        if (text.any { it == '.' || it == '!' || it == '?' || it == '\n' }) refreshAutoShift()
    }

    fun onAction(action: KeyAction) {
        if (action != KeyAction.BACKSPACE && action != KeyAction.SHIFT) lastWasDiacritic = false
        if (_state.value.isSearchingEmoji && handleSearchAction(action)) return
        when (action) {
            KeyAction.SHIFT -> onShift()
            KeyAction.BACKSPACE -> onBackspace()
            KeyAction.ENTER -> onEnter()
            KeyAction.SPACE -> onSpace()
            KeyAction.TAB_LETTERS -> selectTab(_state.value.lettersTab)
            KeyAction.TAB_NUMBERS -> selectTab(KeyboardTab.NUMBERS)
            KeyAction.TAB_SYMBOLS -> selectTab(KeyboardTab.SYMBOLS)
            KeyAction.TAB_EMOJI -> selectTab(KeyboardTab.EMOJI)
            KeyAction.TAB_DIACRITICS -> selectTab(KeyboardTab.DIACRITICS)
            KeyAction.TAB_CLIPBOARD -> selectTab(KeyboardTab.CLIPBOARD)
            KeyAction.SWITCH_IME -> host.switchToNextIme()
            KeyAction.CURSOR_LEFT -> sink.moveCursor(-1)
            KeyAction.CURSOR_RIGHT -> sink.moveCursor(1)
            KeyAction.ZERO_WIDTH_JOINER -> sink.commitText("‍")
            KeyAction.ZERO_WIDTH_NON_JOINER -> sink.commitText("‌")
            KeyAction.OPEN_SETTINGS -> host.openSettings()
            KeyAction.HIDE_KEYBOARD -> host.hideKeyboard()
            KeyAction.NEXT_SCRIPT -> nextPolyglotScript()
            KeyAction.DEAD_KEY_TOGGLE -> {
                _state.update { it.copy(pendingMarks = emptyList()) }
                host.toggleDiacriticMode()
            }
        }
    }

    /** Pulsación larga en la barra espaciadora. */
    fun onSpaceLongPress() = host.showImePicker()

    /** Deslizamiento en la barra espaciadora. */
    fun onCursorSteps(steps: Int) {
        if (steps != 0 && settings.spaceSwipeMovesCursor) sink.moveCursor(steps)
    }

    /** Deslizamiento hacia la izquierda en ⌫: borra palabras. */
    fun onDeleteWord() {
        if (!settings.backspaceSwipeDeletesWords) return onBackspace()
        val before = sink.textBefore(MAX_LOOKBACK).orEmpty()
        val count = Deletion.charsToDeleteWord(before)
        if (before.isEmpty()) sink.sendBackspaceKey() else sink.deleteBefore(count)
        refreshAutoShift()
    }

    /**
     * Diacrítico desde la barra o el panel. Según el ajuste, se añade a la letra anterior
     * (normalizando a NFC si está activo) o queda pendiente para la siguiente letra.
     */
    fun onDiacritic(mark: String) {
        if (!DiacriticComposer.isOnlyMarks(mark)) return
        when (settings.diacriticMode) {
            DiacriticMode.DEAD_KEY -> _state.update { current ->
                val pending = if (mark in current.pendingMarks) current.pendingMarks - mark else current.pendingMarks + mark
                current.copy(pendingMarks = pending)
            }
            DiacriticMode.COMBINING_AFTER -> {
                val before = sink.textBefore(DIACRITIC_LOOKBACK).orEmpty()
                val edit = DiacriticComposer.applyAfter(before, mark, settings.normalizeToNfc)
                applyEdit(edit.deleteChars, edit.insert)
                lastWasDiacritic = true
            }
        }
        host.onDiacriticUsed(mark)
    }

    /** Emoji desde el panel o los resultados de búsqueda: va siempre al campo de texto. */
    fun onEmoji(emoji: String) {
        if (emoji.isEmpty()) return
        lastWasDiacritic = false
        sink.commitText(emoji)
        host.onEmojiUsed(emoji)
    }

    /** Texto pegado desde el historial: se escribe tal cual, sin macros ni composición. */
    fun onPaste(text: String) {
        if (text.isEmpty()) return
        lastWasDiacritic = false
        sink.commitText(text)
        refreshAutoShift()
    }

    fun startEmojiSearch() {
        if (_state.value.tab != KeyboardTab.EMOJI) selectTab(KeyboardTab.EMOJI)
        _state.update { it.copy(emojiSearch = "", shift = ShiftState.OFF) }
    }

    fun endEmojiSearch() {
        _state.update { it.copy(emojiSearch = null) }
    }

    /** Teclas especiales mientras se busca un emoji. Devuelve `true` si se consumió. */
    private fun handleSearchAction(action: KeyAction): Boolean {
        val query = _state.value.emojiSearch ?: return false
        when (action) {
            KeyAction.BACKSPACE -> {
                val shorter = if (query.isEmpty()) query else query.substring(0, query.offsetByCodePoints(query.length, -1))
                _state.update { it.copy(emojiSearch = shorter) }
            }
            KeyAction.SPACE -> _state.update { it.copy(emojiSearch = (query + " ").take(MAX_SEARCH)) }
            KeyAction.ENTER -> endEmojiSearch()
            KeyAction.SHIFT -> return false
            else -> {
                endEmojiSearch()
                return false
            }
        }
        return true
    }

    fun selectPolyglotScript(script: Script) {
        if (script !in settings.polyglotScripts) return
        _state.update { it.copy(polyglotScript = script, shift = if (it.shift == ShiftState.LOCKED) it.shift else ShiftState.OFF) }
        refreshAutoShift()
    }

    private fun nextPolyglotScript() {
        val members = settings.polyglotScripts.ifEmpty { Script.polyglotMembers }
        val index = members.indexOf(_state.value.polyglotScript)
        selectPolyglotScript(members[(index + 1).mod(members.size)])
    }

    fun selectTab(tab: KeyboardTab) {
        _state.update { current ->
            current.copy(
                tab = tab,
                emojiSearch = null,
                lettersTab = if (tab.isLetters) tab else current.lettersTab,
                shift = if (tab == current.tab) current.shift else ShiftState.OFF,
            )
        }
        if (tab.isLetters) {
            host.onLettersTabSelected(tab)
            refreshAutoShift()
        }
    }

    fun selectSymbolSection(section: SymbolSection) {
        _state.update { it.copy(symbolSection = section) }
    }

    // ───────────── Internas ─────────────

    private fun onShift() {
        val now = clock()
        val current = _state.value.shift
        val next = when {
            current == ShiftState.ONCE && now - lastShiftTapAt <= DOUBLE_TAP_MS -> ShiftState.LOCKED
            else -> current.tapped()
        }
        lastShiftTapAt = now
        _state.update { it.copy(shift = next) }
    }

    private fun onBackspace() {
        if (_state.value.pendingMarks.isNotEmpty()) {
            _state.update { it.copy(pendingMarks = emptyList()) }
            return
        }
        if (lastWasDiacritic && settings.normalizeToNfc) {
            val undo = DiacriticComposer.removeLastMark(sink.textBefore(DIACRITIC_LOOKBACK).orEmpty(), normalize = true)
            if (undo != null) {
                applyEdit(undo.deleteChars, undo.insert)
                refreshAutoShift()
                return
            }
            lastWasDiacritic = false
        }
        if (sink.hasSelection()) {
            sink.commitText("")
        } else {
            val before = sink.textBefore(MAX_LOOKBACK)
            val hangulEdit = if (_state.value.tab == KeyboardTab.HANGUL && !before.isNullOrEmpty()) {
                HangulComposer.deleteLastJamo(before)
            } else {
                null
            }
            when {
                before.isNullOrEmpty() -> sink.sendBackspaceKey()
                hangulEdit != null -> applyEdit(hangulEdit.deleteChars, hangulEdit.insert)
                else -> sink.deleteBefore(Deletion.charsToDelete(before))
            }
        }
        refreshAutoShift()
    }

    private fun onEnter() {
        val editor = _state.value.editor
        if (editor.enterAction == EnterAction.NEWLINE || editor.actionId == 0) {
            sink.sendEnterKey()
        } else {
            sink.performEditorAction(editor.actionId)
        }
        refreshAutoShift()
    }

    private fun onSpace() {
        val pending = _state.value.pendingMarks
        if (pending.isNotEmpty()) {
            // Tecla muerta + espacio = el acento «suelto» (´ ` ^ ~ ¨…).
            sink.commitText(pending.joinToString("") { DiacriticComposer.spacingForm(it) })
            _state.update { it.copy(pendingMarks = emptyList()) }
            return
        }
        val now = clock()
        val editor = _state.value.editor
        val before = sink.textBefore(MAX_LOOKBACK).orEmpty()

        val macro = if (settings.macrosEnabled && !editor.isSensitive) MacroPolicy.match(before, macros) else null
        val doubleSpace = settings.doubleSpacePeriod &&
            editor.allowsAutoPunctuation &&
            now - lastSpaceAt <= DOUBLE_SPACE_MS &&
            before.length >= 2 &&
            before.last() == ' ' &&
            before[before.length - 2].isLetterOrDigit()

        sink.beginBatch()
        when {
            macro != null -> {
                sink.deleteBefore(macro.trigger.length)
                sink.commitText(macro.expansion + " ")
            }
            doubleSpace -> {
                sink.deleteBefore(1)
                sink.commitText(". ")
            }
            else -> sink.commitText(" ")
        }
        sink.endBatch()
        // Tras un punto automático no se vuelve a disparar con un tercer espacio.
        lastSpaceAt = if (doubleSpace) Long.MIN_VALUE / 2 else now
        refreshAutoShift()
    }

    private fun applyEdit(deleteChars: Int, insert: String) {
        sink.beginBatch()
        if (deleteChars > 0) sink.deleteBefore(deleteChars)
        if (insert.isNotEmpty()) sink.commitText(insert)
        sink.endBatch()
    }

    private fun refreshAutoShift() {
        _state.update { current ->
            if (current.shift == ShiftState.LOCKED) return@update current
            val scriptHasCase = current.effectiveScript?.hasCase == true
            val wantsCaps = settings.autoCapitalize && scriptHasCase && sink.capsModeAtCursor()
            current.copy(shift = if (wantsCaps) ShiftState.ONCE else ShiftState.OFF)
        }
    }

    companion object {
        const val DOUBLE_TAP_MS = 350L
        const val DOUBLE_SPACE_MS = 700L
        const val MAX_LOOKBACK = 64
        const val HANGUL_LOOKBACK = 8
        const val DIACRITIC_LOOKBACK = 32
        const val MAX_SEARCH = 40
    }
}
