package com.example.todolist.data

import android.content.Context
import com.example.todolist.data.local.KairosRoomDatabase
import com.example.todolist.data.local.SyncTombstoneEntity
import com.example.todolist.data.local.TaskEntity
import com.example.todolist.data.local.UserEntity
import com.example.todolist.model.SubtaskItem
import com.example.todolist.model.TaskPriority
import com.example.todolist.model.TaskRecurrence
import com.example.todolist.model.TaskSyncState
import com.example.todolist.model.TodoTask
import com.example.todolist.model.UserAccount
import com.example.todolist.model.serializeSubtasks
import com.example.todolist.ui.theme.TaskColorChoices
import com.example.todolist.ui.theme.hexToColorTag
import com.example.todolist.util.CredentialHasher
import com.example.todolist.util.calculateNextRecurrenceDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

data class OutgoingSyncChange(
    val syncId: String,
    val updatedAt: Long,
    val deleted: Boolean,
    val payload: JSONObject
)

data class IncomingSyncTask(
    val syncId: String,
    val updatedAt: Long,
    val deleted: Boolean,
    val payload: JSONObject
)

/**
 * Repositorio local multiusuario respaldado 100% por **Jetpack Room** ([KairosRoomDatabase]).
 * Delega todas las lecturas, escrituras y transacciones a [com.example.todolist.data.local.UserDao],
 * [com.example.todolist.data.local.TaskDao] y [com.example.todolist.data.local.SyncTombstoneDao].
 */
class TodoDatabaseHelper(context: Context) {

    private val applicationContext = context.applicationContext
    val roomDatabase: KairosRoomDatabase = KairosRoomDatabase.getInstance(applicationContext)
    private val userDao = roomDatabase.userDao()
    private val taskDao = roomDatabase.taskDao()
    private val tombstoneDao = roomDatabase.syncTombstoneDao()

    fun observeTasksForUser(userId: Int): Flow<List<TodoTask>> =
        taskDao.observeTasksForUser(userId).map { list -> list.map { it.toTodoTask() } }

    fun getAllSavedUsers(): List<UserAccount> =
        userDao.getAllUsers().map { it.toUserAccount() }

    fun getUserById(userId: Int): UserAccount? =
        userDao.getUserById(userId)?.toUserAccount()

    fun registerUser(
        name: String,
        email: String,
        password: String,
        defaultThemeId: Int = 0
    ): UserAccount? {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        val hashedPassword = CredentialHasher.hash(password)
        val newId = userDao.insertUser(
            UserEntity(
                name = cleanName,
                email = cleanEmail,
                password = hashedPassword,
                themeId = defaultThemeId
            )
        )
        if (newId == -1L) return null

        val userIdInt = newId.toInt()
        val sampleSubtasks = serializeSubtasks(
            listOf(
                SubtaskItem("1", "Crear una tarea desde el botón de agregar", true),
                SubtaskItem("2", "Probar las vistas disponibles", false),
                SubtaskItem("3", "Exportar una copia JSON si deseas conservarla", false)
            )
        )
        insertTask(
            userId = userIdInt,
            title = "Revisar las funciones principales",
            description = "Prueba crear, organizar y programar una tarea.",
            category = "Personal",
            time = "10:00 AM",
            dayIndex = 1,
            dueDate = LocalDate.now().toString(),
            colorHex = "#E11D48",
            priority = TaskPriority.CRITICAL.level,
            recurrence = TaskRecurrence.DAILY.code,
            subtasksJson = sampleSubtasks,
            isPinned = true,
            reminderEnabled = true,
            assignee = "Equipo"
        )
        insertTask(
            userId = userIdInt,
            title = "Planificar la semana",
            description = "Revisa tus tareas y fechas en el calendario.",
            category = "Personal",
            time = "05:00 PM",
            dayIndex = 1,
            dueDate = LocalDate.now().toString(),
            colorHex = "#059669",
            priority = TaskPriority.HIGH.level,
            recurrence = TaskRecurrence.NONE.code,
            assignee = "Solo a mí",
            kanbanStatus = 1
        )

        return UserAccount(userIdInt, cleanName, cleanEmail, hashedPassword, defaultThemeId, null, null)
    }

    /** Creates a selectable local sample profile with no shared or guessable login credentials. */
    fun registerLocalDemoProfile(name: String, defaultThemeId: Int = 0): UserAccount? {
        val email = "local-profile-${UUID.randomUUID()}@local.invalid"
        val oneTimeSecret = "${UUID.randomUUID()}${UUID.randomUUID()}"
        return registerUser(name, email, oneTimeSecret, defaultThemeId)
    }

    /**
     * Inicia sesión o crea automáticamente un perfil vinculado a una cuenta de Google seleccionada en el dispositivo.
     */
    fun loginOrRegisterGoogleUser(
        googleEmail: String,
        suggestedName: String? = null,
        defaultThemeId: Int = 0
    ): UserAccount? {
        val cleanEmail = googleEmail.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) return null

        val existing = userDao.getUserByEmail(cleanEmail)?.toUserAccount()
        if (existing != null) {
            if (!suggestedName.isNullOrBlank() && existing.name != suggestedName.trim()) {
                val trimmed = suggestedName.trim()
                userDao.updateName(existing.id, trimmed)
                return existing.copy(name = trimmed)
            }
            return existing
        }

        val derivedName = suggestedName?.trim()?.takeIf { it.isNotBlank() }
            ?: deriveDisplayNameFromEmail(cleanEmail)
        val generatedSecret = "${UUID.randomUUID()}${UUID.randomUUID()}"
        return registerUser(
            name = derivedName,
            email = cleanEmail,
            password = generatedSecret,
            defaultThemeId = defaultThemeId
        )
    }

    /**
     * Vincula un perfil existente en el dispositivo con una cuenta de Google seleccionada.
     */
    fun linkExistingUserWithGoogle(
        userId: Int,
        googleEmail: String,
        suggestedName: String? = null
    ): UserAccount? {
        val cleanEmail = googleEmail.trim().lowercase()
        if (userId <= 0 || cleanEmail.isBlank() || !cleanEmail.contains("@")) return null

        val otherId = userDao.findOtherUserIdByEmail(cleanEmail, userId)
        if (otherId != null) {
            return getUserById(otherId)
        }

        val current = getUserById(userId) ?: return null
        val shouldReplaceName = !suggestedName.isNullOrBlank() ||
            current.email.endsWith("@local.invalid")
        val updatedName = when {
            !suggestedName.isNullOrBlank() -> suggestedName.trim()
            shouldReplaceName -> deriveDisplayNameFromEmail(cleanEmail)
            else -> current.name
        }

        userDao.updateEmailAndName(userId, cleanEmail, updatedName)
        return getUserById(userId)
    }

    private fun deriveDisplayNameFromEmail(email: String): String {
        val localPart = email.substringBefore("@")
            .replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\d+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (localPart.isBlank()) return "Usuario Google"
        return localPart.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.uppercase() }
            }
            .ifBlank { "Usuario Google" }
    }

    fun loginUser(email: String, password: String): UserAccount? {
        val cleanEmail = email.trim().lowercase()
        val found = userDao.getUserByEmail(cleanEmail) ?: return null
        if (!CredentialHasher.verify(password, found.password)) return null

        val securePassword = if (CredentialHasher.needsRehash(found.password)) {
            CredentialHasher.hash(password).also { newHash ->
                userDao.updatePasswordHash(found.id, newHash)
            }
        } else {
            found.password
        }

        return found.copy(password = securePassword).toUserAccount()
    }

    fun updateUserTheme(userId: Int, themeId: Int) {
        userDao.updateTheme(userId, themeId)
    }

    fun updateUserProfileImage(userId: Int, imagePath: String?) {
        val previousPath = userDao.getUserById(userId)?.profileImagePath
        userDao.updateProfileImage(userId, imagePath)
        previousPath?.takeIf { it != imagePath }?.let { deleteOwnedFilesIfUnreferenced(listOf(it)) }
    }

    fun updateUserPinCode(userId: Int, pinCode: String?) {
        val encodedPin = if (pinCode.isNullOrBlank()) null
        else CredentialHasher.hash(pinCode.trim(), CredentialHasher.PIN_ITERATIONS)
        userDao.updatePinCode(userId, encodedPin)
    }

    fun deleteUserAccount(userId: Int) {
        val filesToDelete = mutableListOf<String>()
        roomDatabase.runInTransaction {
            userDao.getUserById(userId)?.profileImagePath?.let { filesToDelete += it }
            taskDao.getTasksForUser(userId)
                .mapNotNull { it.attachmentImagePath }
                .forEach { filesToDelete += it }
            tombstoneDao.deleteAllForUser(userId)
            taskDao.deleteAllTasksForUser(userId)
            userDao.deleteUserById(userId)
        }
        deleteOwnedFilesIfUnreferenced(filesToDelete)
    }

    private fun deleteOwnedFilesIfUnreferenced(paths: Collection<String>) {
        val filesDirectory = applicationContext.filesDir.canonicalFile
        paths.filter { it.isNotBlank() }.distinct().forEach { path ->
            val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return@forEach
            if (file.parentFile != filesDirectory || !file.exists()) return@forEach
            val referencedByUser = userDao.countUsersWithProfileImage(path) > 0
            val referencedByTask = taskDao.countTasksWithAttachment(path) > 0
            if (!referencedByUser && !referencedByTask) file.delete()
        }
    }

    fun rescheduleOverdueTasksToToday(userId: Int): Int {
        val todayIso = LocalDate.now().toString()
        return taskDao.rescheduleOverdueTasksToToday(
            userId = userId,
            todayIso = todayIso,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun getTasksForUser(userId: Int): List<TodoTask> =
        taskDao.getTasksForUser(userId).map { it.toTodoTask() }

    fun insertTask(
        userId: Int,
        title: String,
        description: String,
        category: String,
        time: String,
        dayIndex: Int,
        dueDate: String = LocalDate.now().toString(),
        colorHex: String = "#7C3AED",
        priority: Int = 1,
        recurrence: String = "NONE",
        subtasksJson: String = "",
        isPinned: Boolean = false,
        reminderEnabled: Boolean = false,
        focusMinutes: Int = 0,
        assignee: String = "Solo a mí",
        kanbanStatus: Int = 0,
        attachmentImagePath: String? = null,
        blockedByTaskId: Int? = null,
        syncId: String = UUID.randomUUID().toString(),
        syncState: String = TaskSyncState.PENDING.code
    ): Long {
        val tag = hexToColorTag(colorHex)
        val cleanAssignee = assignee.trim().ifBlank { "Solo a mí" }
        val nowMillis = System.currentTimeMillis()
        val clampedKanban = kanbanStatus.coerceIn(0, 2)
        val isDone = clampedKanban == 2

        val entity = TaskEntity(
            userId = userId,
            title = title.trim(),
            description = description.trim().ifEmpty { "Sin notas adicionales." },
            category = category,
            date = dueDate,
            dueDate = dueDate,
            time = time,
            dayIndex = dayIndex,
            isCompleted = isDone,
            priority = priority,
            recurrence = recurrence,
            subtasksJson = subtasksJson,
            isPinned = isPinned,
            sortOrder = (nowMillis / 1000).toInt(),
            isDeleted = false,
            reminderEnabled = reminderEnabled,
            focusMinutes = focusMinutes,
            colorTag = tag,
            colorHex = colorHex,
            assignee = cleanAssignee,
            kanbanStatus = clampedKanban,
            attachmentImagePath = attachmentImagePath,
            blockedByTaskId = blockedByTaskId,
            completedDate = if (isDone) LocalDate.now().toString() else null,
            syncId = syncId.ifBlank { UUID.randomUUID().toString() },
            updatedAt = nowMillis,
            syncState = syncState,
            deletedAt = null
        )
        return taskDao.insertTask(entity)
    }

    fun updateTaskCompletionWithRecurrence(task: TodoTask, isCompleted: Boolean): String? {
        val todayIso = LocalDate.now().toString()
        taskDao.updateTaskCompletion(
            taskId = task.id,
            isCompleted = isCompleted,
            kanbanStatus = if (isCompleted) 2 else 0,
            completedDate = if (isCompleted) todayIso else null,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )

        if (isCompleted && task.recurrence != "NONE" && !task.isCompleted) {
            val baseDate = task.dueDate.ifBlank { todayIso }
            val nextDate = calculateNextRecurrenceDate(baseDate, task.recurrence)
            val resetSubtasks = serializeSubtasks(
                task.subtasks.map { it.copy(isCompleted = false) }
            )
            insertTask(
                userId = task.userId,
                title = task.title,
                description = task.description,
                category = task.category,
                time = task.time,
                dayIndex = task.dayIndex,
                dueDate = nextDate,
                colorHex = task.colorHex,
                priority = task.priority,
                recurrence = task.recurrence,
                subtasksJson = resetSubtasks,
                isPinned = task.isPinned,
                reminderEnabled = task.reminderEnabled,
                focusMinutes = 0,
                assignee = task.assignee,
                kanbanStatus = 0
            )
            return nextDate
        }
        return null
    }

    fun updateTaskCompletion(taskId: Int, isCompleted: Boolean) {
        taskDao.updateTaskCompletion(
            taskId = taskId,
            isCompleted = isCompleted,
            kanbanStatus = if (isCompleted) 2 else 0,
            completedDate = if (isCompleted) LocalDate.now().toString() else null,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun updateTaskKanbanStatus(taskId: Int, newStatus: Int) {
        val clamped = newStatus.coerceIn(0, 2)
        val isComp = clamped == 2
        taskDao.updateTaskCompletion(
            taskId = taskId,
            isCompleted = isComp,
            kanbanStatus = clamped,
            completedDate = if (isComp) LocalDate.now().toString() else null,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun updateTaskAssignee(taskId: Int, assignee: String) {
        val clean = assignee.trim().ifBlank { "Solo a mí" }
        taskDao.updateTaskAssignee(
            taskId = taskId,
            assignee = clean,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun updateTaskAttachment(taskId: Int, imagePath: String?) {
        val previousPath = taskDao.getTaskById(taskId)?.attachmentImagePath
        val normalized = imagePath?.takeIf { it.isNotBlank() }
        taskDao.updateTaskAttachment(
            taskId = taskId,
            imagePath = normalized,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
        previousPath?.takeIf { it != normalized }?.let { deleteOwnedFilesIfUnreferenced(listOf(it)) }
    }

    fun updateTaskBlocker(taskId: Int, blockedByTaskId: Int?) {
        val cleanBlocker = blockedByTaskId?.takeIf { it > 0 }
        taskDao.updateTaskBlocker(
            taskId = taskId,
            blockedByTaskId = cleanBlocker,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun updateTaskSubtasks(taskId: Int, subtasksJson: String, autoCompleteTask: Boolean? = null) {
        val now = System.currentTimeMillis()
        if (autoCompleteTask != null) {
            taskDao.updateTaskSubtasksWithCompletion(
                taskId = taskId,
                subtasksJson = subtasksJson,
                isCompleted = autoCompleteTask,
                kanbanStatus = if (autoCompleteTask) 2 else 0,
                completedDate = if (autoCompleteTask) LocalDate.now().toString() else null,
                updatedAt = now,
                syncState = TaskSyncState.PENDING.code
            )
        } else {
            taskDao.updateTaskSubtasks(
                taskId = taskId,
                subtasksJson = subtasksJson,
                updatedAt = now,
                syncState = TaskSyncState.PENDING.code
            )
        }
    }

    fun updateTaskPin(taskId: Int, isPinned: Boolean) {
        taskDao.updateTaskPin(
            taskId = taskId,
            isPinned = isPinned,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun moveTaskOrder(userId: Int, taskId: Int, moveUp: Boolean) {
        val activeTasks = getTasksForUser(userId).filter { !it.isDeleted }
        val index = activeTasks.indexOfFirst { it.id == taskId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in activeTasks.indices) return

        val reordered = activeTasks.toMutableList()
        val item = reordered.removeAt(index)
        reordered.add(targetIndex, item)

        val nowMillis = System.currentTimeMillis()
        roomDatabase.runInTransaction {
            reordered.forEachIndexed { idx, t ->
                taskDao.updateTaskSortOrder(
                    taskId = t.id,
                    sortOrder = idx + 1,
                    updatedAt = nowMillis,
                    syncState = TaskSyncState.PENDING.code
                )
            }
        }
    }

    fun addFocusMinutes(taskId: Int, currentMinutes: Int, addedMinutes: Int) {
        val total = (currentMinutes + addedMinutes).coerceAtLeast(0)
        taskDao.updateFocusMinutes(
            taskId = taskId,
            focusMinutes = total,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun updateTaskColor(taskId: Int, colorHex: String) {
        if (TaskColorChoices.none { it.hex.equals(colorHex, ignoreCase = true) }) return
        taskDao.updateTaskColor(
            taskId = taskId,
            colorHex = colorHex,
            colorTag = hexToColorTag(colorHex),
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun updateTaskSchedule(taskId: Int, dueDate: String, time: String) {
        taskDao.updateTaskSchedule(
            taskId = taskId,
            dueDate = dueDate,
            time = time,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun updateTaskFull(
        taskId: Int,
        title: String,
        description: String,
        category: String,
        dueDate: String,
        time: String,
        colorHex: String,
        priority: Int = 1,
        recurrence: String = "NONE",
        subtasksJson: String = "",
        isPinned: Boolean = false,
        reminderEnabled: Boolean = false,
        assignee: String = "Solo a mí",
        kanbanStatus: Int? = null,
        attachmentImagePath: String? = null,
        blockedByTaskId: Int? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val existing = taskDao.getTaskById(taskId) ?: return
        val clampedKanban = kanbanStatus?.coerceIn(0, 2) ?: existing.kanbanStatus
        val completed = if (kanbanStatus != null) clampedKanban == 2 else existing.isCompleted

        taskDao.updateTask(
            existing.copy(
                title = cleanTitle,
                description = description.trim().ifEmpty { "Sin notas adicionales." },
                category = category,
                date = dueDate,
                dueDate = dueDate,
                time = time,
                colorHex = colorHex,
                colorTag = hexToColorTag(colorHex),
                priority = priority,
                recurrence = recurrence,
                subtasksJson = subtasksJson,
                isPinned = isPinned,
                reminderEnabled = reminderEnabled,
                assignee = assignee.trim().ifBlank { "Solo a mí" },
                kanbanStatus = clampedKanban,
                isCompleted = completed,
                completedDate = if (completed) existing.completedDate ?: LocalDate.now().toString() else null,
                attachmentImagePath = attachmentImagePath,
                blockedByTaskId = blockedByTaskId?.takeIf { it > 0 },
                updatedAt = System.currentTimeMillis(),
                syncState = TaskSyncState.PENDING.code
            )
        )
    }

    fun softDeleteTask(taskId: Int) {
        taskDao.softDeleteTask(
            taskId = taskId,
            deletedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun restoreTaskFromTrash(taskId: Int) {
        taskDao.restoreTaskFromTrash(
            taskId = taskId,
            updatedAt = System.currentTimeMillis(),
            syncState = TaskSyncState.PENDING.code
        )
    }

    fun deleteTaskPermanently(taskId: Int) {
        val nowMillis = System.currentTimeMillis()
        var attachmentPath: String? = null
        roomDatabase.runInTransaction {
            val task = taskDao.getTaskById(taskId)
            if (task != null) {
                attachmentPath = task.attachmentImagePath
                if (task.syncId.isNotBlank()) {
                    tombstoneDao.upsertTombstone(
                        SyncTombstoneEntity(
                            userId = task.userId,
                            syncId = task.syncId,
                            deletedAt = nowMillis
                        )
                    )
                }
                taskDao.deleteTaskById(taskId)
            }
        }
        attachmentPath?.let { deleteOwnedFilesIfUnreferenced(listOf(it)) }
    }

    fun emptyTrashForUser(userId: Int) {
        val nowMillis = System.currentTimeMillis()
        val attachmentPaths = mutableListOf<String>()
        roomDatabase.runInTransaction {
            taskDao.getDeletedTasksForUser(userId).forEach { task ->
                task.attachmentImagePath?.let { attachmentPaths += it }
                if (task.syncId.isNotBlank()) {
                    tombstoneDao.upsertTombstone(
                        SyncTombstoneEntity(
                            userId = userId,
                            syncId = task.syncId,
                            deletedAt = nowMillis
                        )
                    )
                }
            }
            taskDao.emptyTrashForUser(userId)
        }
        deleteOwnedFilesIfUnreferenced(attachmentPaths)
    }

    /**
     * Obtiene un lote acotado de cambios locales pendientes y tombstones desde Room para enviar a `POST /v1/sync`.
     * Nota de privacidad: Nunca incluye `attachmentImagePath` local en el payload de red.
     */
    fun getPendingSyncChanges(userId: Int, limit: Int = 200): List<OutgoingSyncChange> {
        val changes = mutableListOf<OutgoingSyncChange>()

        getTasksForUser(userId)
            .filter { it.syncState != TaskSyncState.SYNCED.code && it.syncId.isNotBlank() }
            .take(limit)
            .forEach { task ->
                val payload = JSONObject().apply {
                    put("title", task.title)
                    put("description", task.description)
                    put("category", task.category)
                    put("dueDate", task.dueDate)
                    put("time", task.time)
                    put("dayIndex", task.dayIndex)
                    put("isCompleted", task.isCompleted)
                    put("colorHex", task.colorHex)
                    put("priority", task.priority)
                    put("recurrence", task.recurrence)
                    put("subtasksJson", task.subtasksJson)
                    put("isPinned", task.isPinned)
                    put("sortOrder", task.sortOrder)
                    put("reminderEnabled", task.reminderEnabled)
                    put("focusMinutes", task.focusMinutes)
                    put("assignee", task.assignee)
                    put("kanbanStatus", task.kanbanStatus)
                    put("completedDate", task.completedDate ?: "")
                }
                changes += OutgoingSyncChange(
                    syncId = task.syncId,
                    updatedAt = task.updatedAt.coerceAtLeast(1L),
                    deleted = task.isDeleted,
                    payload = payload
                )
            }

        val remaining = (limit - changes.size).coerceAtLeast(1)
        tombstoneDao.getTombstonesForUser(userId, remaining).forEach { tomb ->
            changes += OutgoingSyncChange(
                syncId = tomb.syncId,
                updatedAt = tomb.deletedAt.coerceAtLeast(1L),
                deleted = true,
                payload = JSONObject().put("deleted", true)
            )
        }
        return changes
    }

    /**
     * Aplica un lote de cambios remotos recibidos vía Retrofit en una sola transacción de Room por `sync_id`
     * usando resolución determinista `last-write-wins` y confirma los `sync_id` y tombstones enviados.
     */
    fun applyRemoteSyncBatch(
        userId: Int,
        remoteTasks: List<IncomingSyncTask>,
        confirmedSentSyncIds: List<String>
    ): Int {
        var appliedCount = 0
        val orphanedAttachments = mutableListOf<String>()

        roomDatabase.runInTransaction {
            if (confirmedSentSyncIds.isNotEmpty()) {
                confirmedSentSyncIds.forEach { syncId ->
                    taskDao.updateSyncStateForSyncId(userId, syncId, TaskSyncState.SYNCED.code)
                    tombstoneDao.deleteTombstone(userId, syncId)
                }
            }

            remoteTasks.forEach { incoming ->
                val existingLocal = taskDao.getTaskBySyncId(userId, incoming.syncId)

                // Last-write-wins determinista: si la copia local es más reciente, se conserva.
                if (existingLocal != null && existingLocal.updatedAt > incoming.updatedAt) {
                    return@forEach
                }

                if (incoming.deleted) {
                    if (existingLocal != null) {
                        existingLocal.attachmentImagePath?.let { orphanedAttachments += it }
                        taskDao.deleteTaskById(existingLocal.id)
                        appliedCount++
                    }
                    tombstoneDao.deleteTombstone(userId, incoming.syncId)
                } else {
                    val p = incoming.payload
                    val title = p.optString("title", "").trim()
                    if (title.isEmpty()) return@forEach
                    val colorHex = p.optString("colorHex", "#7C3AED").ifBlank { "#7C3AED" }
                    val isComp = p.optBoolean("isCompleted", false)
                    val kanban = p.optInt("kanbanStatus", if (isComp) 2 else 0).coerceIn(0, 2)
                    val due = p.optString("dueDate", "")
                    val compDate = p.optString("completedDate", "").takeIf { it.isNotBlank() }

                    val updatedEntity = TaskEntity(
                        id = existingLocal?.id ?: 0,
                        userId = userId,
                        title = title,
                        description = p.optString("description", "Sin notas adicionales."),
                        category = p.optString("category", "Personal").ifBlank { "Personal" },
                        date = due,
                        dueDate = due,
                        time = p.optString("time", "10:00 AM").ifBlank { "10:00 AM" },
                        dayIndex = p.optInt("dayIndex", 1),
                        isCompleted = isComp || kanban == 2,
                        priority = p.optInt("priority", 1).coerceIn(0, 3),
                        recurrence = p.optString("recurrence", "NONE").ifBlank { "NONE" },
                        subtasksJson = p.optString("subtasksJson", ""),
                        isPinned = p.optBoolean("isPinned", false),
                        sortOrder = p.optInt("sortOrder", 0),
                        isDeleted = false,
                        reminderEnabled = p.optBoolean("reminderEnabled", false),
                        focusMinutes = p.optInt("focusMinutes", 0),
                        colorTag = hexToColorTag(colorHex),
                        colorHex = colorHex,
                        assignee = p.optString("assignee", "Solo a mí").ifBlank { "Solo a mí" },
                        kanbanStatus = kanban,
                        attachmentImagePath = existingLocal?.attachmentImagePath,
                        blockedByTaskId = existingLocal?.blockedByTaskId,
                        completedDate = compDate,
                        syncId = incoming.syncId,
                        updatedAt = incoming.updatedAt,
                        syncState = TaskSyncState.SYNCED.code,
                        deletedAt = null
                    )

                    if (existingLocal != null) {
                        taskDao.updateTask(updatedEntity)
                    } else {
                        taskDao.insertTask(updatedEntity)
                    }
                    appliedCount++
                }
            }
        }

        if (orphanedAttachments.isNotEmpty()) {
            deleteOwnedFilesIfUnreferenced(orphanedAttachments)
        }
        return appliedCount
    }

    fun markTasksSyncState(userId: Int, syncIds: List<String>, stateCode: String) {
        if (syncIds.isEmpty()) return
        roomDatabase.runInTransaction {
            syncIds.forEach { syncId ->
                taskDao.updateSyncStateForSyncId(userId, syncId, stateCode)
            }
        }
    }

    fun importTasksFromBackupString(userId: Int, rawBackup: String): Int {
        val lines = rawBackup.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty() || !lines.first().startsWith("TODOLIST_BACKUP")) return 0
        var importedCount = 0
        lines.drop(1).forEach { line ->
            val parts = line.split("||")
            if (parts.size >= 6 && parts[0].isNotBlank()) {
                val id = insertTask(
                    userId = userId,
                    title = parts[0],
                    description = parts[1],
                    category = parts[2].ifBlank { "Personal" },
                    dueDate = parts[3].ifBlank { LocalDate.now().toString() },
                    time = parts[4].ifBlank { "10:00 AM" },
                    dayIndex = 1,
                    colorHex = parts[5].ifBlank { "#7C3AED" },
                    priority = parts.getOrNull(6)?.toIntOrNull() ?: 1,
                    recurrence = parts.getOrNull(7) ?: "NONE",
                    subtasksJson = parts.getOrNull(8) ?: "",
                    isPinned = parts.getOrNull(10) == "1",
                    focusMinutes = parts.getOrNull(11)?.toIntOrNull() ?: 0,
                    assignee = parts.getOrNull(12)?.ifBlank { "Solo a mí" } ?: "Solo a mí"
                )
                if (id != -1L && parts.getOrNull(9) == "1") {
                    updateTaskCompletion(id.toInt(), true)
                }
                if (id != -1L) importedCount++
            }
        }
        return importedCount
    }
}
