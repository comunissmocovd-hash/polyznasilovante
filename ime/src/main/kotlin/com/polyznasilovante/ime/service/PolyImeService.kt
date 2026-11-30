package com.polyznasilovante.ime.service

import android.content.ClipDescription
import android.inputmethodservice.InputMethodService.Insets
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.lifecycleScope
import com.polyznasilovante.core.data.repository.AppMemoryRepository
import com.polyznasilovante.core.data.repository.ClipboardRepository
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.data.repository.MacroRepository
import com.polyznasilovante.core.data.repository.RecentsRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.ime.android.AndroidTextSink
import com.polyznasilovante.ime.android.EmojiSupport
import com.polyznasilovante.ime.android.toEditorContext
import com.polyznasilovante.ime.ui.KeyboardRoot
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class PolyImeService : LifecycleInputMethodService(), PlatformActions {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var themeRepository: ThemeRepository
    @Inject lateinit var layoutRepository: LayoutRepository
    @Inject lateinit var macroRepository: MacroRepository
    @Inject lateinit var appMemoryRepository: AppMemoryRepository
    @Inject lateinit var recentsRepository: RecentsRepository
    @Inject lateinit var clipboardRepository: ClipboardRepository

    private var controller: KeyboardController? = null
    private var clipboardManager: ClipboardManager? = null
    private var inputRoot: View? = null

    /** Cada vez que cambia el portapapeles del sistema (el teclado activo puede leerlo). */
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        val manager = clipboardManager ?: return@OnPrimaryClipChangedListener
        val clip = runCatching { manager.primaryClip }.getOrNull() ?: return@OnPrimaryClipChangedListener
        val text = runCatching { clip.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull()
        val sensitive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            clip.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true
        controller?.onPrimaryClipChanged(text, sensitive)
    }

    override fun onCreate() {
        super.onCreate() // Hilt inyecta aquí.
        EmojiSupport.init(this)
        controller = KeyboardController(
            scope = lifecycleScope,
            sink = AndroidTextSink(connection = { currentInputConnection }, editorInfo = { currentInputEditorInfo }),
            platform = this,
            settingsRepository = settingsRepository,
            themeRepository = themeRepository,
            layoutRepository = layoutRepository,
            macroRepository = macroRepository,
            appMemory = appMemoryRepository,
            recents = recentsRepository,
            clipboard = clipboardRepository,
            clock = SystemClock::uptimeMillis,
            emojiFilter = EmojiSupport::canShow,
        )
        clipboardManager = getSystemService(ClipboardManager::class.java)
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipListener) }
    }

    override fun onCreateInputView(): View {
        val view = ComposeView(this)
        inputRoot = view
        installViewTreeOwners(view)
        view.setContent {
            val current = controller
            if (current != null) {
                val state by current.uiState.collectAsState()
                KeyboardRoot(state = state, actions = current)
            }
        }
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        controller?.startInput(info.toEditorContext())
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        controller?.onSelectionChanged()
    }

    /**
     * Modo flotante: la app no se redimensiona (el teclado se superpone) y solo la tarjeta del teclado
     * recibe toques; el resto de la ventana deja pasar los toques a la app de debajo.
     */
    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val region = controller?.floatingRegion ?: return
        val height = window?.window?.decorView?.height ?: return
        if (height <= 0) return
        outInsets.contentTopInsets = height
        outInsets.visibleTopInsets = height
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(region.left, region.top, region.right, region.bottom)
    }

    override fun onTouchRegionChanged() {
        inputRoot?.requestLayout()
    }

    /** Nunca a pantalla completa en horizontal: el teclado se ve siempre sobre la app. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipListener) }
        clipboardManager = null
        inputRoot = null
        controller = null
        super.onDestroy()
    }

    // ───────────── PlatformActions ─────────────

    override fun switchToNextIme() {
        val switched = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && switchToNextInputMethod(false)
        if (!switched) showImePicker()
    }

    override fun showImePicker() {
        getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
    }

    override fun hideKeyboard() {
        requestHideSelf(0)
    }

    override fun openSettings() {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { startActivity(intent) }
    }
}
