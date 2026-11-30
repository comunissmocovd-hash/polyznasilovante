package com.polyznasilovante.core.data.repository

import com.polyznasilovante.core.data.backup.BackupCodec
import com.polyznasilovante.core.data.backup.BackupFile
import com.polyznasilovante.core.data.backup.BackupReport
import com.polyznasilovante.core.data.util.Clock
import com.polyznasilovante.core.layouts.LayoutIndex
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.result.map
import com.polyznasilovante.core.model.result.outcomeOf
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

interface BackupRepository {
    /** JSON con toda la configuración. */
    suspend fun export(): Outcome<String>

    /** Aplica una copia. Los elementos inválidos se descartan y se informan; el resto se importa. */
    suspend fun import(json: String): Outcome<BackupReport>
}

@Singleton
class DefaultBackupRepository @Inject constructor(
    private val settings: SettingsRepository,
    private val themes: ThemeRepository,
    private val layouts: LayoutRepository,
    private val macros: MacroRepository,
    private val clock: Clock,
) : BackupRepository {

    override suspend fun export(): Outcome<String> = outcomeOf {
        val customIds = layouts.customizedIds.first()
        BackupFile(
            createdAtMillis = clock.nowMillis(),
            settings = settings.settings.first(),
            themes = themes.themes.first().filterNot { it.isBuiltIn },
            layouts = customIds.sorted().map { layouts.observe(it).first() }.filter { !it.isFallback }.map { it.layout },
            macros = macros.macros.first(),
        )
    }.flatMap(BackupCodec::encode)

    override suspend fun import(json: String): Outcome<BackupReport> =
        BackupCodec.decode(json).flatMap { file ->
            val plan = BackupCodec.plan(file, LayoutIndex.bundled.toSet())
            val skipped = plan.skipped.toMutableList()

            // Temas: al guardar pueden recibir otro id si chocan; se recuerda para el tema activo.
            val idMap = mutableMapOf<String, String>()
            var themeCount = 0
            for (theme in plan.themes) {
                when (val saved = themes.save(theme)) {
                    is Outcome.Success -> { idMap[theme.id] = saved.value.id; themeCount++ }
                    is Outcome.Failure -> skipped += "Tema «${theme.name}»: ${saved.error.message}"
                }
            }
            var layoutCount = 0
            for (layout in plan.layouts) {
                when (val saved = layouts.saveUserLayout(layout)) {
                    is Outcome.Success -> layoutCount++
                    is Outcome.Failure -> skipped += "Distribución «${layout.id}»: ${saved.error.message}"
                }
            }
            var macroCount = 0
            for (macro in plan.macros) {
                when (val saved = macros.save(macro)) {
                    is Outcome.Success -> macroCount++
                    is Outcome.Failure -> skipped += "Macro «${macro.trigger}»: ${saved.error.message}"
                }
            }
            val imported = plan.settings.let { s -> s.copy(themeId = idMap[s.themeId] ?: s.themeId) }
            settings.update { imported }.map { BackupReport(themeCount, layoutCount, macroCount, skipped) }
        }
}
