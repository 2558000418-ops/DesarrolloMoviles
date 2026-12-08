package com.example.todolist.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO de Room para administrar cuentas de usuario locales.
 */
@Dao
interface UserDao {

    @Query("SELECT * FROM users ORDER BY id ASC")
    fun getAllUsers(): List<UserEntity>

    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun getUserById(userId: Int): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT id FROM users WHERE LOWER(email) = LOWER(:email) AND id != :excludeUserId LIMIT 1")
    fun findOtherUserIdByEmail(email: String, excludeUserId: Int): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertUser(user: UserEntity): Long

    @Query("UPDATE users SET theme_id = :themeId WHERE id = :userId")
    fun updateTheme(userId: Int, themeId: Int)

    @Query("UPDATE users SET profile_image_path = :imagePath WHERE id = :userId")
    fun updateProfileImage(userId: Int, imagePath: String?)

    @Query("UPDATE users SET pin_code = :pinHash WHERE id = :userId")
    fun updatePinCode(userId: Int, pinHash: String?)

    @Query("UPDATE users SET name = :name WHERE id = :userId")
    fun updateName(userId: Int, name: String)

    @Query("UPDATE users SET email = :email, name = :name WHERE id = :userId")
    fun updateEmailAndName(userId: Int, email: String, name: String)

    @Query("UPDATE users SET password = :passwordHash WHERE id = :userId")
    fun updatePasswordHash(userId: Int, passwordHash: String)

    @Query("DELETE FROM users WHERE id = :userId")
    fun deleteUserById(userId: Int)

    @Query("SELECT COUNT(*) FROM users WHERE profile_image_path = :path")
    fun countUsersWithProfileImage(path: String): Int
}

/**
 * DAO de Room para operaciones CRUD completas, estados Kanban, papelera y sincronización de tareas.
 */
@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks WHERE user_id = :userId ORDER BY is_pinned DESC, sort_order ASC, id DESC")
    fun getTasksForUser(userId: Int): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE user_id = :userId ORDER BY is_pinned DESC, sort_order ASC, id DESC")
    fun observeTasksForUser(userId: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun getTaskById(taskId: Int): TaskEntity?

    @Query("SELECT * FROM tasks WHERE user_id = :userId AND sync_id = :syncId LIMIT 1")
    fun getTaskBySyncId(userId: Int, syncId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE user_id = :userId AND is_deleted = 1")
    fun getDeletedTasksForUser(userId: Int): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertTask(task: TaskEntity): Long

    @Update
    fun updateTask(task: TaskEntity)

    @Query(
        """
        UPDATE tasks
        SET is_completed = :isCompleted,
            kanban_status = :kanbanStatus,
            completed_date = :completedDate,
            updated_at = :updatedAt,
            sync_state = :syncState
        WHERE id = :taskId
        """
    )
    fun updateTaskCompletion(
        taskId: Int,
        isCompleted: Boolean,
        kanbanStatus: Int,
        completedDate: String?,
        updatedAt: Long,
        syncState: String
    )

    @Query("UPDATE tasks SET assignee = :assignee, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskAssignee(taskId: Int, assignee: String, updatedAt: Long, syncState: String)

    @Query("UPDATE tasks SET attachment_image_path = :imagePath, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskAttachment(taskId: Int, imagePath: String?, updatedAt: Long, syncState: String)

    @Query("UPDATE tasks SET blocked_by_task_id = :blockedByTaskId, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskBlocker(taskId: Int, blockedByTaskId: Int?, updatedAt: Long, syncState: String)

    @Query("UPDATE tasks SET subtasks_json = :subtasksJson, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskSubtasks(taskId: Int, subtasksJson: String, updatedAt: Long, syncState: String)

    @Query(
        """
        UPDATE tasks
        SET subtasks_json = :subtasksJson,
            is_completed = :isCompleted,
            kanban_status = :kanbanStatus,
            completed_date = :completedDate,
            updated_at = :updatedAt,
            sync_state = :syncState
        WHERE id = :taskId
        """
    )
    fun updateTaskSubtasksWithCompletion(
        taskId: Int,
        subtasksJson: String,
        isCompleted: Boolean,
        kanbanStatus: Int,
        completedDate: String?,
        updatedAt: Long,
        syncState: String
    )

    @Query("UPDATE tasks SET is_pinned = :isPinned, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskPin(taskId: Int, isPinned: Boolean, updatedAt: Long, syncState: String)

    @Query("UPDATE tasks SET sort_order = :sortOrder, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskSortOrder(taskId: Int, sortOrder: Int, updatedAt: Long, syncState: String)

    @Query("UPDATE tasks SET focus_minutes = :focusMinutes, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateFocusMinutes(taskId: Int, focusMinutes: Int, updatedAt: Long, syncState: String)

    @Query("UPDATE tasks SET color_hex = :colorHex, color_tag = :colorTag, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskColor(taskId: Int, colorHex: String, colorTag: Int, updatedAt: Long, syncState: String)

    @Query("UPDATE tasks SET date = :dueDate, due_date = :dueDate, time = :time, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun updateTaskSchedule(taskId: Int, dueDate: String, time: String, updatedAt: Long, syncState: String)

    @Query(
        """
        UPDATE tasks
        SET date = :todayIso,
            due_date = :todayIso,
            updated_at = :updatedAt,
            sync_state = :syncState
        WHERE user_id = :userId
          AND is_deleted = 0
          AND is_completed = 0
          AND due_date != ''
          AND due_date < :todayIso
        """
    )
    fun rescheduleOverdueTasksToToday(
        userId: Int,
        todayIso: String,
        updatedAt: Long,
        syncState: String
    ): Int

    @Query("UPDATE tasks SET is_deleted = 1, deleted_at = :deletedAt, updated_at = :deletedAt, sync_state = :syncState WHERE id = :taskId")
    fun softDeleteTask(taskId: Int, deletedAt: Long, syncState: String)

    @Query("UPDATE tasks SET is_deleted = 0, deleted_at = NULL, updated_at = :updatedAt, sync_state = :syncState WHERE id = :taskId")
    fun restoreTaskFromTrash(taskId: Int, updatedAt: Long, syncState: String)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    fun deleteTaskById(taskId: Int)

    @Query("DELETE FROM tasks WHERE user_id = :userId AND is_deleted = 1")
    fun emptyTrashForUser(userId: Int)

    @Query("DELETE FROM tasks WHERE user_id = :userId")
    fun deleteAllTasksForUser(userId: Int)

    @Query("UPDATE tasks SET sync_state = :stateCode WHERE user_id = :userId AND sync_id = :syncId")
    fun updateSyncStateForSyncId(userId: Int, syncId: String, stateCode: String)

    @Query("SELECT COUNT(*) FROM tasks WHERE attachment_image_path = :path")
    fun countTasksWithAttachment(path: String): Int
}

/**
 * DAO de Room para los registros de eliminación permanente (`sync_tombstones`).
 */
@Dao
interface SyncTombstoneDao {

    @Query("SELECT * FROM sync_tombstones WHERE user_id = :userId LIMIT :limit")
    fun getTombstonesForUser(userId: Int, limit: Int): List<SyncTombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertTombstone(tombstone: SyncTombstoneEntity)

    @Query("DELETE FROM sync_tombstones WHERE user_id = :userId AND sync_id = :syncId")
    fun deleteTombstone(userId: Int, syncId: String)

    @Query("DELETE FROM sync_tombstones WHERE user_id = :userId")
    fun deleteAllForUser(userId: Int)
}
