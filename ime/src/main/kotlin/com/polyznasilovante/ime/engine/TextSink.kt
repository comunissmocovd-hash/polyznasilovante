package com.polyznasilovante.ime.engine

import com.polyznasilovante.core.model.tab.KeyboardTab

/**
 * Lo que el motor necesita del campo de texto. En Android lo implementa
 * `AndroidTextSink` sobre `InputConnection`; en los tests, un falso en memoria.
 * Todas las operaciones toleran que no haya campo conectado (no hacen nada).
 */
interface TextSink {
    fun commitText(text: String)

    /** Borra [chars] unidades UTF-16 antes del cursor. */
    fun deleteBefore(chars: Int)

    /** Hasta [maxChars] caracteres antes del cursor, o `null` si no se pueden leer. */
    fun textBefore(maxChars: Int): String?

    fun hasSelection(): Boolean

    /** Envía la tecla física de borrar (para campos que no exponen su texto). */
    fun sendBackspaceKey()

    fun sendEnterKey()

    /** Mueve el cursor [steps] posiciones (negativo = a la izquierda). */
    fun moveCursor(steps: Int)

    fun performEditorAction(actionId: Int)

    /** Si el campo pide mayúscula en la posición actual (inicio de frase, etc.). */
    fun capsModeAtCursor(): Boolean

    fun beginBatch() {}
    fun endBatch() {}
}

/** Acciones que dependen de la plataforma y no del texto. */
interface ImeHost {
    fun switchToNextIme()
    fun showImePicker()
    fun hideKeyboard()
    fun openSettings()
    fun onLettersTabSelected(tab: KeyboardTab)

    /** Alterna entre «marca después de la letra» y «tecla muerta». */
    fun toggleDiacriticMode()

    /** Se usó un diacrítico (para la lista de recientes). */
    fun onDiacriticUsed(mark: String)

    /** Se escribió un emoji (para la lista de recientes). */
    fun onEmojiUsed(emoji: String)
}

enum class FieldKind { TEXT, NUMBER, PHONE, DATETIME, PASSWORD, EMAIL, URI }

enum class EnterAction { NEWLINE, GO, SEARCH, SEND, NEXT, PREVIOUS, DONE }

/** Descripción del campo de texto activo, sin tipos de Android. */
data class EditorContext(
    val packageName: String? = null,
    val kind: FieldKind = FieldKind.TEXT,
    val enterAction: EnterAction = EnterAction.NEWLINE,
    /** Id de acción de Android para `performEditorAction` (0 si no hay). */
    val actionId: Int = 0,
    val multiLine: Boolean = false,
    /** El campo pide no aprender ni guardar (modo incógnito). */
    val incognito: Boolean = false,
) {
    /** No se debe guardar nada de lo que se escribe o copia aquí. */
    val isSensitive: Boolean get() = kind == FieldKind.PASSWORD || incognito

    val prefersNumbers: Boolean
        get() = kind == FieldKind.NUMBER || kind == FieldKind.PHONE || kind == FieldKind.DATETIME

    /** El punto automático tras doble espacio solo tiene sentido en texto normal. */
    val allowsAutoPunctuation: Boolean get() = kind == FieldKind.TEXT

    companion object {
        val Default = EditorContext()
    }
}
