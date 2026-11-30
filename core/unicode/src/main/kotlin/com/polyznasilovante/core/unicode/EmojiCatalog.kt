package com.polyznasilovante.core.unicode

import com.polyznasilovante.core.model.emoji.EmojiCategory
import com.polyznasilovante.core.model.emoji.EmojiEntry
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.result.map
import com.polyznasilovante.core.model.result.outcomeOf
import com.polyznasilovante.core.model.serialization.PolyJson
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.Normalizer

/** Formato compacto del recurso generado por `tools/gen_emoji.py`. */
@Serializable
private data class EmojiRecord(
    @SerialName("e") val value: String,
    @SerialName("n") val name: String,
    @SerialName("c") val category: EmojiCategory,
    @SerialName("v") val version: Float,
    @SerialName("es") val nameEs: String? = null,
    @SerialName("k") val keywords: List<String> = emptyList(),
    @SerialName("t") val tones: List<String> = emptyList(),
) {
    fun toEntry() = EmojiEntry(
        value = value,
        name = name,
        category = category,
        version = version,
        keywords = keywords,
        skinVariants = tones,
        localName = nameEs,
    )
}

@Serializable
private data class EmojiFile(
    val emojiVersion: String = "",
    val entries: List<EmojiRecord> = emptyList(),
)

/** Catálogo cargado: por categoría, con búsqueda en español e inglés sin tildes. */
class EmojiCatalogData(
    val emojiVersion: String,
    val entries: List<EmojiEntry>,
) {
    val byCategory: Map<EmojiCategory, List<EmojiEntry>> = entries.groupBy { it.category }

    private val byValue: Map<String, EmojiEntry> = buildMap {
        // Ojo: dentro de buildMap, `entries` sería el del propio mapa.
        for (entry in this@EmojiCatalogData.entries) {
            put(entry.value, entry)
            put(entry.value.replace(VS16, ""), entry)
            entry.skinVariants.forEach { put(it, entry) }
        }
    }

    /** Texto de búsqueda precalculado por emoji. */
    private val searchIndex: List<Pair<EmojiEntry, String>> = entries.map { entry ->
        entry to fold(buildString {
            append(entry.localName.orEmpty()).append(' ')
            append(entry.name).append(' ')
            entry.keywords.joinTo(this, " ")
        })
    }

    /** El emoji (o su base, si es una variante de tono). */
    fun find(value: String): EmojiEntry? = byValue[value] ?: byValue[value.replace(VS16, "")]

    /**
     * Búsqueda por palabras: todas deben aparecer (al principio de alguna palabra cuenta más).
     * Insensible a mayúsculas y tildes: «corazon» encuentra «corazón».
     */
    fun search(query: String, limit: Int = 60): List<EmojiEntry> {
        val terms = fold(query).split(' ').filter { it.isNotBlank() }
        if (terms.isEmpty()) return emptyList()
        return searchIndex.asSequence()
            .filter { (_, text) -> terms.all { it in text } }
            .map { (entry, text) ->
                val starts = terms.count { term -> text.startsWith(term) || text.contains(" $term") }
                val nameMatch = fold(entry.localName ?: entry.name).startsWith(terms.first())
                entry to (starts * 2 + if (nameMatch) 3 else 0)
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }

    companion object {
        const val VS16 = "️"

        /** Minúsculas, sin marcas diacríticas y con espacios simples. */
        fun fold(text: String): String =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
                .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
                .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
                .trim()
    }
}

class EmojiCatalog(
    private val classLoader: ClassLoader =
        EmojiCatalog::class.java.classLoader ?: ClassLoader.getSystemClassLoader(),
) {
    @Volatile
    private var cached: EmojiCatalogData? = null

    fun load(): Outcome<EmojiCatalogData> {
        cached?.let { return Outcome.Success(it) }
        val stream = classLoader.getResourceAsStream(RESOURCE)
            ?: return Outcome.Failure(AppError.NotFound("catálogo de emoji"))
        return outcomeOf(mapError = { AppError.Io("$RESOURCE: ${it.message.orEmpty()}") }) {
            stream.use { it.readBytes().decodeToString() }
        }
            .flatMap { PolyJson.decode(EmojiFile.serializer(), it, RESOURCE) }
            .flatMap { file ->
                if (file.entries.isEmpty()) {
                    Outcome.Failure(AppError.Validation(RESOURCE, listOf("no hay emoji")))
                } else {
                    Outcome.Success(file)
                }
            }
            .map { file -> EmojiCatalogData(file.emojiVersion, file.entries.map { it.toEntry() }).also { cached = it } }
    }

    private companion object {
        const val RESOURCE = "unicode/emoji.json"
    }
}
