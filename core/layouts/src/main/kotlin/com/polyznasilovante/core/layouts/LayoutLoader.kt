package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.serialization.PolyJson
import com.polyznasilovante.core.model.tab.KeyboardTab
import com.polyznasilovante.core.model.tab.SymbolSection

/**
 * Distribución lista para pintar. Si [problem] no es `null`, es la de respaldo
 * y la interfaz debe mostrar un aviso discreto (el teclado sigue funcionando).
 */
data class LoadedLayout(
    val layout: KeyboardLayout,
    val problem: AppError? = null,
) {
    val isFallback: Boolean get() = problem != null
}

/** Lee → decodifica → comprueba el id → valida. Nunca lanza excepciones. */
class LayoutLoader(
    private val source: LayoutTextSource = ClasspathLayoutSource(),
) {

    fun load(id: String): Outcome<KeyboardLayout> =
        source.read(id).flatMap { text -> parse(text, sourceName = "$id.json", expectedId = id) }

    /** Como [load], pero si falla devuelve la distribución de respaldo junto con el error. */
    fun loadOrFallback(id: String): LoadedLayout = when (val result = load(id)) {
        is Outcome.Success -> LoadedLayout(result.value)
        is Outcome.Failure -> LoadedLayout(FallbackLayouts.forId(id), result.error)
    }

    /** También sirve para distribuciones editadas por el usuario o importadas. */
    fun parse(text: String, sourceName: String, expectedId: String? = null): Outcome<KeyboardLayout> =
        PolyJson.decode(KeyboardLayout.serializer(), text, sourceName)
            .flatMap { layout ->
                if (expectedId != null && layout.id != expectedId) {
                    Outcome.Failure(
                        AppError.Validation(sourceName, listOf("el id interno «${layout.id}» no coincide con «$expectedId»")),
                    )
                } else {
                    Outcome.Success(layout)
                }
            }
            .flatMap(LayoutValidator::validate)
}

/** Ids de todas las distribuciones que incluye la app. */
object LayoutIndex {
    val bundled: List<String> =
        (KeyboardTab.entries.mapNotNull { it.layoutId } + SymbolSection.entries.map { it.layoutId }).distinct()
}
