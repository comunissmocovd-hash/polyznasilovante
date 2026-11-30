package com.polyznasilovante.ime.service

import com.polyznasilovante.core.data.repository.AppMemoryRepository
import com.polyznasilovante.core.data.repository.ClipboardRepository
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.data.repository.MacroRepository
import com.polyznasilovante.core.data.repository.RecentsRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.core.layouts.PolyglotLayouts
import com.polyznasilovante.core.model.content.RecentPanel
import com.polyznasilovante.core.model.emoji.EmojiCategory
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.settings.DiacriticMode
import com.polyznasilovante.core.model.state.UiState
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.tab.SymbolSection
import com.polyznasilovante.core.model.tab.TabKind
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.unicode.CombiningCatalog
import com.polyznasilovante.core.unicode.DiacriticComposer
import com.polyznasilovante.core.unicode.EmojiCatalog
import com.polyznasilovante.core.unicode.EmojiCatalogData
import com.polyznasilovante.ime.keys.SystemRows
import com.polyznasilovante.ime.engine.EditorContext
import com.polyznasilovante.ime.engine.ImeHost
import com.polyznasilovante.ime.engine.KeyboardEngine
import com.polyznasilovante.ime.engine.TextSink
import com.polyznasilovante.ime.ui.FloatingRegion
import com.polyznasilovante.ime.ui.ImeUiState
import com.polyznasilovante.ime.ui.KeyboardActions
import com.polyznasilovante.ime.ui.PanelContent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Acciones que solo puede hacer el servicio. */
interface PlatformActions {
    fun switchToNextIme()
    fun showImePicker()
    fun hideKeyboard()
    fun openSettings()

    /** La zona táctil del teclado flotante cambió: hay que recalcular los insets de la ventana. */
    fun onTouchRegionChanged()
}

/**
 * Une repositorios, motor y UI. Vive lo mismo que el servicio y trabaja en el hilo principal
 * ([scope] debe ser el `lifecycleScope` del servicio).
 */
class KeyboardController(
    private val scope: CoroutineScope,
    sink: TextSink,
    private val platform: PlatformActions,
    private val settingsRepository: SettingsRepository,
    themeRepository: ThemeRepository,
    private val layoutRepository: LayoutRepository,
    macroRepository: MacroRepository,
    private val appMemory: AppMemoryRepository,
    private val recents: RecentsRepository,
    private val clipboard: ClipboardRepository,
    clock: () -> Long,
    private val catalog: CombiningCatalog = CombiningCatalog(),
    private val emojiCatalog: EmojiCatalog = EmojiCatalog(),
    /** ¿Puede este dispositivo dibujar el emoji? Solo se usa con «Ocultar emoji no compatibles». */
    private val emojiFilter: (String) -> Boolean = { true },
    private val background: CoroutineDispatcher = Dispatchers.Default,
) : KeyboardActions, ImeHost {

    val engine = KeyboardEngine(sink, host = this, clock = clock)

    /** Cambia para forzar una nueva lectura del panel (botón «Reintentar»). */
    private val retry = MutableStateFlow(0)
    private var startJob: Job? = null

    init {
        settingsRepository.settings.onEach { engine.updateSettings(it) }.launchIn(scope)
        macroRepository.macros.onEach { engine.updateMacros(it) }.launchIn(scope)
    }

    /** Qué decide el contenido del panel: la pestaña y, según cuál, su alfabeto, sección o búsqueda. */
    private data class PanelKey(
        val tab: KeyboardTab,
        val polyglotScript: Script? = null,
        val symbolSection: SymbolSection? = null,
        val searching: Boolean = false,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val panel: Flow<UiState<PanelContent>> =
        combine(
            engine.state.map { state ->
                when (state.tab) {
                    KeyboardTab.POLYGLOT -> PanelKey(state.tab, polyglotScript = state.polyglotScript)
                    KeyboardTab.SYMBOLS -> PanelKey(state.tab, symbolSection = state.symbolSection)
                    KeyboardTab.EMOJI -> PanelKey(state.tab, searching = state.isSearchingEmoji)
                    else -> PanelKey(state.tab)
                }
            }.distinctUntilChanged(),
            retry,
        ) { key, _ -> key }
            .flatMapLatest { key -> panelFor(key) }

    /** El catálogo de emoji visible (filtrado si se ocultan los no compatibles), leído fuera del hilo principal. */
    private val visibleEmoji: Flow<Outcome<EmojiCatalogData>> =
        settingsRepository.settings.map { it.hideUnsupportedEmoji }.distinctUntilChanged()
            .map { hide ->
                when (val loaded = emojiCatalog.load()) {
                    is Outcome.Success -> if (!hide) {
                        loaded
                    } else {
                        Outcome.Success(EmojiCatalogData(loaded.value.emojiVersion, loaded.value.entries.filter { emojiFilter(it.value) }))
                    }
                    is Outcome.Failure -> loaded
                }
            }
            .flowOn(background)

    private fun panelFor(key: PanelKey): Flow<UiState<PanelContent>> {
        val tab = key.tab
        if (tab == KeyboardTab.POLYGLOT) return polyglotPanel(key.polyglotScript ?: Script.LATIN)
        if (tab == KeyboardTab.DIACRITICS) return diacriticsPanel()
        if (tab == KeyboardTab.SYMBOLS) return symbolsPanel(key.symbolSection ?: SymbolSection.PUNCTUATION)
        if (tab == KeyboardTab.EMOJI) return if (key.searching) emojiSearchPanel() else emojiPanel()
        if (tab == KeyboardTab.CLIPBOARD) return clipboardPanel()
        val layoutId = tab.layoutId
        val hasGrid = tab.kind == TabKind.LETTERS || tab.kind == TabKind.NUMBERS
        if (!hasGrid || layoutId == null) return flowOf(UiState.Empty)
        return layoutRepository.observe(layoutId)
            .map<_, UiState<PanelContent>> { loaded -> UiState.Success(PanelContent.Keys(loaded, tab, tab.script)) }
            .onStart { emit(UiState.Loading) }
            .catch { cause -> emit(UiState.Error(AppError.Unexpected(cause.message ?: "panel"))) }
    }

    private fun polyglotPanel(script: Script): Flow<UiState<PanelContent>> =
        combine(
            layoutRepository.observe(PolyglotLayouts.layoutIdFor(script)),
            settingsRepository.settings.map { it.polyglotScripts }.distinctUntilChanged(),
        ) { loaded, members ->
            val enriched = loaded.copy(layout = PolyglotLayouts.enrich(loaded.layout, script, members))
            val state: UiState<PanelContent> = UiState.Success(PanelContent.Keys(enriched, KeyboardTab.POLYGLOT, script))
            state
        }
            .onStart { emit(UiState.Loading) }
            .catch { cause -> emit(UiState.Error(AppError.Unexpected(cause.message ?: "Políglota"))) }

    private fun symbolsPanel(section: SymbolSection): Flow<UiState<PanelContent>> =
        layoutRepository.observe(section.layoutId)
            .map { loaded ->
                val state: UiState<PanelContent> =
                    UiState.Success(PanelContent.Keys(loaded, KeyboardTab.SYMBOLS, null, symbolSection = section))
                state
            }
            .onStart { emit(UiState.Loading) }
            .catch { cause -> emit(UiState.Error(AppError.Unexpected(cause.message ?: "símbolos"))) }

    private fun emojiPanel(): Flow<UiState<PanelContent>> =
        combine(
            visibleEmoji,
            recents.observe(RecentPanel.EMOJI).catch { emit(emptyList()) },
            settingsRepository.settings.map { it.defaultSkinTone }.distinctUntilChanged(),
        ) { result, recentItems, tone ->
            val state: UiState<PanelContent> = when (result) {
                is Outcome.Success -> {
                    val sections = EmojiCategory.entries.mapNotNull { category ->
                        result.value.byCategory[category]?.takeIf { it.isNotEmpty() }
                            ?.let { PanelContent.EmojiSection(category, it) }
                    }
                    if (sections.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(PanelContent.Emoji(sections, recentItems.map { it.value }, tone, result.value.emojiVersion))
                    }
                }
                is Outcome.Failure -> UiState.Error(result.error)
            }
            state
        }
            .onStart { emit(UiState.Loading) }
            .catch { cause -> emit(UiState.Error(AppError.Unexpected(cause.message ?: "emoji"))) }

    private fun emojiSearchPanel(): Flow<UiState<PanelContent>> =
        combine(
            visibleEmoji,
            engine.state.map { it.emojiSearch.orEmpty() }.distinctUntilChanged(),
            layoutRepository.observe("latin"),
            settingsRepository.settings.map { it.defaultSkinTone }.distinctUntilChanged(),
        ) { result, query, latin, tone ->
            val state: UiState<PanelContent> = when (result) {
                is Outcome.Success -> UiState.Success(
                    PanelContent.EmojiSearch(
                        query = query,
                        results = result.value.search(query),
                        keys = latin.copy(layout = SystemRows.emojiSearchLayout(latin.layout)),
                        tone = tone,
                    ),
                )
                is Outcome.Failure -> UiState.Error(result.error)
            }
            state
        }
            .catch { cause -> emit(UiState.Error(AppError.Unexpected(cause.message ?: "búsqueda"))) }

    private fun clipboardPanel(): Flow<UiState<PanelContent>> =
        combine(
            clipboard.items,
            settingsRepository.settings.map { it.clipboardHistoryEnabled }.distinctUntilChanged(),
        ) { items, enabled ->
            val state: UiState<PanelContent> = UiState.Success(PanelContent.Clipboard(items, enabled))
            state
        }
            .onStart { emit(UiState.Loading) }
            .catch { cause -> emit(UiState.Error(AppError.Unexpected(cause.message ?: "portapapeles"))) }

    private fun diacriticsPanel(): Flow<UiState<PanelContent>> =
        combine(
            flow { emit(catalog.load()) }.flowOn(background),
            recents.observe(RecentPanel.DIACRITICS),
        ) { result, recentItems ->
            val state: UiState<PanelContent> = when (result) {
                is Outcome.Success -> UiState.Success(PanelContent.Diacritics(result.value, recentItems.map { it.value }))
                is Outcome.Failure -> UiState.Error(result.error)
            }
            state
        }
            .onStart { emit(UiState.Loading) }
            .catch { cause -> emit(UiState.Error(AppError.Unexpected(cause.message ?: "diacríticos"))) }

    /** Barra rápida: recientes primero y luego las marcas habituales del alfabeto visible. */
    private val strip: Flow<List<String>> = combine(
        engine.state.map { it.tab to it.effectiveScript }.distinctUntilChanged(),
        settingsRepository.settings.map { it.showDiacriticStrip }.distinctUntilChanged(),
        recents.observe(RecentPanel.DIACRITICS).catch { emit(emptyList()) },
    ) { (tab, script), enabled, recentItems ->
        if (!enabled || !tab.acceptsDiacritics) {
            emptyList()
        } else {
            (recentItems.take(RECENT_IN_STRIP).map { it.value } + DiacriticComposer.favoritesFor(script)).distinct()
        }
    }

    val uiState: StateFlow<ImeUiState> = combine(
        settingsRepository.settings,
        themeRepository.activeTheme.catch { emit(BuiltInThemes.Dynamic) },
        engine.state,
        panel,
        strip,
    ) { settings, theme, engineState, panelState, stripMarks ->
        ImeUiState(settings = settings, theme = theme, engine = engineState, panel = panelState, diacriticStrip = stripMarks)
    }.stateIn(scope, SharingStarted.Eagerly, ImeUiState())

    /** Nuevo campo: recupera la pestaña de la app (si la memoria está activada) y arranca el motor. */
    fun startInput(editor: EditorContext) {
        startJob?.cancel()
        // Arranque inmediato para no esperar a la base de datos…
        engine.startInput(editor, rememberedTab = null)
        // …y, si hay pestaña recordada, se aplica en cuanto llega.
        startJob = scope.launch {
            val remembered = if (editor.isSensitive) null else appMemory.recall(editor.packageName)
            if (remembered != null && remembered != engine.state.value.lettersTab) {
                engine.startInput(editor, remembered)
            }
        }
    }

    fun onSelectionChanged() = engine.onSelectionChanged()

    // ───────────── KeyboardActions ─────────────

    override fun onText(text: String) = engine.onText(text)
    override fun onAction(action: KeyAction) = engine.onAction(action)
    override fun onTabSelected(tab: KeyboardTab) = engine.selectTab(tab)
    override fun onCursorSteps(steps: Int) = engine.onCursorSteps(steps)
    override fun onSpaceLongPress() = engine.onSpaceLongPress()
    override fun onDeleteWord() = engine.onDeleteWord()
    override fun onRetryPanel() {
        retry.value += 1
    }

    override fun onDiacritic(mark: String) = engine.onDiacritic(mark)
    override fun onPolyglotScript(script: Script) = engine.selectPolyglotScript(script)
    override fun onSymbolSection(section: SymbolSection) = engine.selectSymbolSection(section)
    override fun onEmoji(emoji: String) = engine.onEmoji(emoji)
    override fun onEmojiSearch(active: Boolean) = if (active) engine.startEmojiSearch() else engine.endEmojiSearch()
    override fun onClipPaste(text: String) = engine.onPaste(text)

    override fun onClipPin(id: Long, pinned: Boolean) {
        scope.launch { clipboard.setPinned(id, pinned) }
    }

    override fun onClipDelete(id: Long) {
        scope.launch { clipboard.delete(id) }
    }

    override fun onClipClearUnpinned() {
        scope.launch { clipboard.clearUnpinned() }
    }

    /** Zona táctil actual del teclado flotante (la lee el servicio en `onComputeInsets`). */
    var floatingRegion: FloatingRegion? = null
        private set

    override fun onFloatingBounds(region: FloatingRegion?) {
        if (region == floatingRegion) return
        floatingRegion = region
        platform.onTouchRegionChanged()
    }

    override fun onFloatingMoved(offsetX: Float, bottomDp: Int) {
        scope.launch { settingsRepository.update { it.copy(floatingOffsetX = offsetX, floatingBottomDp = bottomDp) } }
    }

    /**
     * El portapapeles del sistema cambió. No se guarda si el sistema lo marca como sensible
     * (Android 13+) o si se copió desde un campo de contraseña o incógnito.
     */
    fun onPrimaryClipChanged(text: String?, markedSensitive: Boolean) {
        val sensitive = markedSensitive || engine.state.value.editor.isSensitive
        scope.launch { clipboard.add(text, sensitive) }
    }

    // ───────────── ImeHost ─────────────

    override fun switchToNextIme() = platform.switchToNextIme()
    override fun showImePicker() = platform.showImePicker()
    override fun hideKeyboard() = platform.hideKeyboard()
    override fun openSettings() = platform.openSettings()

    override fun toggleDiacriticMode() {
        scope.launch {
            settingsRepository.update { current ->
                val next = if (current.diacriticMode == DiacriticMode.DEAD_KEY) DiacriticMode.COMBINING_AFTER else DiacriticMode.DEAD_KEY
                current.copy(diacriticMode = next)
            }
        }
    }

    override fun onEmojiUsed(emoji: String) {
        if (engine.state.value.editor.isSensitive) return
        scope.launch { recents.record(RecentPanel.EMOJI, emoji) }
    }

    override fun onDiacriticUsed(mark: String) {
        if (engine.state.value.editor.isSensitive) return
        scope.launch { recents.record(RecentPanel.DIACRITICS, mark) }
    }

    override fun onLettersTabSelected(tab: KeyboardTab) {
        val editor = engine.state.value.editor
        if (editor.isSensitive) return
        scope.launch { appMemory.remember(editor.packageName, tab) }
    }
}

private const val RECENT_IN_STRIP = 6
