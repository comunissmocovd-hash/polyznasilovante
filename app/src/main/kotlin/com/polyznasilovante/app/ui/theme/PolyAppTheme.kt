package com.polyznasilovante.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightFallback = lightColorScheme(primary = Color(0xFF4A2550), secondary = Color(0xFF8B6A1E), tertiary = Color(0xFF3D5A80))
private val DarkFallback = darkColorScheme(primary = Color(0xFFE0B54A), secondary = Color(0xFFD7BDE2), tertiary = Color(0xFF9DB8E0))

/** Tema Material 3 del hub: Material You en Android 12+, oro y púrpura «Bizancio» antes. */
@Composable
fun PolyAppTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkFallback
        else -> LightFallback
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
