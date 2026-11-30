package com.polyznasilovante.core.model.theme

import com.polyznasilovante.core.model.settings.KeyboardSettings

/** Temas incluidos. Los ids son estables: no cambiarlos o se perderá la elección del usuario. */
object BuiltInThemes {

    private fun c(hex: Long) = Argb(hex)

    val Dynamic = KeyboardTheme(
        id = KeyboardSettings.DEFAULT_THEME_ID,
        name = "Dinámico (Material You)",
        useDynamicColor = true,
        isBuiltIn = true,
        colors = ThemeColors(
            background = c(0xFF1B1B21), key = c(0xFF2E2F38), keyPressed = c(0xFF464857),
            functionKey = c(0xFF24252D), accentKey = c(0xFFB9C3FF), label = c(0xFFE4E1EA),
            functionLabel = c(0xFFC6C5D0), accentLabel = c(0xFF1F2B61), hint = c(0xFF9A99A6),
            popupBackground = c(0xFF3A3B47), popupLabel = c(0xFFF2EFF7), border = c(0xFF46464F),
            tabSelected = c(0xFFB9C3FF),
        ),
    )

    val Midnight = KeyboardTheme(
        id = "midnight", name = "Medianoche", isBuiltIn = true,
        colors = ThemeColors(
            background = c(0xFF0F1220), key = c(0xFF1C2136), keyPressed = c(0xFF2C3352),
            functionKey = c(0xFF151A2C), accentKey = c(0xFF7AA2F7), label = c(0xFFE6E9F5),
            functionLabel = c(0xFFAAB1CF), accentLabel = c(0xFF0F1220), hint = c(0xFF7F88AA),
            popupBackground = c(0xFF262C45), popupLabel = c(0xFFF2F4FB), border = c(0xFF2A3050),
            tabSelected = c(0xFF7AA2F7),
        ),
    )

    val Paper = KeyboardTheme(
        id = "paper", name = "Papel", darkVariant = false, isBuiltIn = true, keyShadows = false, keyBorders = true,
        colors = ThemeColors(
            background = c(0xFFF4F1EA), key = c(0xFFFFFFFF), keyPressed = c(0xFFE3DED2),
            functionKey = c(0xFFE9E4D9), accentKey = c(0xFF3D5A80), label = c(0xFF1E1E1E),
            functionLabel = c(0xFF3A3A3A), accentLabel = c(0xFFFFFFFF), hint = c(0xFF6E6A62),
            popupBackground = c(0xFFFFFFFF), popupLabel = c(0xFF1E1E1E), border = c(0xFFD3CDBF),
            tabSelected = c(0xFF3D5A80),
        ),
    )

    /** Inspirado en manuscritos: sepia y tinta ferrogálica. */
    val Codex = KeyboardTheme(
        id = "codex", name = "Códice", darkVariant = false, isBuiltIn = true, font = KeyFont.SERIF,
        colors = ThemeColors(
            background = c(0xFFE8DCC2), key = c(0xFFF6EEDB), keyPressed = c(0xFFDCCBA6),
            functionKey = c(0xFFDDCFB0), accentKey = c(0xFF8B2E1F), label = c(0xFF2B1D12),
            functionLabel = c(0xFF4A3524), accentLabel = c(0xFFFBF4E4), hint = c(0xFF6B5640),
            popupBackground = c(0xFFF6EEDB), popupLabel = c(0xFF2B1D12), border = c(0xFFC4B08A),
            tabSelected = c(0xFF8B2E1F),
        ),
    )

    /** Negro puro para pantallas OLED. */
    val Amoled = KeyboardTheme(
        id = "amoled", name = "AMOLED", isBuiltIn = true, keyShadows = false, keyShape = KeyShape.FLAT,
        colors = ThemeColors(
            background = c(0xFF000000), key = c(0xFF101010), keyPressed = c(0xFF2A2A2A),
            functionKey = c(0xFF0A0A0A), accentKey = c(0xFF00E5A8), label = c(0xFFF5F5F5),
            functionLabel = c(0xFFBDBDBD), accentLabel = c(0xFF000000), hint = c(0xFF8A8A8A),
            popupBackground = c(0xFF1C1C1C), popupLabel = c(0xFFFFFFFF), border = c(0xFF222222),
            tabSelected = c(0xFF00E5A8),
        ),
    )

    /** Oro y púrpura bizantinos. */
    val Byzantium = KeyboardTheme(
        id = "byzantium", name = "Bizancio", isBuiltIn = true,
        background = ThemeBackground.Gradient(start = c(0xFF2A0F2E), end = c(0xFF4A1942), angleDegrees = 120),
        colors = ThemeColors(
            background = c(0xFF2A0F2E), key = c(0xFF3D1C40), keyPressed = c(0xFF5A2D5C),
            functionKey = c(0xFF331735), accentKey = c(0xFFE0B54A), label = c(0xFFF7EBD3),
            functionLabel = c(0xFFE2CFA9), accentLabel = c(0xFF2A0F2E), hint = c(0xFFC7A86B),
            popupBackground = c(0xFF4A2550), popupLabel = c(0xFFFFF4DC), border = c(0xFF6A3A6C),
            tabSelected = c(0xFFE0B54A),
        ),
    )

    val all: List<KeyboardTheme> = listOf(Dynamic, Midnight, Paper, Codex, Amoled, Byzantium)

    fun byId(id: String?): KeyboardTheme? = all.firstOrNull { it.id == id }
}
