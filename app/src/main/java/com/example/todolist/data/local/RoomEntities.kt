package com.example.todolist.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.todolist.model.TaskSyncState
import com.example.todolist.model.TodoTask
import com.example.todolist.model.UserAccount

/**
 * Entidad Room que representa un perfil de usuario persistido localmente en la base de datos.
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "email")
    val email: String,
    @ColumnInfo(name = "password")
    val password: String,
    @ColumnInfo(name = "theme_id")
    val themeId: Int = 0,
    @ColumnInfo(name = "profile_image_path")
    val profileImagePath: String? = null,
    @ColumnInfo(name = "pin_code")
    val pinCode: String? = null
) {
    fun toUserAccount(): UserAccount = UserAccount(
        id = id,
        name = name,
        email = email,
        password = password,
        themeId = themeId,
        profileImagePath = profileImagePath,
        pinCode = pinCode
    )
}

/**
 * Entidad Room que representa una tarea ligada a un usuario mediante clave foránea (`user_id`),
 * incluyendo estado Kanban (pendiente / en proceso / terminada), subtareas, adjuntos y sincronización.
 */
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["user_id"]),
        Index(value = ["user_id", "sync_id"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "user_id")
    val userId: Int,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "date")
    val date: String = "",
    @ColumnInfo(name = "due_date")
    val dueDate: String = "",
    @ColumnInfo(name = "time")
    val time: String,
    @ColumnInfo(name = "day_index")
    val dayIndex: Int,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "priority")
    val priority: Int = 1,
    @ColumnInfo(name = "recurrence")
    val recurrence: String = "NONE",
    @ColumnInfo(name = "subtasks_json")
    val subtasksJson: String = "",
    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean = false,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    @ColumnInfo(name = "reminder_enabled")
    val reminderEnabled: Boolean = false,
    @ColumnInfo(name = "focus_minutes")
    val focusMinutes: Int = 0,
    @ColumnInfo(name = "color_tag")
    val colorTag: Int = 0,
    @ColumnInfo(name = "color_hex")
    val colorHex: String = "#7C3AED",
    @ColumnInfo(name = "assignee")
    val assignee: String = "Solo a mí",
    @ColumnInfo(name = "kanban_status")
    val kanbanStatus: Int = 0,
    @ColumnInfo(name = "attachment_image_path")
    val attachmentImagePath: String? = null,
    @ColumnInfo(name = "blocked_by_task_id")
    val blockedByTaskId: Int? = null,
    @ColumnInfo(name = "completed_date")
    val completedDate: String? = null,
    @ColumnInfo(name = "sync_id")
    val syncId: String = "",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L,
    @ColumnInfo(name = "sync_state")
    val syncState: String = TaskSyncState.LOCAL_ONLY.code,
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null
) {
    fun toTodoTask(): TodoTask = TodoTask(
        id = id,
        userId = userId,
        title = title,
        description = description,
        category = category,
        time = time,
        dayIndex = dayIndex,
        isCompleted = isCompleted,
        dueDate = dueDate.ifBlank { date },
        colorHex = colorHex.ifBlank { "#7C3AED" },
        priority = priority,
        recurrence = recurrence.ifBlank { "NONE" },
        subtasksJson = subtasksJson,
        isPinned = isPinned,
        sortOrder = sortOrder,
        isDeleted = isDeleted,
        reminderEnabled = reminderEnabled,
        focusMinutes = focusMinutes,
        colorTag = colorTag,
        assignee = assignee.ifBlank { "Solo a mí" },
        kanbanStatus = kanbanStatus.coerceIn(0, 2),
        attachmentImagePath = attachmentImagePath,
        blockedByTaskId = blockedByTaskId,
        completedDate = completedDate,
        syncId = syncId,
        updatedAt = updatedAt,
        syncState = syncState.ifBlank { TaskSyncState.LOCAL_ONLY.code },
        deletedAt = deletedAt
    )
}

/**
 * Entidad Room para registrar borrados permanentes pendientes de informar al servidor durante la sincronización.
 */
@Entity(
    tableName = "sync_tombstones",
    primaryKeys = ["user_id", "sync_id"]
)
data class SyncTombstoneEntity(
    @ColumnInfo(name = "user_id")
    val userId: Int,
    @ColumnInfo(name = "sync_id")
    val syncId: String,
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long
)
