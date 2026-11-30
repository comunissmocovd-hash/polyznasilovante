package com.polyznasilovante.ime.android

import android.os.SystemClock
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.polyznasilovante.ime.engine.TextSink
import kotlin.math.abs

/**
 * [TextSink] sobre la conexión del campo activo. La conexión puede desaparecer en cualquier
 * momento (el campo pierde el foco), así que se pide de nuevo en cada operación y todo
 * tolera `null`.
 */
class AndroidTextSink(
    private val connection: () -> InputConnection?,
    private val editorInfo: () -> EditorInfo?,
) : TextSink {

    override fun commitText(text: String) {
        connection()?.commitText(text, 1)
    }

    override fun deleteBefore(chars: Int) {
        if (chars > 0) connection()?.deleteSurroundingText(chars, 0)
    }

    override fun textBefore(maxChars: Int): String? =
        connection()?.getTextBeforeCursor(maxChars, 0)?.toString()

    override fun hasSelection(): Boolean = !connection()?.getSelectedText(0).isNullOrEmpty()

    override fun sendBackspaceKey() = sendKey(KeyEvent.KEYCODE_DEL)

    override fun sendEnterKey() = sendKey(KeyEvent.KEYCODE_ENTER)

    override fun moveCursor(steps: Int) {
        val code = if (steps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        repeat(abs(steps).coerceAtMost(MAX_CURSOR_STEPS)) { sendKey(code) }
    }

    override fun performEditorAction(actionId: Int) {
        connection()?.performEditorAction(actionId)
    }

    override fun capsModeAtCursor(): Boolean {
        val inputType = editorInfo()?.inputType ?: return false
        if (inputType == 0) return false
        return (connection()?.getCursorCapsMode(inputType) ?: 0) != 0
    }

    override fun beginBatch() {
        connection()?.beginBatchEdit()
    }

    override fun endBatch() {
        connection()?.endBatchEdit()
    }

    private fun sendKey(code: Int) {
        val ic = connection() ?: return
        val time = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0, 0, -1, 0, KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE))
        ic.sendKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_UP, code, 0, 0, -1, 0, KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE))
    }

    private companion object {
        const val MAX_CURSOR_STEPS = 40
    }
}
