package com.polyznasilovante.ime.android

import android.content.Context
import android.graphics.Paint
import android.os.Build
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import com.polyznasilovante.core.designsystem.PolyFonts

/**
 * Emoji en todas las versiones:
 * - Android 13+: la fuente Noto Color Emoji incluida (COLRv1, Emoji 18.0) dibuja todo.
 * - Android 8–12: EmojiCompat con su fuente empaquetada completa lo que el sistema no tenga.
 *   Los emoji más nuevos que esa fuente pueden verse como cajas; la opción
 *   «Ocultar emoji no compatibles» los quita del panel.
 */
object EmojiSupport {

    private val paint = Paint()

    fun init(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        runCatching {
            if (!EmojiCompat.isConfigured()) {
                // Constructor de un parámetro: existe en todas las versiones de emoji2-bundled.
                @Suppress("DEPRECATION")
                val config = BundledEmojiCompatConfig(context.applicationContext)
                EmojiCompat.init(config.setReplaceAll(false))
            }
        }
    }

    /** Si el emoji se verá bien en este dispositivo. Nunca lanza. */
    fun canShow(emoji: String): Boolean {
        if (PolyFonts.bundledEmojiActive) return true
        if (runCatching { paint.hasGlyph(emoji) }.getOrDefault(false)) return true
        return runCatching {
            EmojiCompat.isConfigured() &&
                EmojiCompat.get().loadState == EmojiCompat.LOAD_STATE_SUCCEEDED &&
                EmojiCompat.get().getEmojiMatch(emoji, Int.MAX_VALUE) == EmojiCompat.EMOJI_SUPPORTED
        }.getOrDefault(false)
    }
}
