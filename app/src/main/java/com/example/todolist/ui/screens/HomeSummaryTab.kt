package com.example.todolist.ui.screens

import com.example.todolist.ui.components.translatedUiString

import com.example.todolist.ui.components.AutoTranslatedText
import com.example.todolist.ui.components.AutoTranslatedTemplate
import com.example.todolist.ui.components.formatTranslatedTemplate
import com.example.todolist.ui.components.translatedUiTemplate

import android.app.Activity
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.todolist.model.BorderStyleMode
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.TaskPriority
import com.example.todolist.model.TodoTask
import com.example.todolist.model.UserAccount
import com.example.todolist.model.calculateSmartScore
import com.example.todolist.model.explainDailySuggestionReason
import com.example.todolist.ui.components.TaskCardComponent
import com.example.todolist.ui.components.UserAvatarComponent
import com.example.todolist.ui.theme.AccentGreen
import com.example.todolist.ui.theme.AccentOrange
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.DangerRed
import com.example.todolist.ui.theme.appTextFieldColors
import com.example.todolist.util.LocalizedStrings
import com.example.todolist.util.ParsedSmartTask
import com.example.todolist.util.VoiceAndShareHelper
import com.example.todolist.util.localeForLanguageCode
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeSummaryTab(
    theme: AppThemePalette,
    user: UserAccount,
    tasks: List<TodoTask>,
    strings: LocalizedStrings,
    notificationsEnabled: Boolean,
    colorblindMode: ColorblindMode = ColorblindMode.NONE,
    highContrast: Boolean = false,
    dyslexiaFriendly: Boolean = false,
    reduceMotion: Boolean = false,
    largeTouchTargets: Boolean = false,
    zenFocusMode: Boolean = false,
    streakDays: Int = 1,
    privacyBlurMode: Boolean = false,
    hasProAccess: Boolean = false,
    onRequestProPaywall: (String) -> Unit = {},
    onQuickCreateSmartTask: (ParsedSmartTask) -> Unit = {},
    sharedTaskText: String? = null,
    onSharedTaskConsumed: () -> Unit = {},
    onScheduleTaskToday: (TodoTask) -> Unit = {},
    focusQuickAdd: Boolean = false,
    onQuickAddFocusConsumed: () -> Unit = {},
    onToggleZenMode: (Boolean) -> Unit = {},
    onRescheduleOverdueTasks: () -> Int = { 0 },
    onToggleTask: (TodoTask) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onTogglePin: (TodoTask) -> Unit = {},
    onMoveTaskUp: (TodoTask) -> Unit = {},
    onMoveTaskDown: (TodoTask) -> Unit = {},
    onOpenDetail: (TodoTask) -> Unit,
    onOpenTopUserConfig: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val quickAddFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val activeTasks = tasks.filter { !it.isDeleted }
    val today = remember { LocalDate.now(ZoneId.systemDefault()) }
    val todayIso = remember { today.toString() }
    var selectedDayIndex by remember { mutableIntStateOf(today.dayOfWeek.value - 1) }
    var showAllDays by remember { mutableStateOf(true) }
    var showReorderControls by remember { mutableStateOf(false) }
    var showAnalyticsPanel by remember { mutableStateOf(false) }
    var smartInputText by remember { mutableStateOf("") }
    var pendingAmbiguousTask by remember { mutableStateOf<ParsedSmartTask?>(null) }
    val dismissedSuggestionIds = remember { mutableStateListOf<Int>() }
    val smartTaskEmptyTitle = translatedUiString("⚠️ Escribe o dicta al menos el título de la tarea")
    val smartTaskCreatedTemplate = translatedUiTemplate("✨ Creada: '{0}' [{1} • {2} {3}]")
    val liveParsedPreview = remember(smartInputText, today) {
        if (smartInputText.isBlank()) null
        else VoiceAndShareHelper.parseSmartTaskInput(smartInputText, referenceDate = today)
    }

    LaunchedEffect(sharedTaskText) {
        sharedTaskText?.let {
            smartInputText = it
            onSharedTaskConsumed()
        }
    }
    LaunchedEffect(focusQuickAdd) {
        if (focusQuickAdd) {
            runCatching { listState.animateScrollToItem(0) }
            runCatching { quickAddFocusRequester.requestFocus() }
            keyboardController?.show()
            onQuickAddFocusConsumed()
        }
    }

    // Launcher para Dictado por Voz Nativo (SpeechToText)
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                smartInputText = spoken
            }
        }
    }

    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val weekDates = (0..6).map { monday.plusDays(it.toLong()) }
    val locale = localeForLanguageCode(strings.language.code)
    val days = weekDates.map { day ->
        day.format(DateTimeFormatter.ofPattern("EEE", locale)) to
            day.dayOfMonth.toString()
    }

    val overdueTasks = remember(activeTasks, todayIso) {
        activeTasks.filter { !it.isCompleted && it.dueDate.isNotBlank() && it.dueDate < todayIso }
    }
    val suggestedTasks = remember(activeTasks, todayIso, dismissedSuggestionIds.toList()) {
        activeTasks.asSequence()
            .filter { !it.isCompleted && !it.isDeleted && it.id !in dismissedSuggestionIds }
            .sortedWith(
                compareByDescending<TodoTask> { calculateSmartScore(it, activeTasks, todayIso) }
                    .thenBy { it.dueDate.ifBlank { "9999-12-31" } }
                    .thenBy { it.sortOrder }
            )
            .take(3)
            .toList()
    }

    val visibleTasks = remember(activeTasks, showAllDays, selectedDayIndex, zenFocusMode) {
        val base = if (showAllDays) activeTasks else
            activeTasks.filter { it.dueDate == weekDates[selectedDayIndex].toString() }

        if (zenFocusMode) {
            base.filter { !it.isCompleted }
                .sortedWith(
                    compareByDescending<TodoTask> { it.isPinned }
                        .thenByDescending { it.priority }
                        .thenBy { it.sortOrder }
                )
                .take(3)
        } else {
            base
        }
    }

    val totalCount = activeTasks.size
    val completedCount = activeTasks.count { it.isCompleted }
    val todayCompletedCount = remember(activeTasks, todayIso) {
        activeTasks.count { it.isCompleted && (it.dueDate == todayIso || it.completedDate == todayIso) }
    }
    val todayPendingCount = remember(activeTasks, todayIso) {
        activeTasks.count { !it.isCompleted && it.dueDate == todayIso }
    }
    val isDayCompletedCelebration = remember(todayCompletedCount, todayPendingCount, overdueTasks.size, totalCount, completedCount) {
        (todayCompletedCount > 0 && todayPendingCount == 0 && overdueTasks.isEmpty()) ||
            (totalCount > 0 && completedCount == totalCount)
    }
    val totalFocusMinutes = remember(activeTasks) { activeTasks.sumOf { it.focusMinutes } }
    val xpPoints = completedCount * 25 + totalFocusMinutes * 2
    val userLevelTitle = when {
        xpPoints >= 300 -> "Nivel 4 • Maestro del Tiempo 🏆"
        xpPoints >= 150 -> "Nivel 3 • Estratega Pro ⚡"
        xpPoints >= 50 -> "Nivel 2 • Organizador Activo 🌟"
        else -> "Nivel 1 • Iniciador Productivo 🌱"
    }

    val rawProgress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 600),
        label = "ProgressAnimation"
    )
    val displayProgress = if (reduceMotion) rawProgress else animatedProgress
    val percentageInt = (rawProgress * 100).toInt()

    val cardBorder: BorderStroke? = if (theme.borderStyle == BorderStyleMode.NONE && !highContrast) {
        null
    } else {
        BorderStroke(theme.borderStyle.widthDp.coerceAtLeast(0.8f).dp, theme.surfaceBorder)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(if (largeTouchTargets) 18.dp else theme.spacingDp.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 95.dp)
    ) {
        // Barra Superior + Botón de Lectura por Voz (TTS) + Perfil
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.helloUser}, ${user.name} • ${strings.language.flagEmoji} ${strings.language.displayName}",
                        fontSize = 13.sp,
                        color = theme.primaryAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.todaySummary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = theme.secondaryAccent,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable {
                                val pendingCount = totalCount - completedCount
                                val speech = "Hola ${user.name}. Tienes $pendingCount tareas pendientes y $completedCount completadas. Tu avance es del $percentageInt por ciento y llevas $streakDays días de racha."
                                VoiceAndShareHelper.speakText(context, speech, strings.language.code)
                                Toast.makeText(context, "🔊 Leyendo resumen en voz alta...", Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = translatedUiString("Escuchar resumen del día"),
                                tint = theme.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = theme.cardColor,
                        border = cardBorder,
                        shadowElevation = 2.dp,
                        modifier = Modifier.clickable { onOpenTopUserConfig() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (notificationsEnabled) Icons.Default.NotificationsActive
                                else Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = if (notificationsEnabled) theme.primaryAccent else theme.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            UserAvatarComponent(
                                name = user.name,
                                imagePath = user.profileImagePath,
                                backgroundColor = theme.primaryAccent,
                                size = 34.dp,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = translatedUiString("Usuario, Foto y Preferencias"),
                                tint = theme.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==================== BARRA DE CREACIÓN RÁPIDA INTELIGENTE (NLP + DICTADO POR VOZ) ====================
        item {
            Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = theme.primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoTranslatedText(text = "Creación Inteligente NLP o por Voz (#Categoría !prioridad mañana 16:00)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.primaryAccent
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = smartInputText,
                            onValueChange = { smartInputText = it },
                            placeholder = {
                                AutoTranslatedText("Ej: Entregar reporte mañana 16:00 #Universidad !critica",
                                    fontSize = 11.sp,
                                    color = theme.textSecondary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).focusRequester(quickAddFocusRequester),
                            colors = appTextFieldColors(
                                theme = theme,
                                accent = theme.primaryAccent,
                                containerColor = theme.bgColor
                            )
                        )

                        // Botón de Micrófono (SpeechToText)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.secondaryAccent,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    runCatching {
                                        speechRecognizerLauncher.launch(
                                            VoiceAndShareHelper.createSpeechRecognizerIntent(strings.language.code)
                                        )
                                    }.onFailure {
                                        Toast.makeText(
                                            context,
                                            "Reconocimiento de voz no disponible en este dispositivo",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = translatedUiString("Dictar tarea por voz"),
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Botón Crear con Parser NLP y Confirmación de Ambigüedad
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.primaryAccent,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    if (smartInputText.isBlank()) {
                                        Toast.makeText(
                                            context,
                                            smartTaskEmptyTitle,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        val parsed = VoiceAndShareHelper.parseSmartTaskInput(
                                            rawText = smartInputText,
                                            referenceDate = today
                                        )
                                        if (parsed.hasAmbiguity) {
                                            pendingAmbiguousTask = parsed
                                        } else {
                                            onQuickCreateSmartTask(parsed)
                                            smartInputText = ""
                                            Toast.makeText(
                                                context,
                                                formatTranslatedTemplate(
                                                    smartTaskCreatedTemplate,
                                                    parsed.cleanTitle,
                                                    parsed.category,
                                                    parsed.dueDate,
                                                    parsed.time
                                                ),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = translatedUiString("Crear tarea inteligente"),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Vista previa en vivo del parser NLP (permite revisar o ajustar antes de guardar)
                    if (liveParsedPreview != null) {
                        val prio = TaskPriority.fromLevel(liveParsedPreview.priority)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = theme.bgColor,
                                border = cardBorder
                            ) {
                                Text(
                                    text = "📝 ${liveParsedPreview.cleanTitle}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = theme.secondaryAccent
                            ) {
                                Text(
                                    text = "#${translatedUiString(liveParsedPreview.category)} • ${prio.badgeSymbol} ${translatedUiString(prio.labelEs)} • 📅 ${liveParsedPreview.dueDate} ${liveParsedPreview.time}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.primaryAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            TextButton(
                                onClick = { pendingAmbiguousTask = liveParsedPreview },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                AutoTranslatedText(
                                    text = if (liveParsedPreview.hasAmbiguity) "⚠️ Revisar fecha/prioridad" else "Ajustar antes de crear",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (liveParsedPreview.hasAmbiguity) DangerRed else theme.primaryAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isDayCompletedCelebration) {
            item(key = "day-completed-celebration") {
                Card(
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = AccentGreen.copy(alpha = if (theme.isDark) 0.22f else 0.14f)
                    ),
                    border = BorderStroke(1.5.dp, AccentGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AccentGreen,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            AutoTranslatedText(
                                text = "🎉 ¡Día Completado en Kairós!",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = theme.textPrimary
                            )
                            AutoTranslatedTemplate(
                                "Terminaste tus objetivos de hoy ({0} completadas) • 🔥 Racha activa de {1} días",
                                todayCompletedCount.coerceAtLeast(completedCount).toString(),
                                streakDays.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentGreen
                            )
                        }
                    }
                }
            }
        }

        if (suggestedTasks.isNotEmpty() || dismissedSuggestionIds.isNotEmpty()) {
            item(key = "today-smart-plan") {
                Card(
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AutoTranslatedText(
                                    text = "Tu enfoque de hoy",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.textPrimary
                                )
                                AutoTranslatedText(
                                    text = "Sugerencias por fecha, prioridad y tareas que desbloquean otras",
                                    fontSize = 11.sp,
                                    color = theme.textSecondary
                                )
                            }
                            if (dismissedSuggestionIds.isNotEmpty()) {
                                TextButton(
                                    onClick = { dismissedSuggestionIds.clear() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    AutoTranslatedText(
                                        text = "Restaurar sugerencias",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.primaryAccent
                                    )
                                }
                            }
                        }
                        suggestedTasks.forEach { task ->
                            val reason = explainDailySuggestionReason(task, activeTasks, todayIso)
                            val spokenReason = translatedUiString(reason)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .heightIn(min = if (largeTouchTargets) 54.dp else 48.dp)
                                    .clickable { onOpenDetail(task) }
                                    .semantics { contentDescription = "${task.title}. $spokenReason" }
                                    .padding(horizontal = 8.dp, vertical = if (largeTouchTargets) 10.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventRepeat,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary
                                    )
                                    AutoTranslatedText(
                                        text = reason,
                                        fontSize = 10.sp,
                                        color = theme.textSecondary
                                    )
                                }
                                if (task.dueDate != todayIso) {
                                    TextButton(
                                        onClick = { onScheduleTaskToday(task) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        AutoTranslatedText(
                                            text = "Planificar hoy",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.primaryAccent
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { dismissedSuggestionIds.add(task.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = translatedUiString("Omitir sugerencia por hoy"),
                                        tint = theme.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Detector Inteligente de Tareas Vencidas (Overdue)
        if (overdueTasks.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.12f)),
                    border = BorderStroke(1.5.dp, DangerRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AutoTranslatedTemplate(
                                "⚠️ Tienes {0} tarea(s) de días pasados sin completar",
                                overdueTasks.size.toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DangerRed
                            )
                            AutoTranslatedText(text = "Muévelas a la agenda de Hoy con un solo toque",
                                fontSize = 11.sp,
                                color = theme.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val moved = onRescheduleOverdueTasks()
                                Toast.makeText(
                                    context,
                                    "¡$moved tareas reprogramadas para Hoy!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.EventRepeat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            AutoTranslatedText("Mover a Hoy", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // Banner de Modo Enfoque Zen / TDAH + Botón de Estadísticas y Mapa de Calor 90 Días
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (zenFocusMode) theme.primaryAccent else theme.cardColor,
                    border = if (zenFocusMode) null else cardBorder,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onToggleZenMode(!zenFocusMode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.SelfImprovement,
                            contentDescription = null,
                            tint = if (zenFocusMode) Color.White else theme.primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            AutoTranslatedText(
                                text = if (zenFocusMode) "Modo Zen Activo" else "Modo Enfoque Zen",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (zenFocusMode) Color.White else theme.textPrimary
                            )
                            AutoTranslatedText(
                                text = if (zenFocusMode) "Top 3 urgentes" else "Sin distracciones",
                                fontSize = 10.sp,
                                color = if (zenFocusMode) Color.White.copy(alpha = 0.85f) else theme.textSecondary
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (showAnalyticsPanel) theme.primaryAccent else theme.cardColor,
                    border = if (showAnalyticsPanel) null else cardBorder,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showAnalyticsPanel = !showAnalyticsPanel }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (showAnalyticsPanel) Color.White else AccentOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            AutoTranslatedTemplate(
                                "🔥 Racha de {0} días", streakDays.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (showAnalyticsPanel) Color.White else theme.textPrimary
                            )
                            AutoTranslatedTemplate(
                                "{0} puntos XP • Mapa de 90 días", xpPoints.toString(),
                                fontSize = 10.sp,
                                color = if (showAnalyticsPanel) Color.White.copy(alpha = 0.85f) else theme.primaryAccent
                            )
                        }
                    }
                }
            }
        }

        // ==================== PANEL DE ANALÍTICA Y MAPA DE CALOR DE 90 DÍAS ====================
        if (showAnalyticsPanel) {
            item {
                Card(
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = AccentOrange,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    AutoTranslatedText(
                                        text = userLevelTitle,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = theme.textPrimary
                                    )
                                    AutoTranslatedTemplate(
                                        "{0} puntos XP • ⏱️ {1} min de enfoque Pomodoro",
                                        xpPoints.toString(), totalFocusMinutes.toString(),
                                        fontSize = 11.sp,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                            Icon(
                                Icons.Default.BarChart,
                                contentDescription = null,
                                tint = theme.primaryAccent
                            )
                        }

                        HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.3f))

                        // Mapa de Calor de Constancia de 90 Días (13 semanas x 7 días estilo GitHub)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AutoTranslatedText(text = "🔥 Mapa de Calor de Constancia (Últimos 90 Días)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.textPrimary
                                )
                                if (!hasProAccess) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = theme.secondaryAccent,
                                        modifier = Modifier.clickable {
                                            onRequestProPaywall("Mapa de Calor de 90 Días")
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(11.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            AutoTranslatedText("PRO / 24h Gratis", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = theme.primaryAccent)
                                        }
                                    }
                                }
                            }

                            if (!hasProAccess) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = theme.bgColor,
                                    border = cardBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onRequestProPaywall("Mapa de Calor de 90 Días") }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        AutoTranslatedText(text = "Desbloquea gratis por 24h o con ToDoList Pro tu cuadrícula de constancia de 90 días.",
                                            fontSize = 11.sp,
                                            color = theme.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        AutoTranslatedText(text = "Desbloquear →",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = theme.primaryAccent
                                        )
                                    }
                                }
                            } else {
                                // Cuadrícula de 13 semanas x 7 días (91 días)
                                val completedCountsByDate = remember(activeTasks) {
                                    val map = mutableMapOf<String, Int>()
                                    activeTasks.filter { it.isCompleted }.forEach { t ->
                                        val key = t.completedDate?.ifBlank { t.dueDate } ?: t.dueDate
                                        if (key.isNotBlank()) {
                                            map[key] = (map[key] ?: 0) + 1
                                        }
                                    }
                                    map
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (weekOffset in 12 downTo 0) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            for (dayInWeek in 0..6) {
                                                val daysAgo = weekOffset * 7 + (6 - dayInWeek)
                                                val cellDate = today.minusDays(daysAgo.toLong()).toString()
                                                val count = completedCountsByDate[cellDate] ?: 0
                                                val cellColor = when {
                                                    count >= 4 -> theme.primaryAccent
                                                    count == 3 -> theme.primaryAccent.copy(alpha = 0.78f)
                                                    count == 2 -> theme.primaryAccent.copy(alpha = 0.52f)
                                                    count == 1 -> theme.primaryAccent.copy(alpha = 0.30f)
                                                    else -> theme.surfaceBorder.copy(alpha = 0.18f)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(cellColor)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AutoTranslatedText("Menos ", fontSize = 9.sp, color = theme.textSecondary)
                                    listOf(0.18f, 0.30f, 0.52f, 0.78f, 1.0f).forEach { alpha ->
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 2.dp)
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(theme.primaryAccent.copy(alpha = alpha))
                                        )
                                    }
                                    AutoTranslatedText(" Más", fontSize = 9.sp, color = theme.textSecondary)
                                }
                            }
                        }

                        HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.3f))

                        AutoTranslatedText(text = "Distribución por Categoría",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )

                        val categoriesGroup = activeTasks.groupBy { it.category }
                        if (categoriesGroup.isEmpty()) {
                            AutoTranslatedText(text = "Agrega tareas para visualizar tus métricas.",
                                fontSize = 11.sp,
                                color = theme.textSecondary
                            )
                        } else {
                            categoriesGroup.forEach { (catName, catTasks) ->
                                val catDone = catTasks.count { it.isCompleted }
                                val catRatio = if (totalCount > 0) catTasks.size.toFloat() / totalCount.toFloat() else 0f
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                            AutoTranslatedTemplate(
                                                "{0} ({1} tareas • {2} listas)", catName, catTasks.size.toString(), catDone.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = "${(catRatio * 100).toInt()}%",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.primaryAccent
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { catRatio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = theme.primaryAccent,
                                        trackColor = theme.surfaceBorder.copy(alpha = 0.25f),
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!zenFocusMode) {
            // Calendario Horizontal Semanal
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(days.size) { index ->
                        val (dayName, dayNumber) = days[index]
                        val isSelected = selectedDayIndex == index && !showAllDays
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) theme.primaryAccent else theme.cardColor
                            ),
                            border = if (!isSelected) cardBorder else null,
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 6.dp else 1.dp),
                            modifier = Modifier
                                .width(62.dp)
                                .clickable {
                                    selectedDayIndex = index
                                    showAllDays = false
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = dayName,
                                    fontSize = 12.sp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else theme.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dayNumber,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else theme.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Tarjeta de Progreso Circular
            item {
                Card(
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.progressOf} ${user.name}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.completedOutOf(completedCount, totalCount),
                                fontSize = 14.sp,
                                color = theme.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = theme.secondaryAccent,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                AutoTranslatedText(
                                    text = if (percentageInt == 100 && totalCount > 0)
                                        strings.allCompletedBadge
                                    else
                                        userLevelTitle,
                                    color = theme.primaryAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { displayProgress },
                                modifier = Modifier.size(110.dp),
                                color = theme.primaryAccent,
                                strokeWidth = 10.dp,
                                trackColor = theme.surfaceBorder.copy(alpha = 0.25f),
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "$percentageInt%",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = theme.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Cabecera de Lista + Botones de Ver Todas y Reordenar Manualmente
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        zenFocusMode -> translatedUiString("Top 3 Tareas Prioritarias")
                        showAllDays -> strings.yourPrivateTasks
                        else -> strings.tasksOfTheDay
                    },
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showReorderControls = !showReorderControls }) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = translatedUiString("Reordenar tareas"),
                            tint = if (showReorderControls) theme.primaryAccent else theme.textSecondary
                        )
                    }
                    if (!zenFocusMode) {
                        TextButton(onClick = { showAllDays = true }) {
                            Text(
                                text = if (showAllDays) strings.registeredCount(activeTasks.size) else strings.viewAll,
                                fontSize = 12.sp,
                                color = theme.primaryAccent
                            )
                        }
                    }
                }
            }
        }

        if (visibleTasks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (showAllDays) strings.noTasksRegistered else strings.noTasksForDay,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            strings.pressPlusToAdd,
                            fontSize = 13.sp,
                            color = theme.textSecondary
                        )
                    }
                }
            }
        } else {
            items(visibleTasks, key = { it.id }) { task ->
                val maskedTask = if (privacyBlurMode) {
                    task.copy(title = "🔒 Tarea Privada #${task.id}")
                } else task

                val blockerTitle = remember(task.blockedByTaskId, activeTasks) {
                    task.blockedByTaskId?.let { bId ->
                        activeTasks.firstOrNull { it.id == bId && !it.isCompleted }?.title
                    }
                }

                TaskCardComponent(
                    theme = theme,
                    task = maskedTask,
                    languageCode = strings.language.code,
                    colorblindMode = colorblindMode,
                    highContrast = highContrast,
                    dyslexiaFriendly = dyslexiaFriendly,
                    largeTouchTargets = largeTouchTargets,
                    showOrderingControls = showReorderControls,
                    blockerTaskTitle = blockerTitle,
                    onToggle = { onToggleTask(task) },
                    onDelete = { onDeleteTask(task.id) },
                    onTogglePin = { onTogglePin(task) },
                    onMoveUp = { onMoveTaskUp(task) },
                    onMoveDown = { onMoveTaskDown(task) },
                    onClick = { onOpenDetail(task) }
                )
            }
        }
    }

    // Diálogo de confirmación para capturas con fecha/prioridad ambigua o ajuste manual previo
    pendingAmbiguousTask?.let { candidate ->
        var confirmTitle by remember(candidate) { mutableStateOf(candidate.cleanTitle) }
        var confirmCategory by remember(candidate) { mutableStateOf(candidate.category) }
        var confirmPriority by remember(candidate) { mutableIntStateOf(candidate.priority) }
        var confirmDate by remember(candidate) { mutableStateOf(candidate.dueDate) }
        var confirmTime by remember(candidate) { mutableStateOf(candidate.time) }
        var confirmAssignee by remember(candidate) { mutableStateOf(candidate.assignee) }

        AlertDialog(
            onDismissRequest = { pendingAmbiguousTask = null },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedText(
                    text = if (candidate.hasAmbiguity) "Confirmar fecha y prioridad detectadas" else "Revisar tarea antes de guardar",
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (candidate.ambiguityReasons.isNotEmpty()) {
                        candidate.ambiguityReasons.forEach { reason ->
                            AutoTranslatedText(
                                text = "⚠️ $reason",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentOrange
                            )
                        }
                    }
                    OutlinedTextField(
                        value = confirmTitle,
                        onValueChange = { confirmTitle = it },
                        label = { AutoTranslatedText("Título de la tarea", color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = appTextFieldColors(theme = theme, containerColor = theme.bgColor)
                    )
                    AutoTranslatedText(
                        text = "Fecha límite:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dateChoices = listOf(
                            "Hoy" to today.toString(),
                            "Mañana" to today.plusDays(1).toString(),
                            "Pasado mañana" to today.plusDays(2).toString(),
                            "Sin fecha" to ""
                        )
                        dateChoices.forEach { (label, isoValue) ->
                            val selected = confirmDate == isoValue
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) theme.primaryAccent else theme.bgColor,
                                border = cardBorder,
                                modifier = Modifier.clickable { confirmDate = isoValue }
                            ) {
                                AutoTranslatedText(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else theme.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    AutoTranslatedText(
                        text = "Prioridad:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TaskPriority.entries.forEach { prio ->
                            val selected = confirmPriority == prio.level
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) theme.primaryAccent else theme.bgColor,
                                border = cardBorder,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { confirmPriority = prio.level }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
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
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalTask = candidate.copy(
                            cleanTitle = confirmTitle.trim().ifEmpty { candidate.cleanTitle },
                            category = confirmCategory,
                            priority = confirmPriority,
                            dueDate = confirmDate,
                            time = confirmTime,
                            assignee = confirmAssignee,
                            isDateAmbiguous = false,
                            isPriorityAmbiguous = false,
                            ambiguityReasons = emptyList()
                        )
                        onQuickCreateSmartTask(finalTask)
                        smartInputText = ""
                        pendingAmbiguousTask = null
                        Toast.makeText(
                            context,
                            formatTranslatedTemplate(
                                smartTaskCreatedTemplate,
                                finalTask.cleanTitle,
                                finalTask.category,
                                finalTask.dueDate.ifBlank { "Sin fecha" },
                                finalTask.time
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                ) {
                    AutoTranslatedText("Guardar tarea", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAmbiguousTask = null }) {
                    AutoTranslatedText("Cancelar", color = theme.textSecondary)
                }
            }
        )
    }
}
