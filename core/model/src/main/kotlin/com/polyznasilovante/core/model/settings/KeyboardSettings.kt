package com.polyznasilovante.core.model.settings

import com.polyznasilovante.core.model.emoji.SkinTone
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.tab.KeyboardTab
import kotlinx.serialization.Serializable

/** Cómo se aplican los diacríticos. */
@Serializable
enum class DiacriticMode {
    /** Se escribe la letra y luego la marca (orden Unicode estándar). */
    COMBINING_AFTER,
    /** Se pulsa la marca primero y se aplica a la siguiente letra. */
    DEAD_KEY,
}

@Serializable
enum class HandMode {
    FULL,
    LEFT,
    RIGHT,
    FLOATING,
}

/** Sonido de las teclas. */
@Serializable
enum class KeySound { OFF, SYSTEM, SOFT_CLICK }

/**
 * Todos los ajustes del teclado. Se guarda como JSON en DataStore.
 * Los valores por defecto son los de una instalación nueva, y [sanitized]
 * corrige cualquier valor fuera de rango (p. ej. de una copia de seguridad antigua o editada a mano).
 */
@Serializable
data class KeyboardSettings(
    // — Tamaño y forma —
    val keyHeightPortraitDp: Int = 52,
    val keyHeightLandscapeDp: Int = 42,
    val keyGapDp: Float = 4f,
    val keyCornerRadiusDp: Float = 8f,
    val labelScale: Float = 1f,
    val bottomPaddingDp: Int = 4,

    // — Disposición —
    val handMode: HandMode = HandMode.FULL,
    val oneHandedWidthPercent: Int = 82,
    val splitInLandscape: Boolean = false,
    /** Modo flotante: ancho, posición horizontal (0 = izquierda, 1 = derecha) y altura sobre el borde inferior. */
    val floatingWidthPercent: Int = 76,
    val floatingOffsetX: Float = 0.5f,
    val floatingBottomDp: Int = 96,
    val showNumberRow: Boolean = false,
    val showHints: Boolean = true,
    val tabOrder: List<KeyboardTab> = KeyboardTab.entries.toList(),
    val hiddenTabs: Set<KeyboardTab> = emptySet(),
    val polyglotScripts: List<Script> = Script.polyglotMembers,

    // — Respuesta —
    val hapticsEnabled: Boolean = true,
    val hapticStrength: Int = 40,
    val keySound: KeySound = KeySound.OFF,
    val soundVolumePercent: Int = 30,
    val longPressDelayMs: Int = 350,
    val showKeyPreview: Boolean = true,

    // — Gestos —
    val spaceSwipeMovesCursor: Boolean = true,
    val backspaceSwipeDeletesWords: Boolean = true,

    // — Escritura —
    val diacriticMode: DiacriticMode = DiacriticMode.COMBINING_AFTER,
    /** Barra rápida de diacríticos sobre las letras (latín, AFI, griego, cirílico, mjedruli, Políglota). */
    val showDiacriticStrip: Boolean = true,
    val normalizeToNfc: Boolean = true,
    val composeHangulSyllables: Boolean = true,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val macrosEnabled: Boolean = true,

    // — Memoria y privacidad —
    /** Recordar la última pestaña de letras usada en cada app. Se puede desactivar. */
    val perAppMemoryEnabled: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val clipboardHistoryLimit: Int = 30,
    val recentsLimit: Int = 40,

    // — Emoji —
    val defaultSkinTone: SkinTone = SkinTone.NONE,
    val hideUnsupportedEmoji: Boolean = false,

    // — Apariencia —
    val themeId: String = DEFAULT_THEME_ID,
) {
    /** Pestañas visibles, en el orden elegido. Nunca está vacía. */
    val visibleTabs: List<KeyboardTab>
        get() = tabOrder.filterNot { it in hiddenTabs }.ifEmpty { listOf(KeyboardTab.LATIN) }

    fun keyHeightDp(landscape: Boolean): Int = if (landscape) keyHeightLandscapeDp else keyHeightPortraitDp

    /** Devuelve una copia con todos los valores dentro de rango y las listas completas y sin duplicados. */
    fun sanitized(): KeyboardSettings {
        val order = (tabOrder.distinct() + KeyboardTab.entries.filterNot { it in tabOrder })
        val hidden = hiddenTabs.toMutableSet().apply {
            // Al menos una pestaña de letras debe quedar visible.
            if (order.filterNot { it in this }.none { it.isLetters }) remove(KeyboardTab.LATIN)
        }
        val polyglot = polyglotScripts.distinct().filter { it.inPolyglot }.ifEmpty { Script.polyglotMembers }
        return copy(
            keyHeightPortraitDp = keyHeightPortraitDp.coerceIn(KEY_HEIGHT_RANGE),
            keyHeightLandscapeDp = keyHeightLandscapeDp.coerceIn(KEY_HEIGHT_RANGE),
            keyGapDp = keyGapDp.coerceIn(0f, 12f),
            keyCornerRadiusDp = keyCornerRadiusDp.coerceIn(0f, 28f),
            labelScale = labelScale.coerceIn(0.6f, 1.6f),
            bottomPaddingDp = bottomPaddingDp.coerceIn(0, 48),
            oneHandedWidthPercent = oneHandedWidthPercent.coerceIn(60, 95),
            floatingWidthPercent = floatingWidthPercent.coerceIn(50, 95),
            floatingOffsetX = floatingOffsetX.takeIf { !it.isNaN() }?.coerceIn(0f, 1f) ?: 0.5f,
            floatingBottomDp = floatingBottomDp.coerceIn(0, FLOATING_MAX_BOTTOM_DP),
            tabOrder = order,
            hiddenTabs = hidden,
            polyglotScripts = polyglot,
            hapticStrength = hapticStrength.coerceIn(1, 100),
            soundVolumePercent = soundVolumePercent.coerceIn(0, 100),
            longPressDelayMs = longPressDelayMs.coerceIn(150, 1000),
            clipboardHistoryLimit = clipboardHistoryLimit.coerceIn(5, 200),
            recentsLimit = recentsLimit.coerceIn(8, 120),
            themeId = themeId.ifBlank { DEFAULT_THEME_ID },
        )
    }

    companion object {
        const val DEFAULT_THEME_ID = "dynamic"
        val KEY_HEIGHT_RANGE = 34..80
        const val FLOATING_MAX_BOTTOM_DP = 320
    }
}
