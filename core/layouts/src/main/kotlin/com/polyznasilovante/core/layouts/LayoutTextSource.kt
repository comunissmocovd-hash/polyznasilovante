package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.outcomeOf

/** De dónde sale el texto JSON de una distribución. */
fun interface LayoutTextSource {
    fun read(id: String): Outcome<String>
}

/** Solo ids sencillos: evita rutas como `../../algo`. */
internal val LAYOUT_ID_PATTERN = Regex("^[a-z0-9_]{1,48}$")

/**
 * Lee las distribuciones incluidas en el módulo (`src/main/resources/layouts/<id>.json`).
 * Funciona igual en la JVM de los tests y en Android, donde los recursos Java van dentro del APK.
 */
class ClasspathLayoutSource(
    private val directory: String = "layouts",
    private val classLoader: ClassLoader =
        ClasspathLayoutSource::class.java.classLoader ?: ClassLoader.getSystemClassLoader(),
) : LayoutTextSource {

    override fun read(id: String): Outcome<String> {
        if (!LAYOUT_ID_PATTERN.matches(id)) {
            return Outcome.Failure(AppError.NotFound("distribución con id no válido «$id»"))
        }
        val path = "$directory/$id.json"
        val stream = classLoader.getResourceAsStream(path)
            ?: return Outcome.Failure(AppError.NotFound("distribución «$id»"))
        return outcomeOf(mapError = { AppError.Io("$path: ${it.message.orEmpty()}") }) {
            stream.use { it.readBytes().decodeToString() }
        }
    }

    fun exists(id: String): Boolean =
        LAYOUT_ID_PATTERN.matches(id) && classLoader.getResource("$directory/$id.json") != null
}
