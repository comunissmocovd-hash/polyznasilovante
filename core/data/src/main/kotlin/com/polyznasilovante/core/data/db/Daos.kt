package com.polyznasilovante.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.polyznasilovante.core.model.content.RecentPanel
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecentDao {

    @Query("SELECT * FROM recents WHERE panel = :panel ORDER BY lastUsedMillis DESC LIMIT :limit")
    abstract fun observe(panel: RecentPanel, limit: Int): Flow<List<RecentEntity>>

    @Query("SELECT * FROM recents WHERE panel = :panel AND value = :value LIMIT 1")
    abstract suspend fun find(panel: RecentPanel, value: String): RecentEntity?

    @Upsert
    abstract suspend fun upsert(entity: RecentEntity)

    @Query(
        """
        DELETE FROM recents WHERE panel = :panel AND value NOT IN (
            SELECT value FROM recents WHERE panel = :panel ORDER BY lastUsedMillis DESC LIMIT :keep
        )
        """,
    )
    abstract suspend fun trim(panel: RecentPanel, keep: Int)

    @Query("DELETE FROM recents WHERE panel = :panel AND value = :value")
    abstract suspend fun delete(panel: RecentPanel, value: String)

    @Query("DELETE FROM recents WHERE panel = :panel")
    abstract suspend fun clear(panel: RecentPanel)

    /** Sube el elemento al principio, cuenta el uso y recorta al límite, todo en una transacción. */
    @Transaction
    open suspend fun record(panel: RecentPanel, value: String, now: Long, keep: Int) {
        val existing = find(panel, value)
        upsert(
            existing?.copy(lastUsedMillis = now, useCount = existing.useCount + 1)
                ?: RecentEntity(panel, value, now, useCount = 1),
        )
        trim(panel, keep)
    }
}

@Dao
abstract class ClipDao {

    @Query("SELECT * FROM clips ORDER BY pinned DESC, createdAtMillis DESC")
    abstract fun observeAll(): Flow<List<ClipEntity>>

    @Query("SELECT * FROM clips WHERE text = :text LIMIT 1")
    abstract suspend fun findByText(text: String): ClipEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(entity: ClipEntity): Long

    @Query("UPDATE clips SET createdAtMillis = :now WHERE id = :id")
    abstract suspend fun touch(id: Long, now: Long)

    @Query("UPDATE clips SET pinned = :pinned WHERE id = :id")
    abstract suspend fun setPinned(id: Long, pinned: Boolean): Int

    @Query("DELETE FROM clips WHERE id = :id")
    abstract suspend fun delete(id: Long): Int

    @Query(
        """
        DELETE FROM clips WHERE pinned = 0 AND id NOT IN (
            SELECT id FROM clips WHERE pinned = 0 ORDER BY createdAtMillis DESC LIMIT :keep
        )
        """,
    )
    abstract suspend fun trimUnpinned(keep: Int)

    @Query("DELETE FROM clips WHERE pinned = 0")
    abstract suspend fun clearUnpinned()

    @Query("DELETE FROM clips")
    abstract suspend fun clearAll()

    /** Añade sin duplicar: si el texto ya existe, solo lo sube arriba. */
    @Transaction
    open suspend fun add(text: String, now: Long, keep: Int) {
        val existing = findByText(text)
        if (existing != null) touch(existing.id, now) else insert(ClipEntity(text = text, createdAtMillis = now))
        trimUnpinned(keep)
    }
}

@Dao
abstract class MacroDao {
    @Query("SELECT * FROM macros ORDER BY shortcut")
    abstract fun observeAll(): Flow<List<MacroEntity>>

    @Upsert
    abstract suspend fun upsert(entity: MacroEntity)

    @Query("DELETE FROM macros WHERE shortcut = :shortcut")
    abstract suspend fun delete(shortcut: String): Int
}

@Dao
abstract class AppMemoryDao {
    @Query("SELECT * FROM app_memory WHERE packageName = :packageName LIMIT 1")
    abstract suspend fun find(packageName: String): AppMemoryEntity?

    @Query("SELECT * FROM app_memory ORDER BY updatedAtMillis DESC")
    abstract fun observeAll(): Flow<List<AppMemoryEntity>>

    @Upsert
    abstract suspend fun upsert(entity: AppMemoryEntity)

    @Query("DELETE FROM app_memory WHERE packageName = :packageName")
    abstract suspend fun delete(packageName: String)

    @Query("DELETE FROM app_memory")
    abstract suspend fun clearAll()
}

@Dao
abstract class UserLayoutDao {
    @Query("SELECT * FROM user_layouts WHERE id = :id LIMIT 1")
    abstract fun observe(id: String): Flow<UserLayoutEntity?>

    @Query("SELECT id FROM user_layouts")
    abstract fun observeIds(): Flow<List<String>>

    @Upsert
    abstract suspend fun upsert(entity: UserLayoutEntity)

    @Query("DELETE FROM user_layouts WHERE id = :id")
    abstract suspend fun delete(id: String)
}
