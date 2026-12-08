package com.example.todolist.ui.screens

import com.example.todolist.ui.components.translatedUiString

import com.example.todolist.ui.components.AutoTranslatedText
import com.example.todolist.ui.components.AutoTranslatedTemplate
import com.example.todolist.ui.components.translateUiText

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todolist.model.BorderStyleMode
import com.example.todolist.model.BuiltInTaskCategories
import com.example.todolist.model.DefaultQuickTaskTemplateIds
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.CornerStyleMode
import com.example.todolist.model.FontScaleMode
import com.example.todolist.model.LayoutDensityMode
import com.example.todolist.model.LightSensorThreshold
import com.example.todolist.model.ProStatus
import com.example.todolist.model.ProximitySensorAction
import com.example.todolist.model.QuickTaskTemplates
import com.example.todolist.model.ShakeSecondAction
import com.example.todolist.model.ShakeSensitivity
import com.example.todolist.model.SubtaskItem
import com.example.todolist.model.TaskPriority
import com.example.todolist.model.TaskRecurrence
import com.example.todolist.model.TodoTask
import com.example.todolist.model.UserAccount
import com.example.todolist.model.serializeSubtasks
import com.example.todolist.ui.components.ProPaywallSheet
import com.example.todolist.ui.components.TaskColorSelector
import com.example.todolist.ui.components.TaskNotesWithImagesEditor
import com.example.todolist.ui.components.ThemePreviewCard
import com.example.todolist.ui.components.UserAvatarComponent
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.AvailableThemes
import com.example.todolist.ui.theme.DangerRed
import com.example.todolist.ui.theme.TaskColorChoices
import com.example.todolist.ui.theme.appTextFieldColors
import com.example.todolist.ui.theme.priorityColor
import com.example.todolist.util.LightSensorMath
import com.example.todolist.util.LocalizedStrings
import com.example.todolist.util.NotificationHelper
import com.example.todolist.util.ParsedSmartTask
import com.example.todolist.util.RememberAmbientLightSensor
import com.example.todolist.util.RememberProximitySensor
import com.example.todolist.util.RememberShakeMotionDetector
import com.example.todolist.util.VoiceAndShareHelper
import com.example.todolist.util.formatTaskDate
import com.example.todolist.util.formatTaskTime
import com.example.todolist.util.parseTaskTime
import com.example.todolist.util.triggerShakeHapticFeedback
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainDashboardContainer(
    theme: AppThemePalette,
    user: UserAccount,
    tasks: List<TodoTask>,
    strings: LocalizedStrings,
    isDarkMode: Boolean,
    notificationsEnabled: Boolean,
    selectedLanguageCode: String,
    colorblindMode: ColorblindMode = ColorblindMode.NONE,
    fontScaleMode: FontScaleMode = FontScaleMode.NORMAL,
    highContrastEnabled: Boolean = false,
    dyslexiaFriendlyEnabled: Boolean = false,
    leftHandedMode: Boolean = false,
    reduceMotion: Boolean = false,
    largeTouchTargets: Boolean = false,
    zenFocusMode: Boolean = false,
    borderStyleMode: BorderStyleMode = BorderStyleMode.SUBTLE,
    cornerStyleMode: CornerStyleMode = CornerStyleMode.ROUNDED,
    layoutDensityMode: LayoutDensityMode = LayoutDensityMode.COMFORTABLE,
    hapticFeedbackEnabled: Boolean = true,
    privacyBlurMode: Boolean = false,
    streakDays: Int = 1,
    shakeSensorEnabled: Boolean = true,
    shakeSensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM,
    shakeSecondAction: ShakeSecondAction = ShakeSecondAction.FILL_QUICK_TASK,
    shakeQuickTemplateId: String = "personal_task",
    shakeCustomQuickTaskTitle: String = "",
    shakeCustomQuickTaskCategory: String = "Personal",
    autoLightThemeSensorEnabled: Boolean = false,
    lightSensorThreshold: LightSensorThreshold = LightSensorThreshold.NORMAL,
    proximitySensorEnabled: Boolean = false,
    proximitySensorAction: ProximitySensorAction = ProximitySensorAction.TOGGLE_PRIVACY_BLUR,
    proStatus: ProStatus = ProStatus(),
    sharedTaskText: String? = null,
    onSharedTaskConsumed: () -> Unit = {},
    focusQuickAdd: Boolean = false,
    onQuickAddFocusConsumed: () -> Unit = {},
    onLinkWithGoogle: (String, String?) -> Unit = { _, _ -> },
    onUpdateUserPin: (String?) -> Unit = {},
    onExportJsonUri: (Uri) -> Unit = {},
    onImportJsonUri: (Uri) -> Unit = {},
    onQuickCreateSmartTask: (ParsedSmartTask) -> Unit = {},
    onScheduleTaskToday: (TodoTask) -> Unit = {},
    onMoveTaskKanban: (TodoTask, Int) -> Unit = { _, _ -> },
    initialTab: Int,
    onTabChanged: (Int) -> Unit,
    onPickProfilePhoto: () -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectTheme: (Int) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSelectColorblindMode: (ColorblindMode) -> Unit = {},
    onSelectFontScaleMode: (FontScaleMode) -> Unit = {},
    onToggleHighContrast: (Boolean) -> Unit = {},
    onToggleDyslexiaFriendly: (Boolean) -> Unit = {},
    onToggleLeftHandedMode: (Boolean) -> Unit = {},
    onToggleReduceMotion: (Boolean) -> Unit = {},
    onToggleLargeTouchTargets: (Boolean) -> Unit = {},
    onToggleZenFocusMode: (Boolean) -> Unit = {},
    onSelectBorderStyleMode: (BorderStyleMode) -> Unit = {},
    onSelectCornerStyleMode: (CornerStyleMode) -> Unit = {},
    onSelectLayoutDensityMode: (LayoutDensityMode) -> Unit = {},
    onToggleHapticFeedback: (Boolean) -> Unit = {},
    onTogglePrivacyBlur: (Boolean) -> Unit = {},
    onToggleShakeSensor: (Boolean) -> Unit = {},
    onSelectShakeSensitivity: (ShakeSensitivity) -> Unit = {},
    onSelectShakeSecondAction: (ShakeSecondAction) -> Unit = {},
    onSelectShakeQuickTemplate: (String) -> Unit = {},
    onUpdateShakeCustomQuickTask: (String, String) -> Unit = { _, _ -> },
    onToggleAutoLightThemeSensor: (Boolean) -> Unit = {},
    onSelectLightSensorThreshold: (LightSensorThreshold) -> Unit = {},
    onToggleProximitySensor: (Boolean) -> Unit = {},
    onSelectProximitySensorAction: (ProximitySensorAction) -> Unit = {},
    onRescheduleOverdueTasks: () -> Int = { 0 },
    onImportBackupTasks: (String) -> Int = { 0 },
    onTasksSynced: () -> Unit = {},
    onResetDefaultPreferences: () -> Unit,
    onToggleTask: (TodoTask) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onTogglePin: (TodoTask) -> Unit = {},
    onMoveTaskUp: (TodoTask) -> Unit = {},
    onMoveTaskDown: (TodoTask) -> Unit = {},
    onRestoreTask: (Int) -> Unit = {},
    onDeletePermanently: (Int) -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    onAddTask: (
        title: String,
        desc: String,
        category: String,
        time: String,
        dueDate: String,
        colorHex: String,
        priority: Int,
        recurrence: String,
        subtasksJson: String,
        isPinned: Boolean,
        reminderEnabled: Boolean,
        attachmentImagePath: String?
    ) -> Unit,
    onChangeTaskColor: (Int, String) -> Unit,
    onAssignDateToTask: (TodoTask, LocalDate) -> Unit = { _, _ -> },
    onOpenDetail: (TodoTask) -> Unit,
    onSwitchUserOrLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }
    fun openTab(tab: Int) {
        selectedTab = tab
        onTabChanged(tab)
    }

    var showAddSheet by remember { mutableStateOf(false) }
    var shakeFilledTaskInWindow by remember { mutableStateOf(false) }
    var showUserSettingsSheet by remember { mutableStateOf(false) }
    var showQuickTemplatePicker by remember { mutableStateOf(false) }
    var paywallFeatureName by remember { mutableStateOf<String?>(null) }
    var loadingQuickTemplateId by remember { mutableStateOf<String?>(null) }
    var undoDeletedTask by remember { mutableStateOf<Pair<Int, String>?>(null) }

    LaunchedEffect(undoDeletedTask) {
        if (undoDeletedTask != null) {
            delay(4500L)
            undoDeletedTask = null
        }
    }

    val handleDeleteTaskWithUndo: (Int) -> Unit = { taskId ->
        val deletedTitle = tasks.firstOrNull { it.id == taskId }?.title ?: "Tarea"
        onDeleteTask(taskId)
        undoDeletedTask = taskId to deletedTitle
    }

    var newTitle by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var newAttachmentImagePath by remember { mutableStateOf<String?>(null) }
    var newCategory by remember { mutableStateOf("Personal") }
    var newDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var newHour by remember { mutableIntStateOf(LocalTime.now().hour) }
    var newMinute by remember { mutableIntStateOf(LocalTime.now().minute) }
    var newColor by remember { mutableStateOf(TaskColorChoices.first().hex) }
    var newPriority by remember { mutableIntStateOf(TaskPriority.MEDIUM.level) }
    var newRecurrence by remember { mutableStateOf(TaskRecurrence.NONE.code) }
    var newPinned by remember { mutableStateOf(false) }
    var newReminder by remember { mutableStateOf(false) }
    val newSubtasks = remember { mutableStateListOf<SubtaskItem>() }
    var draftSubtaskText by remember { mutableStateOf("") }
    var addTaskErrorMsg by remember { mutableStateOf("") }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val quickTemplatePreferences = remember(user.id) {
        context.getSharedPreferences("quick_task_templates_${user.id}", android.content.Context.MODE_PRIVATE)
    }
    val selectedQuickTemplateIds = remember(user.id) {
        mutableStateListOf<String>().apply {
            val savedIds = quickTemplatePreferences.getStringSet("selected_ids", null)
            val availableIds = QuickTaskTemplates.map { it.id }.toSet()
            addAll(savedIds?.filter { it in availableIds } ?: DefaultQuickTaskTemplateIds)
        }
    }
    val missingTaskTitleToast = translatedUiString("Por favor escribe al menos el título de la tarea")

    fun setQuickTemplateSelected(templateId: String, selected: Boolean) {
        if (selected && templateId !in selectedQuickTemplateIds) {
            selectedQuickTemplateIds.add(templateId)
        } else if (!selected) {
            selectedQuickTemplateIds.remove(templateId)
        }
        quickTemplatePreferences.edit()
            .putStringSet("selected_ids", selectedQuickTemplateIds.toSet())
            .apply()
    }

    fun resetAddTaskForm() {
        newTitle = ""
        newDesc = ""
        newAttachmentImagePath = null
        newCategory = "Personal"
        newDate = LocalDate.now().toString()
        val nowTime = LocalTime.now()
        newHour = nowTime.hour
        newMinute = nowTime.minute
        newColor = TaskColorChoices.first().hex
        newPriority = TaskPriority.MEDIUM.level
        newRecurrence = TaskRecurrence.NONE.code
        newPinned = false
        newReminder = false
        newSubtasks.clear()
        draftSubtaskText = ""
        addTaskErrorMsg = ""
        shakeFilledTaskInWindow = false
    }

    fun saveCurrentFormTaskFromShake(): Boolean {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isBlank()) return false
        val timeFormatted = formatTaskTime(newHour, newMinute)
        onAddTask(
            cleanTitle,
            if (newDesc.isBlank()) "Sin notas adicionales." else newDesc,
            newCategory,
            timeFormatted,
            newDate,
            newColor,
            newPriority,
            newRecurrence,
            serializeSubtasks(newSubtasks),
            newPinned,
            newReminder,
            newAttachmentImagePath
        )
        if (newReminder && notificationsEnabled) {
            NotificationHelper.sendTaskNotification(
                context = context,
                notificationId = (System.currentTimeMillis() % 100000).toInt(),
                title = cleanTitle,
                category = newCategory,
                time = timeFormatted,
                priorityLevel = newPriority
            )
        }
        resetAddTaskForm()
        showAddSheet = false
        Toast.makeText(
            context,
            "3er agitado: Tarea guardada ($cleanTitle)",
            Toast.LENGTH_SHORT
        ).show()
        return true
    }

    fun applyConfiguredShakeQuickTaskToForm() {
        if (shakeQuickTemplateId == ShakeSecondAction.CUSTOM_TEMPLATE_ID &&
            shakeCustomQuickTaskTitle.isNotBlank()
        ) {
            newTitle = shakeCustomQuickTaskTitle.trim()
            newDesc = "Tarea rápida creada con sensor de movimiento"
            newCategory = shakeCustomQuickTaskCategory.ifBlank { "Personal" }
            newPriority = TaskPriority.MEDIUM.level
            newRecurrence = TaskRecurrence.NONE.code
            newColor = TaskColorChoices.first().hex
            newSubtasks.clear()
            addTaskErrorMsg = ""
            shakeFilledTaskInWindow = true
            Toast.makeText(
                context,
                "2do agitado: Tarea rápida lista (${newTitle}). Agita otra vez para guardar.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val tpl = QuickTaskTemplates.firstOrNull { it.id == shakeQuickTemplateId }
            ?: QuickTaskTemplates.first()
        coroutineScope.launch {
            loadingQuickTemplateId = tpl.id
            try {
                newTitle = translateUiText(tpl.defaultTitle, selectedLanguageCode)
                newDesc = translateUiText(tpl.defaultDesc, selectedLanguageCode)
                newCategory = tpl.category
                newPriority = tpl.priority
                newRecurrence = tpl.recurrence
                newColor = tpl.colorHex
                newSubtasks.clear()
                tpl.subtasks.forEachIndexed { idx, s ->
                    newSubtasks.add(
                        SubtaskItem(
                            id = "${System.currentTimeMillis()}_$idx",
                            title = translateUiText(s, selectedLanguageCode),
                            isCompleted = false
                        )
                    )
                }
                addTaskErrorMsg = ""
                shakeFilledTaskInWindow = true
                Toast.makeText(
                    context,
                    "2do agitado: Tarea rápida lista (${newTitle}). Agita otra vez para guardar.",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                loadingQuickTemplateId = null
            }
        }
    }

    fun saveConfiguredShakeQuickTaskImmediately() {
        val todayIso = LocalDate.now().toString()
        val nowTime = LocalTime.now()
        val formattedTime = formatTaskTime(nowTime.hour, nowTime.minute)

        if (shakeQuickTemplateId == ShakeSecondAction.CUSTOM_TEMPLATE_ID &&
            shakeCustomQuickTaskTitle.isNotBlank()
        ) {
            val cleanTitle = shakeCustomQuickTaskTitle.trim()
            val cleanCategory = shakeCustomQuickTaskCategory.ifBlank { "Personal" }
            onAddTask(
                cleanTitle,
                "Tarea rápida creada al agitar el teléfono",
                cleanCategory,
                formattedTime,
                todayIso,
                TaskColorChoices.first().hex,
                TaskPriority.MEDIUM.level,
                TaskRecurrence.NONE.code,
                "",
                false,
                false,
                null
            )
            resetAddTaskForm()
            showAddSheet = false
            Toast.makeText(
                context,
                "Tarea rápida guardada: $cleanTitle",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val tpl = QuickTaskTemplates.firstOrNull { it.id == shakeQuickTemplateId }
            ?: QuickTaskTemplates.first()
        coroutineScope.launch {
            val translatedTitle = translateUiText(tpl.defaultTitle, selectedLanguageCode)
            val translatedDesc = translateUiText(tpl.defaultDesc, selectedLanguageCode)
            val translatedSubtasks = tpl.subtasks.mapIndexed { idx, s ->
                SubtaskItem(
                    id = "${System.currentTimeMillis()}_$idx",
                    title = translateUiText(s, selectedLanguageCode),
                    isCompleted = false
                )
            }
            onAddTask(
                translatedTitle,
                translatedDesc,
                tpl.category,
                formattedTime,
                todayIso,
                tpl.colorHex,
                tpl.priority,
                tpl.recurrence,
                serializeSubtasks(translatedSubtasks),
                false,
                false,
                null
            )
            resetAddTaskForm()
            showAddSheet = false
            Toast.makeText(
                context,
                "Tarea rápida guardada: $translatedTitle",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Lógica condicional (if / else) al detectar que el usuario agita el teléfono:
     * 1er agitado (`!showAddSheet`): Abre la ventana de Nueva Tarea de forma segura.
     * 2do agitado (`showAddSheet` y `!shakeFilledTaskInWindow`): Ejecuta la segunda función elegida en Ajustes
     *             (por defecto, pone la tarea rápida predeterminada o la escogida por el usuario).
     * 3er agitado (`showAddSheet` y `shakeFilledTaskInWindow`): Guarda automáticamente la tarea en la base de datos y cierra la ventana.
     */
    fun handlePhoneShake() {
        triggerShakeHapticFeedback(context, hapticFeedbackEnabled)

        if (!showAddSheet) {
            if (showUserSettingsSheet) showUserSettingsSheet = false
            if (showQuickTemplatePicker) showQuickTemplatePicker = false
            if (paywallFeatureName != null) paywallFeatureName = null

            addTaskErrorMsg = ""
            shakeFilledTaskInWindow = false
            showAddSheet = true
            Toast.makeText(
                context,
                "1er agitado: Ventana de tarea abierta",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            if (showQuickTemplatePicker) showQuickTemplatePicker = false
            if (loadingQuickTemplateId != null) return

            if (shakeSecondAction == ShakeSecondAction.FILL_QUICK_TASK) {
                if (shakeFilledTaskInWindow && newTitle.isNotBlank()) {
                    // 3er agitado: guardar la tarea que ya quedó preparada en la ventana
                    saveCurrentFormTaskFromShake()
                } else {
                    // 2do agitado: poner la tarea rápida en la ventana
                    applyConfiguredShakeQuickTaskToForm()
                }
            } else if (shakeSecondAction == ShakeSecondAction.AUTO_CREATE_QUICK_TASK) {
                saveConfiguredShakeQuickTaskImmediately()
            } else if (shakeSecondAction == ShakeSecondAction.CLEAR_FORM) {
                resetAddTaskForm()
                Toast.makeText(context, "Formulario limpiado al agitar", Toast.LENGTH_SHORT).show()
            } else if (shakeSecondAction == ShakeSecondAction.CLOSE_WINDOW) {
                addTaskErrorMsg = ""
                shakeFilledTaskInWindow = false
                showAddSheet = false
                Toast.makeText(context, "Ventana de tarea cerrada al agitar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    RememberShakeMotionDetector(
        enabled = shakeSensorEnabled,
        sensitivity = shakeSensitivity,
        onShakeDetected = { handlePhoneShake() }
    )

    // ==================== SENSOR DE LUZ AMBIENTAL (TYPE_LIGHT) Y PROXIMIDAD (TYPE_PROXIMITY) ====================
    var liveAmbientLux by remember { mutableStateOf<Float?>(null) }
    var lastLightThemeSwitchMillis by remember { mutableLongStateOf(0L) }
    var liveProximityNear by remember { mutableStateOf(false) }
    var lastProximityTriggerMillis by remember { mutableLongStateOf(0L) }

    fun executeProximityAction(isNear: Boolean, simulated: Boolean = false) {
        val now = System.currentTimeMillis()
        if (proximitySensorAction == ProximitySensorAction.PRIVACY_WHILE_COVERED && !simulated) {
            if (isNear != privacyBlurMode) {
                onTogglePrivacyBlur(isNear)
            }
            return
        }

        if (!isNear) return
        if (!simulated && (now - lastProximityTriggerMillis) < 1000L) return
        lastProximityTriggerMillis = now

        triggerShakeHapticFeedback(context, hapticFeedbackEnabled)
        when (proximitySensorAction) {
            ProximitySensorAction.TOGGLE_PRIVACY_BLUR,
            ProximitySensorAction.PRIVACY_WHILE_COVERED -> {
                val nextPrivacy = !privacyBlurMode
                onTogglePrivacyBlur(nextPrivacy)
                Toast.makeText(
                    context,
                    if (nextPrivacy) "Sensor de proximidad: Modo Privacidad activado"
                    else "Sensor de proximidad: Modo Privacidad desactivado",
                    Toast.LENGTH_SHORT
                ).show()
            }
            ProximitySensorAction.TOGGLE_ZEN_FOCUS -> {
                val nextZen = !zenFocusMode
                onToggleZenFocusMode(nextZen)
                Toast.makeText(
                    context,
                    if (nextZen) "Sensor de proximidad: Modo Enfoque Zen activado"
                    else "Sensor de proximidad: Modo Enfoque Zen desactivado",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    RememberAmbientLightSensor(
        enabled = autoLightThemeSensorEnabled || selectedTab == 3,
        onLuxChanged = { lux ->
            liveAmbientLux = lux
            if (autoLightThemeSensorEnabled) {
                val now = System.currentTimeMillis()
                if ((now - lastLightThemeSwitchMillis) >= 2200L) {
                    val targetDark = LightSensorMath.resolveTargetDarkMode(
                        lux = lux,
                        currentIsDark = isDarkMode,
                        threshold = lightSensorThreshold
                    )
                    if (targetDark != null && targetDark != isDarkMode) {
                        lastLightThemeSwitchMillis = now
                        onToggleDarkMode(targetDark)
                    }
                }
            }
        }
    )

    RememberProximitySensor(
        enabled = proximitySensorEnabled || selectedTab == 3,
        onProximityChanged = { isNear, _ ->
            val wasNear = liveProximityNear
            liveProximityNear = isNear
            if (proximitySensorEnabled) {
                if (proximitySensorAction == ProximitySensorAction.PRIVACY_WHILE_COVERED) {
                    executeProximityAction(isNear = isNear, simulated = false)
                } else if (!wasNear && isNear) {
                    executeProximityAction(isNear = true, simulated = false)
                }
            }
        }
    )

    val sheetSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val parsed = VoiceAndShareHelper.parseSmartTaskInput(spoken)
                newTitle = parsed.cleanTitle
                newCategory = parsed.category
                newPriority = parsed.priority
                newDate = parsed.dueDate
                val t = parseTaskTime(parsed.time)
                newHour = t.hour
                newMinute = t.minute
                addTaskErrorMsg = ""
                Toast.makeText(
                    context,
                    "🎤 Voz detectada: ${parsed.cleanTitle} (${parsed.category})",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        containerColor = theme.bgColor,
        floatingActionButtonPosition = if (leftHandedMode) FabPosition.Start else FabPosition.End,
        floatingActionButton = {
            if (selectedTab != 2 && selectedTab != 3) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = theme.primaryAccent,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = if (largeTouchTargets) Modifier.size(64.dp) else Modifier
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = translatedUiString("Nueva Tarea"),
                        modifier = Modifier.size(if (largeTouchTargets) 34.dp else 28.dp)
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = theme.cardColor,
                tonalElevation = 10.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { openTab(0) },
                    icon = { Icon(Icons.Default.Home, contentDescription = strings.navSummary) },
                    label = { Text(strings.navSummary) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = theme.primaryAccent,
                        selectedTextColor = theme.primaryAccent,
                        unselectedIconColor = theme.textSecondary,
                        unselectedTextColor = theme.textSecondary,
                        indicatorColor = theme.secondaryAccent
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { openTab(1) },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = strings.navMyTasks) },
                    label = { Text(strings.navMyTasks) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = theme.primaryAccent,
                        selectedTextColor = theme.primaryAccent,
                        unselectedIconColor = theme.textSecondary,
                        unselectedTextColor = theme.textSecondary,
                        indicatorColor = theme.secondaryAccent
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { openTab(2) },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = strings.navCalendar) },
                    label = { Text(strings.navCalendar) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = theme.primaryAccent,
                        selectedTextColor = theme.primaryAccent,
                        unselectedIconColor = theme.textSecondary,
                        unselectedTextColor = theme.textSecondary,
                        indicatorColor = theme.secondaryAccent
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { openTab(3) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = strings.navSettings) },
                    label = { Text(strings.navSettings) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = theme.primaryAccent,
                        selectedTextColor = theme.primaryAccent,
                        unselectedIconColor = theme.textSecondary,
                        unselectedTextColor = theme.textSecondary,
                        indicatorColor = theme.secondaryAccent
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeSummaryTab(
                    theme = theme,
                    user = user,
                    tasks = tasks,
                    strings = strings,
                    notificationsEnabled = notificationsEnabled,
                    colorblindMode = colorblindMode,
                    highContrast = highContrastEnabled,
                    dyslexiaFriendly = dyslexiaFriendlyEnabled,
                    reduceMotion = reduceMotion,
                    largeTouchTargets = largeTouchTargets,
                    zenFocusMode = zenFocusMode,
                    streakDays = streakDays,
                    privacyBlurMode = privacyBlurMode,
                    onToggleZenMode = onToggleZenFocusMode,
                    onRescheduleOverdueTasks = onRescheduleOverdueTasks,
                    onQuickCreateSmartTask = onQuickCreateSmartTask,
                    onScheduleTaskToday = onScheduleTaskToday,
                    sharedTaskText = sharedTaskText,
                    onSharedTaskConsumed = onSharedTaskConsumed,
                    focusQuickAdd = focusQuickAdd,
                    onQuickAddFocusConsumed = onQuickAddFocusConsumed,
                    onToggleTask = onToggleTask,
                    onDeleteTask = handleDeleteTaskWithUndo,
                    onTogglePin = onTogglePin,
                    onMoveTaskUp = onMoveTaskUp,
                    onMoveTaskDown = onMoveTaskDown,
                    onOpenDetail = onOpenDetail,
                    onOpenTopUserConfig = { showUserSettingsSheet = true }
                )

                1 -> AllTasksSearchTab(
                    theme = theme,
                    user = user,
                    tasks = tasks,
                    strings = strings,
                    colorblindMode = colorblindMode,
                    highContrast = highContrastEnabled,
                    dyslexiaFriendly = dyslexiaFriendlyEnabled,
                    largeTouchTargets = largeTouchTargets,
                    hasProAccess = proStatus.hasProAccess,
                    onRequestProPaywall = { paywallFeatureName = it },
                    onToggleTask = onToggleTask,
                    onDeleteTask = handleDeleteTaskWithUndo,
                    onTogglePin = onTogglePin,
                    onMoveTaskUp = onMoveTaskUp,
                    onMoveTaskDown = onMoveTaskDown,
                    onMoveTaskKanban = onMoveTaskKanban,
                    onRestoreTask = onRestoreTask,
                    onDeletePermanently = onDeletePermanently,
                    onEmptyTrash = onEmptyTrash,
                    onOpenDetail = onOpenDetail,
                    onOpenTopUserConfig = { showUserSettingsSheet = true }
                )

                2 -> CalendarTasksTab(
                    theme = theme,
                    tasks = tasks,
                    strings = strings,
                    colorblindMode = colorblindMode,
                    highContrast = highContrastEnabled,
                    dyslexiaFriendly = dyslexiaFriendlyEnabled,
                    largeTouchTargets = largeTouchTargets,
                    onToggleTask = onToggleTask,
                    onDeleteTask = handleDeleteTaskWithUndo,
                    onTogglePin = onTogglePin,
                    onOpenDetail = onOpenDetail,
                    onChangeTaskColor = onChangeTaskColor,
                    onAssignDateToTask = onAssignDateToTask,
                    onCreateTaskForDate = { selectedDate ->
                        newDate = selectedDate.toString()
                        showAddSheet = true
                    }
                )

                3 -> SettingsAndPreferencesTab(
                    theme = theme,
                    user = user,
                    tasks = tasks,
                    strings = strings,
                    isDarkMode = isDarkMode,
                    notificationsEnabled = notificationsEnabled,
                    selectedLanguageCode = selectedLanguageCode,
                    colorblindMode = colorblindMode,
                    fontScaleMode = fontScaleMode,
                    highContrastEnabled = highContrastEnabled,
                    dyslexiaFriendlyEnabled = dyslexiaFriendlyEnabled,
                    leftHandedMode = leftHandedMode,
                    reduceMotion = reduceMotion,
                    largeTouchTargets = largeTouchTargets,
                    zenFocusMode = zenFocusMode,
                    borderStyleMode = borderStyleMode,
                    cornerStyleMode = cornerStyleMode,
                    layoutDensityMode = layoutDensityMode,
                    hapticFeedbackEnabled = hapticFeedbackEnabled,
                    privacyBlurMode = privacyBlurMode,
                    shakeSensorEnabled = shakeSensorEnabled,
                    shakeSensitivity = shakeSensitivity,
                    shakeSecondAction = shakeSecondAction,
                    shakeQuickTemplateId = shakeQuickTemplateId,
                    shakeCustomQuickTaskTitle = shakeCustomQuickTaskTitle,
                    shakeCustomQuickTaskCategory = shakeCustomQuickTaskCategory,
                    autoLightThemeSensorEnabled = autoLightThemeSensorEnabled,
                    lightSensorThreshold = lightSensorThreshold,
                    liveAmbientLux = liveAmbientLux,
                    proximitySensorEnabled = proximitySensorEnabled,
                    proximitySensorAction = proximitySensorAction,
                    liveProximityNear = liveProximityNear,
                    proStatus = proStatus,
                    onOpenProPaywall = { paywallFeatureName = it },
                    onLinkWithGoogle = onLinkWithGoogle,
                    onUpdateUserPin = onUpdateUserPin,
                    onExportJsonUri = onExportJsonUri,
                    onImportJsonUri = onImportJsonUri,
                    onPickProfilePhoto = onPickProfilePhoto,
                    onRemoveProfilePhoto = onRemoveProfilePhoto,
                    onToggleDarkMode = onToggleDarkMode,
                    onSelectTheme = onSelectTheme,
                    onToggleNotifications = onToggleNotifications,
                    onSelectLanguage = onSelectLanguage,
                    onSelectColorblindMode = onSelectColorblindMode,
                    onSelectFontScaleMode = onSelectFontScaleMode,
                    onToggleHighContrast = onToggleHighContrast,
                    onToggleDyslexiaFriendly = onToggleDyslexiaFriendly,
                    onToggleLeftHandedMode = onToggleLeftHandedMode,
                    onToggleReduceMotion = onToggleReduceMotion,
                    onToggleLargeTouchTargets = onToggleLargeTouchTargets,
                    onToggleZenFocusMode = onToggleZenFocusMode,
                    onSelectBorderStyleMode = onSelectBorderStyleMode,
                    onSelectCornerStyleMode = onSelectCornerStyleMode,
                    onSelectLayoutDensityMode = onSelectLayoutDensityMode,
                    onToggleHapticFeedback = onToggleHapticFeedback,
                    onTogglePrivacyBlur = onTogglePrivacyBlur,
                    onToggleShakeSensor = onToggleShakeSensor,
                    onSelectShakeSensitivity = onSelectShakeSensitivity,
                    onSelectShakeSecondAction = onSelectShakeSecondAction,
                    onSelectShakeQuickTemplate = onSelectShakeQuickTemplate,
                    onUpdateShakeCustomQuickTask = onUpdateShakeCustomQuickTask,
                    onSimulatePhoneShake = { handlePhoneShake() },
                    onToggleAutoLightThemeSensor = onToggleAutoLightThemeSensor,
                    onSelectLightSensorThreshold = onSelectLightSensorThreshold,
                    onToggleProximitySensor = onToggleProximitySensor,
                    onSelectProximitySensorAction = onSelectProximitySensorAction,
                    onSimulateProximityTrigger = { executeProximityAction(isNear = true, simulated = true) },
                    onImportBackupTasks = onImportBackupTasks,
                    onTasksSynced = onTasksSynced,
                    onResetDefaultPreferences = onResetDefaultPreferences,
                    onLogout = onSwitchUserOrLogout
                )
            }

            // Barra flotante "Deshacer" al enviar una tarea a la papelera
            val pendingUndo = undoDeletedTask
            if (pendingUndo != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = theme.cardColor,
                    border = BorderStroke(1.5.dp, theme.primaryAccent),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AutoTranslatedText(
                                text = "🗑️ Enviada a la papelera",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = theme.textPrimary
                            )
                            Text(
                                text = pendingUndo.second,
                                fontSize = 11.sp,
                                color = theme.textSecondary,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                onRestoreTask(pendingUndo.first)
                                undoDeletedTask = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            AutoTranslatedText(
                                text = "↩ Deshacer",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // ==================== MODAL DE MONETIZACIÓN ÉTICA (PASE 24H GRATIS O PRO) ====================
    if (paywallFeatureName != null) {
        ProPaywallSheet(
            theme = theme,
            featureName = paywallFeatureName ?: "Funciones Pro",
            onDismiss = { paywallFeatureName = null }
        )
    }

    // ==================== MODAL SUPERIOR: ACCESO RÁPIDO A PERFIL Y PALETAS ====================
    if (showUserSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showUserSettingsSheet = false },
            containerColor = theme.cardColor,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        ) {
            val active = tasks.filter { !it.isDeleted }
            val completed = active.count { it.isCompleted }
            val pending = active.size - completed

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    UserAvatarComponent(
                        name = user.name,
                        imagePath = user.profileImagePath,
                        backgroundColor = theme.primaryAccent,
                        size = 64.dp,
                        fontSize = 26.sp,
                        showEditBadge = true,
                        onClick = onPickProfilePhoto
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = theme.textPrimary
                        )
                        Text(
                            text = user.email,
                            fontSize = 13.sp,
                            color = theme.textSecondary
                        )
                        Text(
                            text = strings.pendingAndCompletedCount(pending, completed),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = onPickProfilePhoto,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = theme.secondaryAccent,
                            contentColor = theme.primaryAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            strings.changePhoto,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!user.profileImagePath.isNullOrBlank()) {
                        TextButton(
                            onClick = onRemoveProfilePhoto,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(strings.removePhoto, fontSize = 12.sp, color = DangerRed)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = theme.surfaceBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.darkModeTitle,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary
                )
                AutoTranslatedTemplate(
                    "8 estilos · 10 variantes por estilo · {0}",
                    translatedUiString(if (isDarkMode) "Modo oscuro" else "Modo claro"),
                    fontSize = 12.sp,
                    color = theme.textSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                AvailableThemes.distinctBy { it.familyId }.forEach { family ->
                    val familyPalettes = AvailableThemes.filter {
                        it.familyId == family.familyId && it.isDark == isDarkMode
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AutoTranslatedText(
                            text = family.familyLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(familyPalettes, key = { it.id }) { itemTheme ->
                                ThemePreviewCard(
                                    itemTheme = itemTheme,
                                    isSelected = itemTheme.id == theme.id,
                                    onClick = { onSelectTheme(itemTheme.id) },
                                    colorblindMode = colorblindMode,
                                    highContrast = highContrastEnabled,
                                    dyslexiaFriendly = dyslexiaFriendlyEnabled,
                                    largeTouchTargets = largeTouchTargets,
                                    borderStyleMode = borderStyleMode,
                                    cornerStyleMode = cornerStyleMode,
                                    layoutDensityMode = layoutDensityMode
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showUserSettingsSheet = false
                            onSwitchUserOrLogout()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, theme.primaryAccent)
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = theme.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoTranslatedText("Cambiar Cuenta",
                            color = theme.primaryAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = {
                            showUserSettingsSheet = false
                            openTab(3)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                    ) {
                        Text(
                            strings.navSettings,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    // ==================== MODAL INFERIOR: AGREGAR NUEVA TAREA COMPLETA ====================
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                addTaskErrorMsg = ""
                shakeFilledTaskInWindow = false
                showAddSheet = false
            },
            containerColor = theme.cardColor,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AutoTranslatedTemplate(
                            "Nueva Tarea para {0}", user.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = theme.textPrimary
                        )
                        AutoTranslatedText(text = "Los campos con (*) son obligatorios",
                            fontSize = 12.sp,
                            color = theme.textSecondary
                        )
                    }

                    IconButton(onClick = { newPinned = !newPinned }) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = translatedUiString("Fijar"),
                            tint = if (newPinned) theme.primaryAccent else theme.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (shakeSensorEnabled && shakeSecondAction != ShakeSecondAction.NONE) {
                    val isThirdShakeReady =
                        shakeSecondAction == ShakeSecondAction.FILL_QUICK_TASK &&
                            shakeFilledTaskInWindow &&
                            newTitle.isNotBlank()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = theme.primaryAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { handlePhoneShake() }
                    ) {
                        if (isThirdShakeReady) {
                            AutoTranslatedText(
                                text = "3er agitado listo • Agita otra vez (o toca aquí) para guardar esta tarea",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.primaryAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        } else {
                            AutoTranslatedTemplate(
                                "Sensor activo • Agita otra vez (o toca aquí): {0}",
                                translatedUiString(shakeSecondAction.labelEs),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.primaryAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Plantillas rápidas: nombres y categorías se traducen; el contenido seleccionado
                // se traduce antes de colocarlo en los campos de la tarea.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoTranslatedText(
                        text = "⚡ Plantillas rápidas",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.primaryAccent
                    )
                    TextButton(
                        onClick = { showQuickTemplatePicker = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = translatedUiString("Elegir plantillas"),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        AutoTranslatedText("Editar lista", fontSize = 11.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val visibleQuickTemplates = QuickTaskTemplates.filter { it.id in selectedQuickTemplateIds }
                if (visibleQuickTemplates.isEmpty()) {
                    AutoTranslatedText(
                        "No hay plantillas visibles. Usa ‘Editar lista’ para elegir algunas.",
                        fontSize = 11.sp,
                        color = theme.textSecondary
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleQuickTemplates, key = { it.id }) { tpl ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = theme.secondaryAccent,
                                border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.4f)),
                                modifier = Modifier.clickable(enabled = loadingQuickTemplateId == null) {
                                coroutineScope.launch {
                                    loadingQuickTemplateId = tpl.id
                                    try {
                                        val translatedTitle = translateUiText(tpl.defaultTitle, selectedLanguageCode)
                                        val translatedDescription = translateUiText(tpl.defaultDesc, selectedLanguageCode)
                                        val translatedSubtasks = tpl.subtasks.map {
                                            translateUiText(it, selectedLanguageCode)
                                        }
                                        newTitle = translatedTitle
                                        newDesc = translatedDescription
                                        newCategory = tpl.category
                                        newPriority = tpl.priority
                                        newRecurrence = tpl.recurrence
                                        newColor = tpl.colorHex
                                        addTaskErrorMsg = ""
                                        newSubtasks.clear()
                                        translatedSubtasks.forEachIndexed { idx, subtaskTitle ->
                                            newSubtasks.add(
                                                SubtaskItem(
                                                    id = "${System.currentTimeMillis()}_$idx",
                                                    title = subtaskTitle,
                                                    isCompleted = false
                                                )
                                            )
                                        }
                                    } finally {
                                        loadingQuickTemplateId = null
                                    }
                                }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (loadingQuickTemplateId == tpl.id) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(13.dp),
                                                strokeWidth = 2.dp,
                                                color = theme.primaryAccent
                                            )
                                            Spacer(Modifier.width(5.dp))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = theme.primaryAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                        }
                                        AutoTranslatedText(
                                            text = tpl.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = theme.primaryAccent,
                                            maxLines = 1
                                        )
                                    }
                                    AutoTranslatedText(
                                        text = tpl.category,
                                        fontSize = 9.sp,
                                        color = theme.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = {
                            newTitle = it
                            if (it.isNotBlank()) addTaskErrorMsg = ""
                        },
                        label = {
                            AutoTranslatedText("Título de la tarea *",
                                color = if (addTaskErrorMsg.isNotEmpty()) DangerRed else theme.textSecondary
                            )
                        },
                        isError = addTaskErrorMsg.isNotEmpty(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = appTextFieldColors(
                            theme = theme,
                            accent = theme.primaryAccent,
                            isError = addTaskErrorMsg.isNotEmpty(),
                            containerColor = theme.bgColor
                        )
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = theme.secondaryAccent,
                        border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .size(52.dp)
                            .clickable {
                                runCatching {
                                    sheetSpeechLauncher.launch(
                                        VoiceAndShareHelper.createSpeechRecognizerIntent(selectedLanguageCode)
                                    )
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "Dictado por voz no disponible en este dispositivo",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = translatedUiString("Dictar por voz"),
                                tint = theme.primaryAccent
                            )
                        }
                    }
                }

                if (addTaskErrorMsg.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DangerRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, DangerRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AutoTranslatedText(
                            text = addTaskErrorMsg,
                            color = DangerRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TaskNotesWithImagesEditor(
                    theme = theme,
                    accentColor = theme.primaryAccent,
                    description = newDesc,
                    onDescriptionChange = { newDesc = it },
                    attachmentImagePath = newAttachmentImagePath,
                    onAttachmentPathChange = { newAttachmentImagePath = it },
                    label = "Notas o descripción (con imágenes)",
                    placeholder = "Escribe aquí tus notas, apuntes o detalles y adjunta imágenes para esta actividad...",
                    minTextHeightDp = 86
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Nivel de Prioridad
                AutoTranslatedText("Nivel de Prioridad",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskPriority.entries.forEach { prio ->
                        val selected = newPriority == prio.level
                        val pColor = priorityColor(prio.level, colorblindMode)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pColor else theme.surfaceBorder,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { newPriority = prio.level }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AutoTranslatedText(
                                    text = "${prio.badgeSymbol} ${prio.labelEs}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else theme.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Categoría
                AutoTranslatedText("Categoría",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                val categories = BuiltInTaskCategories
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = newCategory == cat
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) theme.primaryAccent else theme.bgColor,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) theme.primaryAccent else theme.surfaceBorder
                            ),
                            modifier = Modifier.clickable { newCategory = cat }
                        ) {
                            AutoTranslatedText(
                                text = cat,
                                color = if (isSelected) Color.White else theme.textPrimary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Repetición (Recurrencia)
                AutoTranslatedText("Repetición (Hábito / Rutina)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskRecurrence.entries.forEach { rec ->
                        val isSelected = newRecurrence == rec.code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) theme.primaryAccent else theme.surfaceBorder,
                            modifier = Modifier.clickable { newRecurrence = rec.code }
                        ) {
                            AutoTranslatedText(
                                text = rec.labelEs,
                                color = if (isSelected) Color.White else theme.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Subtareas iniciales opcionales
                AutoTranslatedTemplate(
                    "Subtareas / Pasos ({0})",
                    newSubtasks.size.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                newSubtasks.forEachIndexed { idx, sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                    Text("• ${sub.title}", fontSize = 12.sp, color = theme.textPrimary)
                        IconButton(
                            onClick = { newSubtasks.removeAt(idx) },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftSubtaskText,
                        onValueChange = { draftSubtaskText = it },
                        placeholder = { AutoTranslatedText("Agregar subtarea...", fontSize = 12.sp, color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                        colors = appTextFieldColors(
                            theme = theme,
                            accent = theme.primaryAccent,
                            containerColor = theme.bgColor
                        )
                    )
                    FilledTonalButton(
                        onClick = {
                            if (draftSubtaskText.isNotBlank()) {
                                newSubtasks.add(
                                    SubtaskItem(
                                        id = System.currentTimeMillis().toString(),
                                        title = draftSubtaskText.trim(),
                                        isCompleted = false
                                    )
                                )
                                draftSubtaskText = ""
                            }
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = theme.secondaryAccent,
                            contentColor = theme.primaryAccent
                        )
                    ) {
                        AutoTranslatedText("+ Paso", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.primaryAccent)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Fecha y Hora + Recordatorio Local
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val date = LocalDate.parse(newDate)
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    newDate = LocalDate.of(year, month + 1, day).toString()
                                },
                                date.year,
                                date.monthValue - 1,
                                date.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AutoTranslatedText("Fecha", fontSize = 11.sp, color = theme.textSecondary)
                            Text(
                                formatTaskDate(newDate, selectedLanguageCode),
                                fontSize = 12.sp,
                                color = theme.primaryAccent
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    newHour = hour
                                    newMinute = minute
                                },
                                newHour,
                                newMinute,
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AutoTranslatedText("Hora", fontSize = 11.sp, color = theme.textSecondary)
                            Text(
                                formatTaskTime(newHour, newMinute),
                                fontSize = 12.sp,
                                color = theme.primaryAccent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = theme.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoTranslatedText(text = "Programar alarma y recordatorio",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                    }
                    Switch(
                        checked = newReminder,
                        onCheckedChange = { newReminder = it }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                AutoTranslatedText("Color de la tarea", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                TaskColorSelector(
                    theme = theme,
                    selectedHex = newColor,
                    onSelectColor = { newColor = it },
                    colorblindMode = colorblindMode
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (newTitle.isBlank()) {
                            addTaskErrorMsg = "⚠️ Debes escribir como mínimo el título de la tarea para poder guardarla."
                            Toast.makeText(
                                context,
                                missingTaskTitleToast,
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val timeFormatted = formatTaskTime(newHour, newMinute)
                            onAddTask(
                                newTitle,
                                if (newDesc.isBlank()) "Sin notas adicionales." else newDesc,
                                newCategory,
                                timeFormatted,
                                newDate,
                                newColor,
                                newPriority,
                                newRecurrence,
                                serializeSubtasks(newSubtasks),
                                newPinned,
                                newReminder,
                                newAttachmentImagePath
                            )
                            if (newReminder && notificationsEnabled) {
                                NotificationHelper.sendTaskNotification(
                                    context = context,
                                    notificationId = (System.currentTimeMillis() % 100000).toInt(),
                                    title = newTitle,
                                    category = newCategory,
                                    time = timeFormatted,
                                    priorityLevel = newPriority
                                )
                            }
                            newTitle = ""
                            newDesc = ""
                            newAttachmentImagePath = null
                            addTaskErrorMsg = ""
                            newDate = LocalDate.now().toString()
                            newHour = LocalTime.now().hour
                            newMinute = LocalTime.now().minute
                            newColor = TaskColorChoices.first().hex
                            newPriority = TaskPriority.MEDIUM.level
                            newRecurrence = TaskRecurrence.NONE.code
                            newPinned = false
                            newReminder = false
                            newSubtasks.clear()
                            draftSubtaskText = ""
                            shakeFilledTaskInWindow = false
                            showAddSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                ) {
                    AutoTranslatedText("Guardar Tarea",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    if (showQuickTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showQuickTemplatePicker = false },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedText(
                    "Elegir plantillas rápidas",
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            },
            text = {
                val templatesByCategory = BuiltInTaskCategories.mapNotNull { category ->
                    val templates = QuickTaskTemplates.filter { it.category == category }
                    if (templates.isNotEmpty()) category to templates else null
                }
                Column {
                    AutoTranslatedText(
                        "Selecciona cuáles quieres ver al crear una tarea. Cada plantilla muestra su categoría.",
                        fontSize = 13.sp,
                        color = theme.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    AutoTranslatedTemplate(
                        "{0} seleccionadas para acceso rápido",
                        selectedQuickTemplateIds.size.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.primaryAccent
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 470.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        templatesByCategory.forEach { (category, templates) ->
                            item(key = "category_$category") {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AutoTranslatedText(
                                            category,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = theme.primaryAccent
                                        )
                                        Spacer(Modifier.weight(1f))
                                        AutoTranslatedTemplate(
                                            "{0} plantillas",
                                            templates.size.toString(),
                                            fontSize = 10.sp,
                                            color = theme.textSecondary
                                        )
                                    }
                                    Spacer(Modifier.height(7.dp))
                                    HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.7f))
                                    Spacer(Modifier.height(5.dp))
                                }
                            }
                            items(templates, key = { it.id }) { tpl ->
                                val isSelected = tpl.id in selectedQuickTemplateIds
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) theme.secondaryAccent else theme.bgColor,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) theme.primaryAccent.copy(alpha = 0.4f)
                                        else theme.surfaceBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { setQuickTemplateSelected(tpl.id, !isSelected) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(theme.primaryAccent.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = theme.primaryAccent,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(top = 1.dp)
                                        ) {
                                            AutoTranslatedText(
                                                text = tpl.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = theme.textPrimary,
                                                maxLines = 2
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            AutoTranslatedText(
                                                tpl.defaultDesc,
                                                fontSize = 11.sp,
                                                color = theme.textSecondary,
                                                maxLines = 2
                                            )
                                        }
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = null,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickTemplatePicker = false }) {
                    AutoTranslatedText("Listo", color = theme.primaryAccent)
                }
            }
        )
    }
}
