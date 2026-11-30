package com.polyznasilovante.core.model.theme

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.SerializationException

/** Color ARGB de 32 bits. En JSON se escribe como `"#AARRGGBB"` o `"#RRGGBB"`. */
@Serializable(with = ArgbSerializer::class)
@JvmInline
value class Argb(val packed: Long) {
    val alpha: Int get() = ((packed shr 24) and 0xFF).toInt()
    val red: Int get() = ((packed shr 16) and 0xFF).toInt()
    val green: Int get() = ((packed shr 8) and 0xFF).toInt()
    val blue: Int get() = (packed and 0xFF).toInt()

    /** Valor listo para `androidx.compose.ui.graphics.Color(Int)`. */
    val asInt: Int get() = packed.toInt()

    fun toHex(): String = "#" + (packed and 0xFFFFFFFFL).toString(16).uppercase().padStart(8, '0')

    fun withAlpha(alpha: Int): Argb = Argb(((alpha.coerceIn(0, 255).toLong()) shl 24) or (packed and 0xFFFFFFL))

    /** Luminancia relativa WCAG (0 = negro, 1 = blanco). */
    fun luminance(): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue)
    }

    companion object {
        /** `null` si el texto no es un color válido. */
        fun parseOrNull(text: String): Argb? {
            val hex = text.trim().removePrefix("#")
            if (hex.isEmpty() || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
            val value = hex.toLongOrNull(16) ?: return null
            return when (hex.length) {
                6 -> Argb(0xFF000000L or value)
                8 -> Argb(value)
                else -> null
            }
        }
    }
}

/** Contraste WCAG entre dos colores (1…21). 4.5 es el mínimo recomendado para texto. */
fun contrastRatio(a: Argb, b: Argb): Double {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

object ArgbSerializer : KSerializer<Argb> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Argb", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Argb) = encoder.encodeString(value.toHex())
    override fun deserialize(decoder: Decoder): Argb {
        val text = decoder.decodeString()
        return Argb.parseOrNull(text) ?: throw SerializationException("Color no válido: \"$text\"")
    }
}

@Serializable
data class ThemeColors(
    val background: Argb,
    val key: Argb,
    val keyPressed: Argb,
    val functionKey: Argb,
    val accentKey: Argb,
    val label: Argb,
    val functionLabel: Argb,
    val accentLabel: Argb,
    val hint: Argb,
    val popupBackground: Argb,
    val popupLabel: Argb,
    val border: Argb,
    val tabSelected: Argb,
)

@Serializable
sealed interface ThemeBackground {
    @Serializable
    @SerialName("solid")
    data object Solid : ThemeBackground

    @Serializable
    @SerialName("gradient")
    data class Gradient(val start: Argb, val end: Argb, val angleDegrees: Int = 90) : ThemeBackground

    /** Imagen elegida por el usuario. [uri] es un `content://` con permiso persistente. */
    @Serializable
    @SerialName("image")
    data class Image(
        val uri: String,
        val blurRadiusDp: Int = 0,
        val dimPercent: Int = 30,
    ) : ThemeBackground
}

/**
 * Fuente de los rótulos. SYSTEM usa la cadena Noto incluida (cubre todos los bloques del teclado)
 * con las fuentes del sistema como respaldo; SERIF y MONOSPACE usan las del sistema.
 */
@Serializable
enum class KeyFont { SYSTEM, SERIF, MONOSPACE, ROUNDED }

@Serializable
enum class KeyShape { ROUNDED, SQUARE, PILL, FLAT }

/**
 * Tema del teclado.
 * Con [useDynamicColor] los colores se generan desde el fondo de pantalla (Android 12+);
 * [colors] queda como respaldo en versiones anteriores.
 */
@Serializable
data class KeyboardTheme(
    val id: String,
    val name: String,
    val colors: ThemeColors,
    val useDynamicColor: Boolean = false,
    val darkVariant: Boolean = true,
    val background: ThemeBackground = ThemeBackground.Solid,
    val keyShape: KeyShape = KeyShape.ROUNDED,
    val keyBorders: Boolean = false,
    val keyShadows: Boolean = true,
    val font: KeyFont = KeyFont.SYSTEM,
    val isBuiltIn: Boolean = false,
) {
    /** Problemas de legibilidad (contraste insuficiente), para avisar en el editor. */
    fun contrastWarnings(minimum: Double = 4.5): List<String> = buildList {
        if (contrastRatio(colors.label, colors.key) < minimum) add("Rótulos sobre teclas")
        if (contrastRatio(colors.functionLabel, colors.functionKey) < minimum) add("Rótulos sobre teclas de función")
        if (contrastRatio(colors.accentLabel, colors.accentKey) < minimum) add("Rótulos sobre la tecla de acento")
        if (contrastRatio(colors.popupLabel, colors.popupBackground) < minimum) add("Texto de las variantes")
    }
}
