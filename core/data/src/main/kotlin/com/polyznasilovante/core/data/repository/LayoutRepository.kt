package com.polyznasilovante.core.data.repository

import com.polyznasilovante.core.data.db.UserLayoutDao
import com.polyznasilovante.core.data.db.UserLayoutEntity
import com.polyznasilovante.core.data.util.Clock
import com.polyznasilovante.core.data.util.IoDispatcher
import com.polyznasilovante.core.layouts.LayoutLoader
import com.polyznasilovante.core.layouts.LoadedLayout
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.result.map
import com.polyznasilovante.core.model.serialization.PolyJson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

interface LayoutRepository {
    /**
     * Distribución efectiva: la del usuario si existe y es válida; si no, la incluida;
     * si tampoco, la de respaldo. [LoadedLayout.problem] explica cualquier sustitución.
     */
    fun observe(id: String): Flow<LoadedLayout>

    /** La incluida en la app, sin cambios del usuario. */
    suspend fun bundled(id: String): LoadedLayout

    val customizedIds: Flow<Set<String>>

    suspend fun saveUserLayout(layout: KeyboardLayout): Outcome<KeyboardLayout>

    suspend fun resetUserLayout(id: String): Outcome<Unit>
}

@Singleton
class DefaultLayoutRepository @Inject constructor(
    private val loader: LayoutLoader,
    private val dao: UserLayoutDao,
    private val clock: Clock,
    @IoDispatcher private val io: CoroutineDispatcher,
) : LayoutRepository {

    /** Las incluidas no cambian en tiempo de ejecución: se leen una vez. */
    private val bundledCache = ConcurrentHashMap<String, LoadedLayout>()

    override fun observe(id: String): Flow<LoadedLayout> =
        dao.observe(id)
            .map { entity ->
                if (entity == null) {
                    bundled(id)
                } else {
                    when (val parsed = loader.parse(entity.json, sourceName = "personalizada:$id", expectedId = id)) {
                        is Outcome.Success -> LoadedLayout(parsed.value)
                        // La personalizada está rota: se usa la incluida y se informa del motivo.
                        is Outcome.Failure -> bundled(id).copy(problem = parsed.error)
                    }
                }
            }
            .catch { emit(bundled(id)) }
            .flowOn(io)

    override suspend fun bundled(id: String): LoadedLayout =
        bundledCache[id] ?: withContext(io) {
            loader.loadOrFallback(id).also { loaded ->
                // Los fallos no se guardan en caché para poder reintentar.
                if (!loaded.isFallback) bundledCache[id] = loaded
            }
        }

    override val customizedIds: Flow<Set<String>> = dao.observeIds().map { it.toSet() }

    override suspend fun saveUserLayout(layout: KeyboardLayout): Outcome<KeyboardLayout> =
        LayoutValidator.validate(layout)
            .flatMap { valid -> PolyJson.encode(KeyboardLayout.serializer(), valid).map { valid to it } }
            .flatMap { (valid, json) ->
                storageOutcome {
                    dao.upsert(UserLayoutEntity(id = valid.id, json = json, updatedAtMillis = clock.nowMillis()))
                    valid
                }
            }

    override suspend fun resetUserLayout(id: String): Outcome<Unit> = storageOutcome { dao.delete(id) }
}
