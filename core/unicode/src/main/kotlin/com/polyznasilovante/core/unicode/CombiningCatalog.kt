package com.polyznasilovante.core.unicode

import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.result.map
import com.polyznasilovante.core.model.result.outcomeOf
import com.polyznasilovante.core.model.serialization.PolyJson
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Secciones del panel de diacríticos. */
@Serializable
enum class MarkSection(val labelEs: String) {
    ABOVE("Encima"),
    BELOW("Debajo"),
    OVERLAY("Superpuestos"),
    DOUBLE("Dobles"),
    CYRILLIC("Cirílicos"),
    ARABIC("Árabes"),
    OTHER("Otros"),
}

/** Una marca combinante (diacrítico). */
@Serializable
data class CombiningMark(
    @SerialName("cp") val hex: String,
    val name: String,
    /** Clase combinante canónica: 230 = encima, 220 = debajo, 1 = superpuesta… */
    val ccc: Int,
    val block: String,
    val section: MarkSection,
) {
    val codePoint: Int get() = hex.toIntOrNull(16) ?: 0x25CC

    val text: String get() = String(Character.toChars(codePoint))

    /** Para mostrarla sola: sobre un círculo punteado (dos si es doble; tatweel si es árabe). */
    val display: String
        get() = when (section) {
            MarkSection.DOUBLE -> "$DOTTED_CIRCLE$text$DOTTED_CIRCLE"
            else -> DiacriticComposer.displayOf(text)
        }

    val codeLabel: String get() = "U+$hex"

    companion object {
        const val DOTTED_CIRCLE = "◌"
    }
}

@Serializable
private data class CatalogFile(
    val unicodeVersion: String = "",
    val marks: List<CombiningMark> = emptyList(),
)

/** Catálogo listo para el panel: marcas por sección, en orden de punto de código. */
data class CombiningCatalogData(
    val unicodeVersion: String,
    val marks: List<CombiningMark>,
) {
    val bySection: Map<MarkSection, List<CombiningMark>> =
        MarkSection.entries.associateWith { section -> marks.filter { it.section == section } }
            .filterValues { it.isNotEmpty() }

    private val byText: Map<String, CombiningMark> = marks.associateBy { it.text }

    fun find(text: String): CombiningMark? = byText[text]
}

/**
 * Lee el catálogo generado por `tools/gen_unicode.py` (recurso `unicode/combining.json`).
 * Se lee una sola vez; los fallos se devuelven como [Outcome.Failure], nunca como excepción.
 */
class CombiningCatalog(
    private val classLoader: ClassLoader =
        CombiningCatalog::class.java.classLoader ?: ClassLoader.getSystemClassLoader(),
) {
    @Volatile
    private var cached: CombiningCatalogData? = null

    fun load(): Outcome<CombiningCatalogData> {
        cached?.let { return Outcome.Success(it) }
        val stream = classLoader.getResourceAsStream(RESOURCE)
            ?: return Outcome.Failure(AppError.NotFound("catálogo de diacríticos"))
        return outcomeOf(mapError = { AppError.Io("$RESOURCE: ${it.message.orEmpty()}") }) {
            stream.use { it.readBytes().decodeToString() }
        }
            .flatMap { PolyJson.decode(CatalogFile.serializer(), it, RESOURCE) }
            .flatMap { file ->
                if (file.marks.isEmpty()) {
                    Outcome.Failure(AppError.Validation(RESOURCE, listOf("no hay marcas")))
                } else {
                    Outcome.Success(file)
                }
            }
            .map { file -> CombiningCatalogData(file.unicodeVersion, file.marks).also { cached = it } }
    }

    private companion object {
        const val RESOURCE = "unicode/combining.json"
    }
}
