package com.polyznasilovante.core.data.policy

import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.theme.KeyboardTheme

/*
 * Reglas de negocio sin dependencias de Android, para poder probarlas en la JVM.
 * Los repositorios las aplican antes de tocar DataStore o Room.
 */

object ClipboardPolicy {
    const val MAX_CHARS = 10_000

    /** Texto que se puede guardar en el historial, o `null` si debe ignorarse. */
    fun acceptOrNull(text: String?, historyEnabled: Boolean, isSensitive: Boolean): String? {
        if (!historyEnabled || isSensitive) return null
        if (text.isNullOrBlank()) return null
        return if (text.length > MAX_CHARS) null else text
    }
}

object MacroPolicy {
    const val MAX_TRIGGER = 24
    const val MAX_EXPANSION = 2_000

    fun validate(macro: TextMacro): Outcome<TextMacro> {
        val problems = buildList {
            if (macro.trigger.isBlank()) add("el atajo está vacío")
            if (macro.trigger.any { it.isWhitespace() }) add("el atajo no puede tener espacios")
            if (macro.trigger.length > MAX_TRIGGER) add("el atajo es demasiado largo (máx. $MAX_TRIGGER)")
            if (macro.expansion.isEmpty()) add("la expansión está vacía")
            if (macro.expansion.length > MAX_EXPANSION) add("la expansión es demasiado larga (máx. $MAX_EXPANSION)")
            if (macro.expansion == macro.trigger) add("la expansión es igual al atajo")
        }
        return if (problems.isEmpty()) Outcome.Success(macro) else Outcome.Failure(AppError.Validation("macro", problems))
    }

    /**
     * Si el texto antes del cursor termina en un atajo activo, devuelve la macro.
     * [beforeCursor] es el texto justo antes del espacio que dispara la expansión.
     */
    fun match(beforeCursor: CharSequence, macros: List<TextMacro>): TextMacro? {
        val lastWord = beforeCursor.takeLastWhile { !it.isWhitespace() }.toString()
        if (lastWord.isEmpty()) return null
        return macros.firstOrNull { it.enabled && it.trigger == lastWord }
    }
}

object ThemePolicy {
    private val ID_PATTERN = Regex("[^a-z0-9_]")

    /** Id estable a partir del nombre, sin chocar con ninguno de [taken]. */
    fun uniqueId(name: String, taken: Set<String>): String {
        val base = name.lowercase().replace(ID_PATTERN, "_").trim('_').take(32).ifEmpty { "tema" }
        val prefixed = "user_$base"
        if (prefixed !in taken) return prefixed
        var n = 2
        while ("${prefixed}_$n" in taken) n++
        return "${prefixed}_$n"
    }

    /** Prepara un tema importado o guardado: nunca se marca como incluido y no pisa ids de otros. */
    fun prepareForSave(theme: KeyboardTheme, builtInIds: Set<String>, otherCustomIds: Set<String>): Outcome<KeyboardTheme> {
        if (theme.name.isBlank()) return Outcome.Failure(AppError.Validation("tema", listOf("el nombre está vacío")))
        val needsNewId = theme.id.isBlank() || theme.id in builtInIds || theme.id in otherCustomIds
        val id = if (needsNewId) uniqueId(theme.name, builtInIds + otherCustomIds) else theme.id
        return Outcome.Success(theme.copy(id = id, isBuiltIn = false))
    }
}

object RecentsPolicy {
    /** Valores que no se guardan como recientes (espacios, controles, vacíos). */
    fun shouldRecord(value: String): Boolean =
        value.isNotBlank() && value.none { Character.getType(it) == Character.CONTROL.toInt() }
}
