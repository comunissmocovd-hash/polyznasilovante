package com.polyznasilovante.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.room.Room
import com.polyznasilovante.core.data.datastore.CustomThemes
import com.polyznasilovante.core.data.datastore.CustomThemesSerializer
import com.polyznasilovante.core.data.datastore.SettingsSerializer
import com.polyznasilovante.core.data.db.AppMemoryDao
import com.polyznasilovante.core.data.db.ClipDao
import com.polyznasilovante.core.data.db.MacroDao
import com.polyznasilovante.core.data.db.PolyDatabase
import com.polyznasilovante.core.data.db.RecentDao
import com.polyznasilovante.core.data.db.UserLayoutDao
import com.polyznasilovante.core.data.repository.AppMemoryRepository
import com.polyznasilovante.core.data.repository.BackupRepository
import com.polyznasilovante.core.data.repository.DefaultBackupRepository
import com.polyznasilovante.core.data.repository.ClipboardRepository
import com.polyznasilovante.core.data.repository.DataStoreSettingsRepository
import com.polyznasilovante.core.data.repository.DataStoreThemeRepository
import com.polyznasilovante.core.data.repository.DefaultLayoutRepository
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.data.repository.MacroRepository
import com.polyznasilovante.core.data.repository.RecentsRepository
import com.polyznasilovante.core.data.repository.RoomAppMemoryRepository
import com.polyznasilovante.core.data.repository.RoomClipboardRepository
import com.polyznasilovante.core.data.repository.RoomMacroRepository
import com.polyznasilovante.core.data.repository.RoomRecentsRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.core.data.util.ApplicationScope
import com.polyznasilovante.core.data.util.Clock
import com.polyznasilovante.core.data.util.IoDispatcher
import com.polyznasilovante.core.layouts.LayoutLoader
import com.polyznasilovante.core.model.settings.KeyboardSettings
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(@IoDispatcher io: CoroutineDispatcher): CoroutineScope =
        CoroutineScope(SupervisorJob() + io)

    @Provides
    fun provideClock(): Clock = Clock.System

    @Provides
    @Singleton
    fun provideSettingsStore(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
    ): DataStore<KeyboardSettings> = DataStoreFactory.create(
        serializer = SettingsSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { KeyboardSettings() },
        scope = scope,
        produceFile = { context.dataStoreFile("settings.json") },
    )

    @Provides
    @Singleton
    fun provideThemesStore(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
    ): DataStore<CustomThemes> = DataStoreFactory.create(
        serializer = CustomThemesSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { CustomThemes() },
        scope = scope,
        produceFile = { context.dataStoreFile("themes.json") },
    )

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PolyDatabase =
        Room.databaseBuilder(context, PolyDatabase::class.java, PolyDatabase.NAME).build()

    @Provides fun provideRecentDao(db: PolyDatabase): RecentDao = db.recentDao()
    @Provides fun provideClipDao(db: PolyDatabase): ClipDao = db.clipDao()
    @Provides fun provideMacroDao(db: PolyDatabase): MacroDao = db.macroDao()
    @Provides fun provideAppMemoryDao(db: PolyDatabase): AppMemoryDao = db.appMemoryDao()
    @Provides fun provideUserLayoutDao(db: PolyDatabase): UserLayoutDao = db.userLayoutDao()

    @Provides
    @Singleton
    fun provideLayoutLoader(): LayoutLoader = LayoutLoader()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindsModule {
    @Binds abstract fun settings(impl: DataStoreSettingsRepository): SettingsRepository
    @Binds abstract fun themes(impl: DataStoreThemeRepository): ThemeRepository
    @Binds abstract fun layouts(impl: DefaultLayoutRepository): LayoutRepository
    @Binds abstract fun recents(impl: RoomRecentsRepository): RecentsRepository
    @Binds abstract fun clipboard(impl: RoomClipboardRepository): ClipboardRepository
    @Binds abstract fun macros(impl: RoomMacroRepository): MacroRepository
    @Binds abstract fun appMemory(impl: RoomAppMemoryRepository): AppMemoryRepository
    @Binds abstract fun backup(impl: DefaultBackupRepository): BackupRepository
}
