package com.polyznasilovante.core.data.backup

import com.polyznasilovante.core.data.policy.MacroPolicy
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.serialization.PolyJson
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.theme.KeyboardTheme
import kotlinx.serialization.Serializable

/**
 * Copia de seguridad: ajustes, temas propios, distribuciones editadas y macros.
 * No incluye la memoria por app, el portapapeles ni los recientes (son datos de uso, no de configuración).
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = CURRENT_VERSION,
    val createdAtMillis: Long = 0,
    val settings: KeyboardSettings = KeyboardSettings(),
    val themes: List<KeyboardTheme> = emptyList(),
    val layouts: List<KeyboardLayout> = emptyList(),
    val macros: List<TextMacro> = emptyList(),
) {
    companion object {
        const val FORMAT = "polyznasilovante-backup"
        const val CURRENT_VERSION = 1
    }
}

/** Lo que se puede aplicar de una copia y lo que se descarta, con el motivo. */
data class BackupPlan(
    val settings: KeyboardSettings,
    val themes: List<KeyboardTheme>,
    val layouts: List<KeyboardLayout>,
    val macros: List<TextMacro>,
    val skipped: List<String>,
)

/** Resultado de una importación, para mostrarlo al usuario. */
data class BackupReport(
    val themes: Int,
    val layouts: Int,
    val macros: Int,
    val skipped: List<String>,
) {
    val summary: String
        get() = buildString {
            append("Importados: $themes temas, $layouts distribuciones, $macros macros")
            if (skipped.isNotEmpty()) append(" · ${skipped.size} elementos descartados")
        }
}

object BackupCodec {

    fun encode(file: BackupFile): Outcome<String> = PolyJson.encode(BackupFile.serializer(), file, pretty = true)

    fun decode(text: String): Outcome<BackupFile> =
        PolyJson.decode(BackupFile.serializer(), text, "copia de seguridad").flatMap { file ->
            when {
                file.format != BackupFile.FORMAT ->
                    Outcome.Failure(AppError.Validation("copia de seguridad", listOf("no es una copia de Polyznasilovante")))
                file.version > BackupFile.CURRENT_VERSION ->
                    Outcome.Failure(
                        AppError.Validation("copia de seguridad", listOf("es de una versión más nueva de la app (${file.version}); actualiza antes de importarla")),
                    )
                else -> Outcome.Success(file)
            }
        }

    /** Valida cada elemento por separado: uno roto no impide importar el resto. */
    fun plan(file: BackupFile, bundledLayoutIds: Set<String>): BackupPlan {
        val skipped = mutableListOf<String>()
        val themes = file.themes.filter { theme ->
            val ok = theme.name.isNotBlank() && !theme.isBuiltIn
            if (!ok) skipped += "Tema «${theme.name.ifBlank { theme.id }}»: incluido o sin nombre"
            ok
        }.distinctBy { it.id }
        val layouts = file.layouts.filter { layout ->
            when {
                layout.id !in bundledLayoutIds -> {
                    skipped += "Distribución «${layout.id}»: no existe en esta versión"
                    false
                }
                LayoutValidator.validate(layout) is Outcome.Failure -> {
                    skipped += "Distribución «${layout.id}»: no es válida"
                    false
                }
                else -> true
            }
        }.distinctBy { it.id }
        val macros = file.macros.filter { macro ->
            val ok = MacroPolicy.validate(macro) is Outcome.Success
            if (!ok) skipped += "Macro «${macro.trigger}»: no es válida"
            ok
        }.distinctBy { it.trigger }
        return BackupPlan(file.settings.sanitized(), themes, layouts, macros, skipped)
    }
}
