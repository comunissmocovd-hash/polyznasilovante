package com.polyznasilovante.core.data.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.serialization.PolyJson
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.theme.KeyboardTheme
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import java.io.InputStream
import java.io.OutputStream

/**
 * Serializador genérico de DataStore sobre JSON.
 * Un archivo ilegible lanza [CorruptionException]; el `ReplaceFileCorruptionHandler`
 * configurado en el módulo DI lo sustituye por [defaultValue] en lugar de bloquear el teclado.
 */
class JsonDataStoreSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
    private val sourceName: String,
    private val sanitize: (T) -> T = { it },
) : Serializer<T> {

    override suspend fun readFrom(input: InputStream): T {
        val text = input.readBytes().decodeToString()
        return when (val result = PolyJson.decode(serializer, text, sourceName)) {
            is Outcome.Success -> sanitize(result.value)
            is Outcome.Failure -> throw CorruptionException(result.error.message)
        }
    }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(PolyJson.compact.encodeToString(serializer, t).encodeToByteArray())
    }
}

/** Temas creados o importados por el usuario. */
@Serializable
data class CustomThemes(val themes: List<KeyboardTheme> = emptyList())

internal val SettingsSerializer = JsonDataStoreSerializer(
    serializer = KeyboardSettings.serializer(),
    defaultValue = KeyboardSettings(),
    sourceName = "settings.json",
    sanitize = KeyboardSettings::sanitized,
)

internal val CustomThemesSerializer = JsonDataStoreSerializer(
    serializer = CustomThemes.serializer(),
    defaultValue = CustomThemes(),
    sourceName = "themes.json",
    sanitize = { stored -> CustomThemes(stored.themes.distinctBy { it.id }.map { it.copy(isBuiltIn = false) }) },
)
