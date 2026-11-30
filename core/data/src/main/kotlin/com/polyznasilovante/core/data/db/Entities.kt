package com.polyznasilovante.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.polyznasilovante.core.model.content.AppTabMemory
import com.polyznasilovante.core.model.content.ClipItem
import com.polyznasilovante.core.model.content.RecentItem
import com.polyznasilovante.core.model.content.RecentPanel
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.tab.KeyboardTab

// Room guarda los enums como TEXT con su nombre: renombrar una constante rompe los datos guardados.

@Entity(tableName = "recents", primaryKeys = ["panel", "value"])
data class RecentEntity(
    val panel: RecentPanel,
    val value: String,
    val lastUsedMillis: Long,
    val useCount: Int,
) {
    fun toModel() = RecentItem(panel, value, lastUsedMillis, useCount)
}

@Entity(tableName = "clips", indices = [Index(value = ["text"], unique = true)])
data class ClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAtMillis: Long,
    val pinned: Boolean = false,
) {
    fun toModel() = ClipItem(id, text, createdAtMillis, pinned)
}

@Entity(tableName = "macros")
data class MacroEntity(
    /** Se llama `shortcut` porque `trigger` es palabra reservada de SQLite. */
    @PrimaryKey val shortcut: String,
    val expansion: String,
    val enabled: Boolean,
) {
    fun toModel() = TextMacro(shortcut, expansion, enabled)

    companion object {
        fun from(macro: TextMacro) = MacroEntity(macro.trigger, macro.expansion, macro.enabled)
    }
}

@Entity(tableName = "app_memory")
data class AppMemoryEntity(
    @PrimaryKey val packageName: String,
    val tab: KeyboardTab,
    val updatedAtMillis: Long,
) {
    fun toModel() = AppTabMemory(packageName, tab, updatedAtMillis)
}

/** Distribución editada por el usuario; sustituye a la incluida con el mismo id. */
@Entity(tableName = "user_layouts")
data class UserLayoutEntity(
    @PrimaryKey val id: String,
    val json: String,
    val updatedAtMillis: Long,
)
