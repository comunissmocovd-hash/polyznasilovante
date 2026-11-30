package com.polyznasilovante.core.designsystem

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.polyznasilovante.core.model.theme.KeyFont

/**
 * Fuentes incluidas (Noto, licencia OFL, recortadas con `tools/gen_fonts.py`).
 *
 * - Android 10+: una cadena de respaldo propia (Noto Sans → georgiano → copto → hebreo → árabe →
 *   jamo → matemáticas → símbolos) y, al final, las del sistema. Así se ven los bloques poco comunes.
 * - Android 8–9: Noto Sans recortada; lo que falte lo dibuja el sistema.
 * - Emoji en color COLRv1 (Emoji 18.0) solo en Android 13+, la primera versión que dibuja ese formato.
 */
object PolyFonts {

    private val fallbackChain = intArrayOf(
        R.font.poly_noto_georgian,
        R.font.poly_noto_coptic,
        R.font.poly_noto_hebrew,
        R.font.poly_noto_arabic,
        R.font.poly_noto_kr_jamo,
        R.font.poly_noto_math,
        R.font.poly_noto_symbols,
        R.font.poly_noto_symbols2,
    )

    @Volatile
    private var cachedTypeface: Typeface? = null

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun family(context: Context, resId: Int): android.graphics.fonts.FontFamily =
        android.graphics.fonts.FontFamily.Builder(
            android.graphics.fonts.Font.Builder(context.resources, resId).build(),
        ).build()

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun buildChain(context: Context): Typeface? = runCatching {
        val builder = Typeface.CustomFallbackBuilder(family(context, R.font.poly_noto_sans))
        for (resId in fallbackChain) {
            // Si una fuente no se puede leer, se salta: el resto de la cadena sigue valiendo.
            runCatching { builder.addCustomFallback(family(context, resId)) }
        }
        builder.setSystemFallback("sans-serif").build()
    }.getOrNull()

    /** Familia para los rótulos de las teclas. Nunca falla: en el peor caso, la del sistema. */
    fun keyFamily(context: Context, font: KeyFont): FontFamily = when (font) {
        KeyFont.SERIF -> FontFamily.Serif
        KeyFont.MONOSPACE -> FontFamily.Monospace
        KeyFont.ROUNDED, KeyFont.SYSTEM -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val typeface = cachedTypeface ?: buildChain(context.applicationContext)?.also { cachedTypeface = it }
                typeface?.let { FontFamily(it) } ?: FontFamily.Default
            } else {
                runCatching { FontFamily(Font(R.font.poly_noto_sans)) }.getOrDefault(FontFamily.Default)
            }
        }
    }

    /** Emoji 18.0 incluidos en Android 13+; antes, `null` (se usa EmojiCompat y las fuentes del sistema). */
    val emojiFamily: FontFamily? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) FontFamily(Font(R.font.poly_noto_color_emoji)) else null

    /** Si el dispositivo dibuja los emoji con la fuente incluida (y por tanto todos los de 18.0). */
    val bundledEmojiActive: Boolean get() = emojiFamily != null
}

@Composable
fun rememberKeyFontFamily(font: KeyFont): FontFamily {
    val context = LocalContext.current
    return remember(font, context) { PolyFonts.keyFamily(context, font) }
}

/** Familia de los rótulos de las teclas para todo el teclado. */
val LocalKeyFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
