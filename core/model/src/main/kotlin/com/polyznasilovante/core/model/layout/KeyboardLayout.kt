package com.polyznasilovante.core.model.layout

import com.polyznasilovante.core.model.script.Script
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Distribución de teclas, tal como se guarda en JSON (carpeta `layouts` de recursos de `:core:layouts`).
 *
 * La fila inferior del sistema (pestañas, espacio, intro) la añade el teclado
 * salvo que [includeSystemRow] sea `false`.
 */
@Serializable
data class KeyboardLayout(
    val id: String,
    val name: String,
    val script: Script? = null,
    val version: Int = 1,
    val rows: List<KeyRow>,
    val includeSystemRow: Boolean = true,
)

@Serializable
data class KeyRow(
    val keys: List<KeySpec>,
    /** Peso relativo de la altura de la fila (1 = altura normal). */
    val height: Float = 1f,
)

/** Una tecla. En JSON se distingue por `"type"`: `char`, `action` o `spacer`. */
@Serializable
sealed interface KeySpec {
    /** Ancho relativo dentro de la fila (1 = tecla normal). */
    val width: Float
}

/**
 * Tecla que escribe texto.
 *
 * @property text lo que se escribe sin Mayús (puede ser más de un punto de código).
 * @property shifted lo que se escribe con Mayús; si es `null` se calcula con las reglas del alfabeto.
 * @property label rótulo visible si debe ser distinto de [text] (p. ej. "◌́" para un combinante).
 * @property shiftedLabel rótulo con Mayús si debe ser distinto de [shifted] (p. ej. jamo y harakat).
 * @property hint rótulo pequeño de la esquina; por defecto, la primera variante de [popup].
 * @property popup variantes de la pulsación larga, en orden.
 */
@Serializable
@SerialName("char")
data class CharKey(
    val text: String,
    val shifted: String? = null,
    val label: String? = null,
    val shiftedLabel: String? = null,
    val hint: String? = null,
    val popup: List<String> = emptyList(),
    override val width: Float = 1f,
) : KeySpec

@Serializable
@SerialName("action")
data class ActionKey(
    val action: KeyAction,
    val label: String? = null,
    override val width: Float = 1f,
) : KeySpec

/** Hueco vacío para alinear filas (p. ej. media tecla al principio de la fila central). */
@Serializable
@SerialName("spacer")
data class SpacerKey(
    override val width: Float = 0.5f,
) : KeySpec

@Serializable
enum class KeyAction {
    SHIFT,
    BACKSPACE,
    ENTER,
    SPACE,
    /** Siguiente alfabeto dentro del modo Políglota. */
    NEXT_SCRIPT,
    /** Vuelve a la última pestaña de letras usada. */
    TAB_LETTERS,
    TAB_NUMBERS,
    TAB_SYMBOLS,
    TAB_EMOJI,
    TAB_DIACRITICS,
    TAB_CLIPBOARD,
    /** Cambia de teclado del sistema (o muestra el selector). */
    SWITCH_IME,
    CURSOR_LEFT,
    CURSOR_RIGHT,
    /** Fija o suelta la marca diacrítica en modo tecla muerta. */
    DEAD_KEY_TOGGLE,
    ZERO_WIDTH_JOINER,
    ZERO_WIDTH_NON_JOINER,
    OPEN_SETTINGS,
    HIDE_KEYBOARD,
}

enum class ShiftState {
    OFF,
    /** Solo la próxima letra. */
    ONCE,
    /** Bloq Mayús. */
    LOCKED,
    ;

    val isActive: Boolean get() = this != OFF

    /** Toque simple: OFF → ONCE → OFF; desde LOCKED vuelve a OFF. */
    fun tapped(): ShiftState = if (this == OFF) ONCE else OFF

    /** Tras escribir una letra, ONCE se consume. */
    fun afterCharacter(): ShiftState = if (this == ONCE) OFF else this
}

/**
 * Texto que escribe la tecla según Mayús y el alfabeto.
 * Si no hay [CharKey.shifted] explícito y el alfabeto tiene mayúsculas, se usa `uppercase()`.
 * Si la conversión cambia la longitud (p. ej. ß → SS), se conserva el texto original:
 * esos casos deben declararse explícitamente en el JSON.
 */
fun CharKey.resolveText(shift: ShiftState, script: Script?): String {
    if (!shift.isActive) return text
    shifted?.let { return it }
    if (script?.hasCase != true) return text
    val upper = text.uppercase()
    return if (upper.codePointCount(0, upper.length) == text.codePointCount(0, text.length)) upper else text
}

/** Rótulo visible de la tecla. */
fun CharKey.resolveLabel(shift: ShiftState, script: Script?): String = when {
    !shift.isActive -> label ?: text
    shiftedLabel != null -> shiftedLabel
    shifted != null -> shifted
    else -> label ?: resolveText(shift, script)
}

/**
 * Variantes de la pulsación larga, con Mayús aplicada cuando procede.
 * En las de varias letras (dígrafos como «гә»), Mayús de una vez solo pone en mayúscula la primera
 * («Гә», inicio de frase) y Bloq Mayús todas («ГӘ»).
 */
fun CharKey.resolvePopup(shift: ShiftState, script: Script?): List<String> {
    if (!shift.isActive || script?.hasCase != true) return popup
    return popup.map { variant ->
        val cased = if (shift == ShiftState.LOCKED) variant.uppercase() else variant.capitalizeFirstCodePoint()
        if (cased.codePointCount(0, cased.length) == variant.codePointCount(0, variant.length)) cased else variant
    }.distinct()
}

private fun String.capitalizeFirstCodePoint(): String {
    if (isEmpty()) return this
    val first = codePointAt(0)
    val head = String(Character.toChars(first)).uppercase()
    return head + substring(Character.charCount(first))
}

/** Rótulo pequeño de la esquina, o `null` si no hay. */
fun CharKey.resolveHint(): String? = hint ?: popup.firstOrNull()
