package com.polyznasilovante.core.model.emoji

import kotlinx.serialization.Serializable

/** Modificadores de tono de piel (Fitzpatrick), U+1F3FB…U+1F3FF. */
@Serializable
enum class SkinTone(val modifier: String?) {
    NONE(null),
    LIGHT("🏻"),
    MEDIUM_LIGHT("🏼"),
    MEDIUM("🏽"),
    MEDIUM_DARK("🏾"),
    DARK("🏿"),
    ;

    /** Posición en [EmojiEntry.skinVariants] (que no incluye [NONE]). */
    val variantIndex: Int get() = ordinal - 1
}

/** Grupos de `emoji-test.txt`, sin el grupo técnico «Component». */
@Serializable
enum class EmojiCategory(val icon: String, val labelEs: String) {
    SMILEYS("😀", "Caras y emociones"),
    PEOPLE("👋", "Personas y cuerpo"),
    ANIMALS("🐻", "Animales y naturaleza"),
    FOOD("🍔", "Comida y bebida"),
    TRAVEL("✈️", "Viajes y lugares"),
    ACTIVITIES("⚽", "Actividades"),
    OBJECTS("💡", "Objetos"),
    SYMBOLS("🔣", "Símbolos"),
    FLAGS("🏁", "Banderas"),
}

/**
 * Un emoji totalmente cualificado.
 *
 * @property value la secuencia que se escribe.
 * @property localName nombre en español (CLDR), si existe.
 * @property skinVariants las 5 variantes de tono en orden LIGHT…DARK, o vacía si no admite tono.
 * @property version versión de Emoji en la que apareció (p. ej. 18.0).
 */
@Serializable
data class EmojiEntry(
    val value: String,
    val name: String,
    val category: EmojiCategory,
    val version: Float,
    val keywords: List<String> = emptyList(),
    val skinVariants: List<String> = emptyList(),
    val localName: String? = null,
) {
    /** Nombre para mostrar: español si lo hay; si no, el oficial en inglés. */
    val displayName: String get() = localName ?: name

    val supportsSkinTone: Boolean get() = skinVariants.size == SkinTone.entries.size - 1

    /** El emoji con el tono pedido, o el base si no admite tonos. */
    fun withTone(tone: SkinTone): String =
        if (tone == SkinTone.NONE || !supportsSkinTone) value else skinVariants.getOrElse(tone.variantIndex) { value }
}
