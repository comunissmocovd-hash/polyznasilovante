package com.polyznasilovante.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecentEntity::class,
        ClipEntity::class,
        MacroEntity::class,
        AppMemoryEntity::class,
        UserLayoutEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class PolyDatabase : RoomDatabase() {
    abstract fun recentDao(): RecentDao
    abstract fun clipDao(): ClipDao
    abstract fun macroDao(): MacroDao
    abstract fun appMemoryDao(): AppMemoryDao
    abstract fun userLayoutDao(): UserLayoutDao

    companion object {
        const val NAME = "polyznasilovante.db"
    }
}
