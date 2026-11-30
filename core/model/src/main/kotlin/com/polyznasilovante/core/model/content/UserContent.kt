package com.polyznasilovante.core.model.content

import com.polyznasilovante.core.model.tab.KeyboardTab
import kotlinx.serialization.Serializable

/** Entrada del historial del portapapeles. */
@Serializable
data class ClipItem(
    val id: Long,
    val text: String,
    val createdAtMillis: Long,
    val pinned: Boolean = false,
) {
    /** Texto corto para mostrar en la tarjeta, con los saltos de línea aplanados. */
    fun preview(maxChars: Int = 80): String {
        val flat = text.replace('\n', ' ').trim()
        return if (flat.length <= maxChars) flat else flat.take(maxChars - 1) + "…"
    }
}

/**
 * Macro de texto: al escribir [trigger] seguido de espacio, se sustituye por [expansion].
 * Ejemplo: `;sh` → `ʃ`.
 */
@Serializable
data class TextMacro(
    val trigger: String,
    val expansion: String,
    val enabled: Boolean = true,
) {
    val isValid: Boolean get() = trigger.isNotBlank() && trigger.none { it.isWhitespace() } && expansion.isNotEmpty()
}

/** Elemento usado recientemente en un panel (emoji, símbolo, diacrítico…). */
@Serializable
data class RecentItem(
    val panel: RecentPanel,
    val value: String,
    val lastUsedMillis: Long,
    val useCount: Int = 1,
)

@Serializable
enum class RecentPanel { EMOJI, SYMBOLS, DIACRITICS, UNICODE }

/** Última pestaña usada en una app concreta (solo si la memoria por app está activada). */
@Serializable
data class AppTabMemory(
    val packageName: String,
    val tab: KeyboardTab,
    val updatedAtMillis: Long,
)
