package com.polyznasilovante.core.model.serialization

import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.outcomeOf
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Configuración JSON única para distribuciones, ajustes, temas y copias de seguridad. */
object PolyJson {

    /** Lectura tolerante: ignora campos desconocidos (compatibilidad hacia delante) y usa los valores por defecto. */
    val reader: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = false
        classDiscriminator = "type"
    }

    /** Escritura compacta para DataStore. */
    val compact: Json = Json(from = reader) {
        encodeDefaults = false
    }

    /** Escritura legible para exportar temas y copias de seguridad. */
    val pretty: Json = Json(from = reader) {
        encodeDefaults = true
        prettyPrint = true
    }

    fun <T> decode(serializer: KSerializer<T>, text: String, source: String): Outcome<T> {
        if (text.isBlank()) return Outcome.Failure(AppError.Parse(source, "el contenido está vacío"))
        return outcomeOf(
            mapError = { error ->
                when (error) {
                    is SerializationException, is IllegalArgumentException ->
                        AppError.Parse(source, error.message?.lineSequence()?.firstOrNull().orEmpty())
                    else -> AppError.Unexpected(error.message.orEmpty())
                }
            },
        ) { reader.decodeFromString(serializer, text) }
    }

    fun <T> encode(serializer: KSerializer<T>, value: T, pretty: Boolean = false): Outcome<String> =
        outcomeOf { (if (pretty) this.pretty else compact).encodeToString(serializer, value) }
}
