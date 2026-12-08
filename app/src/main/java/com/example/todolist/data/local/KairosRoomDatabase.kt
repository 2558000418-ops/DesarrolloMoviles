package com.example.todolist.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.util.UUID

/**
 * Base de datos local principal de Kairós administrada con **Jetpack Room** (`@Database`).
 * Agrupa las entidades [UserEntity], [TaskEntity] y [SyncTombstoneEntity] con integridad referencial
 * y migración automática desde la base legada (`todo_multiuser_v3.db`) si existían datos previos.
 */
@Database(
    entities = [
        UserEntity::class,
        TaskEntity::class,
        SyncTombstoneEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KairosRoomDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun taskDao(): TaskDao
    abstract fun syncTombstoneDao(): SyncTombstoneDao

    companion object {
        const val DATABASE_NAME = "kairos_room.db"
        private const val LEGACY_DB_NAME = "todo_multiuser_v3.db"
        private const val MIGRATION_PREFS = "kairos_room_migration_prefs"
        private const val KEY_LEGACY_MIGRATED = "legacy_sqlite_migrated_v1"

        @Volatile
        private var INSTANCE: KairosRoomDatabase? = null

        fun getInstance(context: Context): KairosRoomDatabase {
            val appContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    appContext,
                    KairosRoomDatabase::class.java,
                    DATABASE_NAME
                )
                    // Permite lectura síncrona ultrarrápida en arranque (frame 0) y widgets;
                    // todas las escrituras y sincronización en UI corren en Dispatchers.IO.
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { db ->
                        INSTANCE = db
                        migrateLegacySqliteIfNeeded(appContext, db)
                    }
            }
        }

        /**
         * Copia una sola vez los usuarios y tareas que existían en el archivo SQLite anterior
         * hacia Jetpack Room para garantizar continuidad total de datos al actualizar la app.
         */
        private fun migrateLegacySqliteIfNeeded(context: Context, roomDb: KairosRoomDatabase) {
            val prefs = context.getSharedPreferences(MIGRATION_PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_LEGACY_MIGRATED, false)) return

            val legacyFile = context.getDatabasePath(LEGACY_DB_NAME)
            if (!legacyFile.exists() || roomDb.userDao().getAllUsers().isNotEmpty()) {
                prefs.edit().putBoolean(KEY_LEGACY_MIGRATED, true).apply()
                return
            }

            runCatching {
                SQLiteDatabase.openDatabase(
                    legacyFile.path,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                ).use { legacy ->
                    val userDao = roomDb.userDao()
                    val taskDao = roomDb.taskDao()
                    val userColumns = readTableColumns(legacy, "users")
                    val taskColumns = readTableColumns(legacy, "tasks")

                    if (userColumns.isNotEmpty()) {
                        legacy.rawQuery("SELECT * FROM users ORDER BY id ASC", null).use { c ->
                            while (c.moveToNext()) {
                                val user = UserEntity(
                                    id = c.getIntOrDefault("id", 0),
                                    name = c.getStringOrDefault("name", "Usuario"),
                                    email = c.getStringOrDefault("email", "").lowercase(),
                                    password = c.getStringOrDefault("password", ""),
                                    themeId = c.getIntOrDefault("theme_id", 0),
                                    profileImagePath = c.getNullableString("profile_image_path"),
                                    pinCode = c.getNullableString("pin_code")
                                )
                                if (user.email.isNotBlank()) {
                                    userDao.insertUser(user)
                                }
                            }
                        }
                    }

                    if (taskColumns.isNotEmpty()) {
                        val validUserIds = userDao.getAllUsers().map { it.id }.toSet()
                        legacy.rawQuery("SELECT * FROM tasks ORDER BY id ASC", null).use { c ->
                            while (c.moveToNext()) {
                                val uId = c.getIntOrDefault("user_id", -1)
                                if (uId !in validUserIds) continue
                                val due = c.getStringOrDefault("due_date", "")
                                    .ifBlank { c.getStringOrDefault("date", "") }
                                val syncId = c.getStringOrDefault("sync_id", "")
                                    .ifBlank { UUID.randomUUID().toString() }
                                val task = TaskEntity(
                                    id = c.getIntOrDefault("id", 0),
                                    userId = uId,
                                    title = c.getStringOrDefault("title", "Tarea"),
                                    description = c.getStringOrDefault("description", "Sin notas adicionales."),
                                    category = c.getStringOrDefault("category", "Personal"),
                                    date = due,
                                    dueDate = due,
                                    time = c.getStringOrDefault("time", "10:00 AM"),
                                    dayIndex = c.getIntOrDefault("day_index", 1),
                                    isCompleted = c.getIntOrDefault("is_completed", 0) == 1,
                                    priority = c.getIntOrDefault("priority", 1),
                                    recurrence = c.getStringOrDefault("recurrence", "NONE"),
                                    subtasksJson = c.getStringOrDefault("subtasks_json", ""),
                                    isPinned = c.getIntOrDefault("is_pinned", 0) == 1,
                                    sortOrder = c.getIntOrDefault("sort_order", 0),
                                    isDeleted = c.getIntOrDefault("is_deleted", 0) == 1,
                                    reminderEnabled = c.getIntOrDefault("reminder_enabled", 0) == 1,
                                    focusMinutes = c.getIntOrDefault("focus_minutes", 0),
                                    colorTag = c.getIntOrDefault("color_tag", 0),
                                    colorHex = c.getStringOrDefault("color_hex", "#7C3AED"),
                                    assignee = c.getStringOrDefault("assignee", "Solo a mí"),
                                    kanbanStatus = c.getIntOrDefault("kanban_status", 0),
                                    attachmentImagePath = c.getNullableString("attachment_image_path"),
                                    blockedByTaskId = c.getNullableInt("blocked_by_task_id"),
                                    completedDate = c.getNullableString("completed_date"),
                                    syncId = syncId,
                                    updatedAt = c.getLongOrDefault("updated_at", System.currentTimeMillis()),
                                    syncState = c.getStringOrDefault("sync_state", "LOCAL_ONLY"),
                                    deletedAt = c.getNullableLong("deleted_at")
                                )
                                taskDao.insertTask(task)
                            }
                        }
                    }
                }
            }
            prefs.edit().putBoolean(KEY_LEGACY_MIGRATED, true).apply()
        }

        private fun readTableColumns(db: SQLiteDatabase, table: String): Set<String> {
            val cols = mutableSetOf<String>()
            runCatching {
                db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                    while (c.moveToNext()) {
                        cols += c.getString(1)
                    }
                }
            }
            return cols
        }

        private fun android.database.Cursor.getStringOrDefault(col: String, def: String): String {
            val idx = getColumnIndex(col)
            if (idx < 0 || isNull(idx)) return def
            return getString(idx) ?: def
        }

        private fun android.database.Cursor.getNullableString(col: String): String? {
            val idx = getColumnIndex(col)
            if (idx < 0 || isNull(idx)) return null
            return getString(idx)
        }

        private fun android.database.Cursor.getIntOrDefault(col: String, def: Int): Int {
            val idx = getColumnIndex(col)
            if (idx < 0 || isNull(idx)) return def
            return getInt(idx)
        }

        private fun android.database.Cursor.getNullableInt(col: String): Int? {
            val idx = getColumnIndex(col)
            if (idx < 0 || isNull(idx)) return null
            return getInt(idx)
        }

        private fun android.database.Cursor.getLongOrDefault(col: String, def: Long): Long {
            val idx = getColumnIndex(col)
            if (idx < 0 || isNull(idx)) return def
            return getLong(idx)
        }

        private fun android.database.Cursor.getNullableLong(col: String): Long? {
            val idx = getColumnIndex(col)
            if (idx < 0 || isNull(idx)) return null
            return getLong(idx)
        }
    }
}
