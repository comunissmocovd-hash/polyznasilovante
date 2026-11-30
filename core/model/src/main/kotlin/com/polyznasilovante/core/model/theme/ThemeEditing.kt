package com.polyznasilovante.core.model.theme

/** Cada color editable de un tema, con su nombre en el editor. */
enum class ColorRole(val labelEs: String) {
    BACKGROUND("Fondo"),
    KEY("Tecla"),
    KEY_PRESSED("Tecla pulsada"),
    FUNCTION_KEY("Tecla de función"),
    ACCENT_KEY("Tecla de acento (Intro)"),
    LABEL("Rótulo"),
    FUNCTION_LABEL("Rótulo de función"),
    ACCENT_LABEL("Rótulo de acento"),
    HINT("Pista de esquina"),
    POPUP_BACKGROUND("Fondo de variantes"),
    POPUP_LABEL("Texto de variantes"),
    BORDER("Borde"),
    TAB_SELECTED("Pestaña elegida"),
}

fun ThemeColors.get(role: ColorRole): Argb = when (role) {
    ColorRole.BACKGROUND -> background
    ColorRole.KEY -> key
    ColorRole.KEY_PRESSED -> keyPressed
    ColorRole.FUNCTION_KEY -> functionKey
    ColorRole.ACCENT_KEY -> accentKey
    ColorRole.LABEL -> label
    ColorRole.FUNCTION_LABEL -> functionLabel
    ColorRole.ACCENT_LABEL -> accentLabel
    ColorRole.HINT -> hint
    ColorRole.POPUP_BACKGROUND -> popupBackground
    ColorRole.POPUP_LABEL -> popupLabel
    ColorRole.BORDER -> border
    ColorRole.TAB_SELECTED -> tabSelected
}

fun ThemeColors.with(role: ColorRole, color: Argb): ThemeColors = when (role) {
    ColorRole.BACKGROUND -> copy(background = color)
    ColorRole.KEY -> copy(key = color)
    ColorRole.KEY_PRESSED -> copy(keyPressed = color)
    ColorRole.FUNCTION_KEY -> copy(functionKey = color)
    ColorRole.ACCENT_KEY -> copy(accentKey = color)
    ColorRole.LABEL -> copy(label = color)
    ColorRole.FUNCTION_LABEL -> copy(functionLabel = color)
    ColorRole.ACCENT_LABEL -> copy(accentLabel = color)
    ColorRole.HINT -> copy(hint = color)
    ColorRole.POPUP_BACKGROUND -> copy(popupBackground = color)
    ColorRole.POPUP_LABEL -> copy(popupLabel = color)
    ColorRole.BORDER -> copy(border = color)
    ColorRole.TAB_SELECTED -> copy(tabSelected = color)
}

/** Copia editable de un tema (incluido o propio): nuevo id vacío para que se asigne al guardar. */
fun KeyboardTheme.duplicate(newName: String = "$name (copia)"): KeyboardTheme =
    copy(id = "", name = newName, isBuiltIn = false, useDynamicColor = false)

/**
 * Elige el color de rótulo con más contraste (casi negro o casi blanco) para un fondo dado.
 * Útil para «arreglar contraste» en el editor.
 */
fun Argb.bestLabel(): Argb {
    val dark = Argb(0xFF141414)
    val light = Argb(0xFFF7F7F7)
    return if (contrastRatio(dark, this) >= contrastRatio(light, this)) dark else light
}

/** Corrige los pares rótulo/fondo con contraste insuficiente. */
fun KeyboardTheme.fixContrast(minimum: Double = 4.5): KeyboardTheme {
    var c = colors
    fun fix(label: ColorRole, surface: ColorRole) {
        if (contrastRatio(c.get(label), c.get(surface)) < minimum) c = c.with(label, c.get(surface).bestLabel())
    }
    fix(ColorRole.LABEL, ColorRole.KEY)
    fix(ColorRole.FUNCTION_LABEL, ColorRole.FUNCTION_KEY)
    fix(ColorRole.ACCENT_LABEL, ColorRole.ACCENT_KEY)
    fix(ColorRole.POPUP_LABEL, ColorRole.POPUP_BACKGROUND)
    return copy(colors = c)
}

/** HSV ↔ ARGB para el selector de color. Tono 0–360, saturación y valor 0–1. */
data class Hsv(val hue: Float, val saturation: Float, val value: Float, val alpha: Int = 255)

fun Argb.toHsv(): Hsv {
    val r = red / 255f
    val g = green / 255f
    val b = blue / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta).mod(6f))
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    return Hsv(hue, if (max == 0f) 0f else delta / max, max, alpha)
}

fun Hsv.toArgb(): Argb {
    val h = hue.mod(360f)
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1 - kotlin.math.abs((h / 60f).mod(2f) - 1))
    val m = v - c
    val (r, g, b) = when {
        h < 60 -> Triple(c, x, 0f)
        h < 120 -> Triple(x, c, 0f)
        h < 180 -> Triple(0f, c, x)
        h < 240 -> Triple(0f, x, c)
        h < 300 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    fun channel(f: Float) = ((f + m) * 255f).toInt().coerceIn(0, 255).toLong()
    return Argb((alpha.coerceIn(0, 255).toLong() shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b))
}
