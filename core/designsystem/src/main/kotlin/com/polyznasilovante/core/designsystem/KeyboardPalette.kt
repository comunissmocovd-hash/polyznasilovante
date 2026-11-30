package com.polyznasilovante.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.polyznasilovante.core.model.theme.Argb
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.core.model.theme.ThemeBackground
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import com.polyznasilovante.core.model.theme.BuiltInThemes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Colores ya resueltos (tema propio o Material You) que usa cada tecla. */
@Immutable
data class KeyboardPalette(
    val background: Color,
    val key: Color,
    val keyPressed: Color,
    val functionKey: Color,
    val accentKey: Color,
    val label: Color,
    val functionLabel: Color,
    val accentLabel: Color,
    val hint: Color,
    val popupBackground: Color,
    val popupLabel: Color,
    val border: Color,
    val tabSelected: Color,
    val isDark: Boolean,
)

fun Argb.toColor(): Color = Color(asInt)

fun KeyboardTheme.staticPalette(): KeyboardPalette = KeyboardPalette(
    background = colors.background.toColor(),
    key = colors.key.toColor(),
    keyPressed = colors.keyPressed.toColor(),
    functionKey = colors.functionKey.toColor(),
    accentKey = colors.accentKey.toColor(),
    label = colors.label.toColor(),
    functionLabel = colors.functionLabel.toColor(),
    accentLabel = colors.accentLabel.toColor(),
    hint = colors.hint.toColor(),
    popupBackground = colors.popupBackground.toColor(),
    popupLabel = colors.popupLabel.toColor(),
    border = colors.border.toColor(),
    tabSelected = colors.tabSelected.toColor(),
    isDark = darkVariant,
)

fun ColorScheme.toKeyboardPalette(dark: Boolean): KeyboardPalette = KeyboardPalette(
    background = surfaceContainer,
    key = surfaceContainerHighest,
    keyPressed = surfaceVariant,
    functionKey = surfaceContainerHigh,
    accentKey = primary,
    label = onSurface,
    functionLabel = onSurfaceVariant,
    accentLabel = onPrimary,
    hint = onSurfaceVariant.copy(alpha = 0.75f),
    popupBackground = surfaceBright,
    popupLabel = onSurface,
    border = outlineVariant,
    tabSelected = primary,
    isDark = dark,
)

/** Paleta para el tema: Material You en Android 12+ si el tema lo pide; si no, sus colores. */
@Composable
fun rememberKeyboardPalette(theme: KeyboardTheme): KeyboardPalette {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    return remember(theme, dark) {
        if (theme.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            scheme.toKeyboardPalette(dark)
        } else {
            theme.staticPalette()
        }
    }
}

/** Pincel del degradado ajustado al tamaño real del teclado. */
fun ThemeBackground.Gradient.brushFor(size: Size): Brush {
    val radians = Math.toRadians(angleDegrees.toDouble())
    val dx = cos(radians).toFloat()
    val dy = sin(radians).toFloat()
    val half = (abs(dx) * size.width + abs(dy) * size.height) / 2f
    val center = size.center
    return Brush.linearGradient(
        colors = listOf(start.toColor(), end.toColor()),
        start = Offset(center.x - dx * half, center.y - dy * half),
        end = Offset(center.x + dx * half, center.y + dy * half),
    )
}

/** Por defecto, los colores de respaldo del tema dinámico (nunca falla). */
val LocalKeyboardPalette = staticCompositionLocalOf { BuiltInThemes.Dynamic.staticPalette() }
