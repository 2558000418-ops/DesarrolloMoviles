package com.example.todolist.ui.screens

import com.example.todolist.ui.components.AutoTranslatedText
import com.example.todolist.ui.components.AutoTranslatedTemplate
import com.example.todolist.ui.components.translatedUiString

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MotionPhotosOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todolist.model.AppLanguage
import com.example.todolist.model.BorderStyleMode
import com.example.todolist.model.BuiltInTaskCategories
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
import com.example.todolist.model.TodoTask
import com.example.todolist.model.UserAccount
import com.example.todolist.ui.components.ThemePreviewCard
import com.example.todolist.ui.components.UserAvatarComponent
import com.example.todolist.ui.theme.AccentGreen
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.AvailableThemes
import com.example.todolist.ui.theme.DangerRed
import com.example.todolist.ui.theme.TaskColorChoices
import com.example.todolist.ui.theme.adaptColorForColorblindMode
import com.example.todolist.ui.theme.appTextFieldColors
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import com.example.todolist.data.TodoDatabaseHelper
import com.example.todolist.data.remote.SecureSyncStore
import com.example.todolist.data.remote.SyncAccountStatus
import com.example.todolist.data.remote.TaskSyncClient
import com.example.todolist.model.TaskSyncState
import com.example.todolist.util.LocalizedStrings
import com.example.todolist.util.NotificationHelper
import com.example.todolist.util.VoiceAndShareHelper
import com.example.todolist.util.exportTasksBackupString
import com.example.todolist.util.hasAccelerometerSensor
import com.example.todolist.util.hasLightSensor
import com.example.todolist.util.hasProximitySensor
import com.example.todolist.widget.FocusStreakWidgetProvider
import com.example.todolist.widget.MonthCalendarWidgetProvider
import com.example.todolist.widget.TodayWidgetProvider
import com.example.todolist.widget.WidgetColorStyle
import com.example.todolist.widget.WidgetPreferencesStore
import com.example.todolist.widget.WidgetUpdater
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsAndPreferencesTab(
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
    shakeSensorEnabled: Boolean = true,
    shakeSensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM,
    shakeSecondAction: ShakeSecondAction = ShakeSecondAction.FILL_QUICK_TASK,
    shakeQuickTemplateId: String = "personal_task",
    shakeCustomQuickTaskTitle: String = "",
    shakeCustomQuickTaskCategory: String = "Personal",
    autoLightThemeSensorEnabled: Boolean = false,
    lightSensorThreshold: LightSensorThreshold = LightSensorThreshold.NORMAL,
    liveAmbientLux: Float? = null,
    proximitySensorEnabled: Boolean = false,
    proximitySensorAction: ProximitySensorAction = ProximitySensorAction.TOGGLE_PRIVACY_BLUR,
    liveProximityNear: Boolean = false,
    proStatus: ProStatus = ProStatus(),
    onOpenProPaywall: (String) -> Unit = {},
    onLinkWithGoogle: (String, String?) -> Unit = { _, _ -> },
    onUpdateUserPin: (String?) -> Unit = {},
    onExportJsonUri: (Uri) -> Unit = {},
    onImportJsonUri: (Uri) -> Unit = {},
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
    onSimulatePhoneShake: () -> Unit = {},
    onToggleAutoLightThemeSensor: (Boolean) -> Unit = {},
    onSelectLightSensorThreshold: (LightSensorThreshold) -> Unit = {},
    onToggleProximitySensor: (Boolean) -> Unit = {},
    onSelectProximitySensorAction: (ProximitySensorAction) -> Unit = {},
    onSimulateProximityTrigger: () -> Unit = {},
    onImportBackupTasks: (String) -> Int = { 0 },
    onTasksSynced: () -> Unit = {},
    onResetDefaultPreferences: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dbHelper = remember(context) { TodoDatabaseHelper(context) }
    val syncStore = remember(context) { SecureSyncStore(context) }
    val activeTasks = tasks.filter { !it.isDeleted }
    val completed = activeTasks.count { it.isCompleted }
    val pending = activeTasks.size - completed

    var showLanguageDropdownList by remember { mutableStateOf(false) }
    var languageSearchQuery by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }
    var showDataDisclosure by remember { mutableStateOf(false) }
    var draftPinCode by remember { mutableStateOf("") }
    var pinDialogError by remember { mutableStateOf("") }

    var syncRefreshTrigger by remember { mutableIntStateOf(0) }
    val pendingSyncTasksCount = remember(tasks, syncRefreshTrigger) {
        tasks.count { it.syncState != TaskSyncState.SYNCED.code }
    }
    val syncSnapshot = remember(user.id, pendingSyncTasksCount, syncRefreshTrigger) {
        syncStore.buildSnapshot(user.id, pendingSyncTasksCount)
    }
    var showSyncConfigDialog by remember { mutableStateOf(false) }
    var showDeleteRemoteAccountConfirm by remember { mutableStateOf(false) }
    var draftServerUrl by remember(user.id, syncSnapshot.serverUrl) {
        mutableStateOf(syncSnapshot.serverUrl)
    }
    var draftRemoteEmail by remember(user.id, syncSnapshot.remoteEmail) {
        mutableStateOf(syncSnapshot.remoteEmail.ifBlank { user.email })
    }
    var draftRemotePassword by remember { mutableStateOf("") }
    var isRemoteRegisterMode by remember { mutableStateOf(false) }
    var isSyncBusy by remember { mutableStateOf(false) }
    var syncFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var selectedWidgetStyle by remember(context) {
        mutableStateOf(WidgetPreferencesStore.getColorStyle(context))
    }

    val currentLanguageObj: AppLanguage = remember(selectedLanguageCode) {
        AppLanguage.fromCode(selectedLanguageCode)
    }
    val copy: SettingsTranslations = remember<SettingsTranslations>(currentLanguageObj) {
        settingsTranslations(currentLanguageObj)
    }
    val filteredLanguages: List<AppLanguage> = remember(languageSearchQuery) {
        if (languageSearchQuery.isBlank()) AppLanguage.entries
        else AppLanguage.entries.filter { lang: AppLanguage ->
            lang.displayName.contains(languageSearchQuery, ignoreCase = true) ||
                lang.code.contains(languageSearchQuery, ignoreCase = true)
        }
    }

    val sectionBorder: BorderStroke? = if (theme.borderStyle == BorderStyleMode.NONE && !highContrastEnabled) {
        null
    } else {
        BorderStroke(
            width = theme.borderStyle.widthDp.coerceAtLeast(0.8f).dp,
            color = theme.surfaceBorder
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.sendTestNotification(context, user.name)
            Toast.makeText(context, "Notificación de prueba enviada", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Permiso de notificaciones denegado", Toast.LENGTH_SHORT).show()
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            onExportJsonUri(uri)
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportJsonUri(uri)
        }
    }

    var showGoogleLinkManualDialog by remember { mutableStateOf(false) }
    var draftGoogleLinkEmail by remember { mutableStateOf("") }
    val isGoogleLinkedProfile = remember(user.email, syncRefreshTrigger) {
        user.email.endsWith("@gmail.com", ignoreCase = true) ||
            user.email.endsWith("@googlemail.com", ignoreCase = true) ||
            syncStore.getLinkedGoogleEmail(user.id).isNotBlank()
    }
    val linkedGoogleEmailDisplay = remember(user.email, syncRefreshTrigger) {
        syncStore.getLinkedGoogleEmail(user.id).ifBlank {
            if (!user.email.endsWith("@local.invalid")) user.email else ""
        }
    }

    val googleLinkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val selectedEmail = result.data
                ?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
                ?.trim()
                .orEmpty()
            if (selectedEmail.isNotBlank()) {
                onLinkWithGoogle(selectedEmail, null)
                syncRefreshTrigger++
            }
        } else {
            showGoogleLinkManualDialog = true
        }
    }

    fun launchGoogleLinkFlow() {
        runCatching {
            @Suppress("DEPRECATION")
            val intent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null
            )
            googleLinkLauncher.launch(intent)
        }.onFailure {
            showGoogleLinkManualDialog = true
        }
    }

    var selectedSectionTab by remember { mutableIntStateOf(0) }
    val distinctFamilies = remember { AvailableThemes.distinctBy { it.familyId } }
    var selectedPaletteFamilyId by remember(theme.familyId) {
        mutableStateOf(theme.familyId)
    }
    var showAllPaletteFamilies by remember { mutableStateOf(false) }
    var expandEnvironmentBlock by remember { mutableStateOf(false) }
    var expandAccessibilityBlock by remember { mutableStateOf(false) }

    val activeAccessibilityCount = remember(
        colorblindMode,
        fontScaleMode,
        highContrastEnabled,
        dyslexiaFriendlyEnabled,
        leftHandedMode,
        reduceMotion,
        largeTouchTargets,
        zenFocusMode,
        privacyBlurMode
    ) {
        listOf(
            colorblindMode != ColorblindMode.NONE,
            fontScaleMode != FontScaleMode.NORMAL,
            highContrastEnabled,
            dyslexiaFriendlyEnabled,
            leftHandedMode,
            reduceMotion,
            largeTouchTargets,
            zenFocusMode,
            privacyBlurMode
        ).count { it }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
    ) {
        // ==================== 1. CABECERA Y TARJETA COMPACTA DE PERFIL ====================
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsHeaderTitle,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = theme.textPrimary
                        )
                        Text(
                            text = strings.settingsHeaderSubtitle,
                            fontSize = 12.sp,
                            color = theme.textSecondary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = theme.secondaryAccent,
                        border = sectionBorder,
                        modifier = Modifier.clickable { showDataDisclosure = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = theme.primaryAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            AutoTranslatedText(
                                text = "Privacidad",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.primaryAccent
                            )
                        }
                    }
                }

                // Tarjeta de Perfil Compacta y Ordenada
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatarComponent(
                                name = user.name,
                                imagePath = user.profileImagePath,
                                backgroundColor = theme.primaryAccent,
                                size = 62.dp,
                                fontSize = 25.sp,
                                showEditBadge = true,
                                onClick = onPickProfilePhoto
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = user.name,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isGoogleLinkedProfile) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AccentGreen.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "G • Google",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = AccentGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (user.email.endsWith("@local.invalid"))
                                        translatedUiString("Perfil local en este dispositivo")
                                    else
                                        user.email,
                                    fontSize = 12.sp,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AccentGreen.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "✓ $completed ${strings.completedLabel}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = theme.secondaryAccent
                                    ) {
                                        Text(
                                            text = "⏳ $pending ${strings.pendingLabel}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.primaryAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.25f))

                        // Barra rápida de acciones del perfil (Foto, PIN y Cambiar Cuenta)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onPickProfilePhoto,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, theme.surfaceBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.changePhoto,
                                    color = theme.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    draftPinCode = ""
                                    pinDialogError = ""
                                    showPinDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (!user.pinCode.isNullOrBlank()) AccentGreen else theme.surfaceBorder
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (!user.pinCode.isNullOrBlank()) AccentGreen else theme.primaryAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                AutoTranslatedText(
                                    text = if (!user.pinCode.isNullOrBlank()) "PIN Activo" else "PIN 🔒",
                                    color = if (!user.pinCode.isNullOrBlank()) AccentGreen else theme.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            FilledTonalButton(
                                onClick = onLogout,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = theme.secondaryAccent,
                                    contentColor = theme.primaryAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                AutoTranslatedText(
                                    text = "Cambiar cuenta",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        if (!user.profileImagePath.isNullOrBlank() || !user.pinCode.isNullOrBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (!user.profileImagePath.isNullOrBlank()) {
                                    TextButton(
                                        onClick = onRemoveProfilePhoto,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(strings.removePhoto, color = DangerRed, fontSize = 11.sp)
                                    }
                                }
                                if (!user.pinCode.isNullOrBlank()) {
                                    TextButton(
                                        onClick = {
                                            onUpdateUserPin(null)
                                            Toast.makeText(context, "PIN eliminado del perfil", Toast.LENGTH_SHORT).show()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        AutoTranslatedText("Quitar PIN", color = DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== BARRA DE CATEGORÍAS DE AJUSTES (NAVEGACIÓN LIMPIA) ====================
                val sectionTabs = listOf(
                    0 to "✨ Todo",
                    1 to "☁️ Cuenta y Respaldo",
                    2 to "🎨 Apariencia y Temas",
                    3 to "📱 Widgets e Idioma",
                    4 to "♿ Accesibilidad",
                    5 to "Sensores"
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sectionTabs, key = { it.first }) { (tabIdx, tabLabel) ->
                        val selected = selectedSectionTab == tabIdx
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) theme.primaryAccent else theme.cardColor,
                            border = if (selected) null else sectionBorder,
                            modifier = Modifier.clickable { selectedSectionTab = tabIdx }
                        ) {
                            AutoTranslatedText(
                                text = tabLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) Color.White else theme.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==================== SECCIÓN 1: CUENTA GOOGLE, OTROS DISPOSITIVOS Y RESPALDOS ====================
        if (selectedSectionTab == 0 || selectedSectionTab == 1) {
            item {
                val statusLabel = when (syncSnapshot.status) {
                    SyncAccountStatus.LOCAL_ONLY -> "Guardado seguro en este teléfono"
                    SyncAccountStatus.PENDING -> "Sincronización automática activa"
                    SyncAccountStatus.SYNCED -> "Conectado y al día"
                    SyncAccountStatus.ERROR -> "Sin conexión (guardado en tu teléfono)"
                    SyncAccountStatus.SESSION_EXPIRED -> "Vuelve a iniciar sesión para sincronizar"
                }
                val statusColor = when (syncSnapshot.status) {
                    SyncAccountStatus.LOCAL_ONLY, SyncAccountStatus.PENDING -> theme.primaryAccent
                    SyncAccountStatus.SYNCED -> AccentGreen
                    SyncAccountStatus.ERROR, SyncAccountStatus.SESSION_EXPIRED -> DangerRed
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AutoTranslatedText(
                                    text = "☁️ Cuenta, Google y Respaldos",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.primaryAccent
                                )
                                AutoTranslatedText(
                                    text = statusLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = statusColor.copy(alpha = 0.14f)
                            ) {
                                AutoTranslatedText(
                                    text = when (syncSnapshot.status) {
                                        SyncAccountStatus.LOCAL_ONLY -> "En tu teléfono"
                                        SyncAccountStatus.PENDING -> "Auto"
                                        SyncAccountStatus.SYNCED -> "Al día"
                                        SyncAccountStatus.ERROR -> "Local"
                                        SyncAccountStatus.SESSION_EXPIRED -> "Sesión"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // 1. Vinculación rápida en 1 toque con Google
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.bgColor,
                            border = sectionBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { launchGoogleLinkFlow() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        GoogleBrandGIcon(modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        AutoTranslatedText(
                                            text = if (isGoogleLinkedProfile && linkedGoogleEmailDisplay.isNotBlank())
                                                "Vinculado con Google"
                                            else
                                                "Vincular este perfil con Google",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = if (isGoogleLinkedProfile && linkedGoogleEmailDisplay.isNotBlank())
                                                linkedGoogleEmailDisplay
                                            else
                                                translatedUiString("Asocia tus tareas a tu correo @gmail.com"),
                                            fontSize = 11.sp,
                                            color = if (isGoogleLinkedProfile) AccentGreen else theme.textSecondary,
                                            fontWeight = if (isGoogleLinkedProfile) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }

                                AutoTranslatedText(
                                    text = if (isGoogleLinkedProfile) "Cambiar" else "Vincular →",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isGoogleLinkedProfile) AccentGreen else theme.primaryAccent
                                )
                            }
                        }

                        // 2. Pasar tareas a otro celular en 1 toque
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (activeTasks.isEmpty()) {
                                        Toast.makeText(
                                            context,
                                            "Aún no tienes tareas para enviar",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        VoiceAndShareHelper.shareAllTasksBackupViaIntent(
                                            context = context,
                                            userName = user.name,
                                            tasks = tasks
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                AutoTranslatedText(
                                    text = "📲 Enviar a otro celular",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }

                            FilledTonalButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val rawClip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                                    if (rawClip.startsWith("TODOLIST_BACKUP")) {
                                        val count = onImportBackupTasks(rawClip)
                                        if (count > 0) {
                                            Toast.makeText(
                                                context,
                                                "📥 ¡Se recibieron $count tareas automáticamente!",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } else {
                                        importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                AutoTranslatedText(
                                    text = "📥 Recibir tareas",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        // 3. Respaldo en Archivo .JSON / Google Drive y Portapapeles (Unificado en un solo bloque limpio)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    exportJsonLauncher.launch("respaldo_todolist_${user.name.lowercase().replace(" ", "_")}.json")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, theme.primaryAccent),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                AutoTranslatedText("Guardar .JSON / Drive", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.primaryAccent, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, theme.surfaceBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                AutoTranslatedText("Abrir .JSON / Drive", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary, maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val backupData = exportTasksBackupString(tasks)
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("ToDoListBackup", backupData))
                                    Toast.makeText(
                                        context,
                                        "Respaldo de ${activeTasks.size} tareas copiado al portapapeles",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                AutoTranslatedText("Copiar al portapapeles", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }

                            TextButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val raw = clipboard?.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                                    val count = onImportBackupTasks(raw)
                                    if (count > 0) {
                                        Toast.makeText(context, "¡Se importaron $count tareas desde el portapapeles!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "No se encontró un respaldo válido en el portapapeles", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                AutoTranslatedText("Pegar del portapapeles", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // 4. Sincronización automática en la nube
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.bgColor,
                            border = sectionBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftServerUrl = syncSnapshot.serverUrl
                                    draftRemoteEmail = syncSnapshot.remoteEmail.ifBlank {
                                        linkedGoogleEmailDisplay.ifBlank { user.email }
                                    }
                                    draftRemotePassword = ""
                                    syncFeedbackMessage = null
                                    showSyncConfigDialog = true
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    AutoTranslatedText(
                                        text = if (syncSnapshot.isAuthenticated)
                                            "☁️ Cuenta en nube: ${syncSnapshot.remoteEmail}"
                                        else
                                            "☁️ Sincronización automática en la nube",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary
                                    )
                                    AutoTranslatedText(
                                        text = if (syncSnapshot.isAuthenticated)
                                            "Tus tareas se actualizan solas en segundo plano"
                                        else
                                            "Opcional • Conecta tu cuenta para sincronizar por internet",
                                        fontSize = 11.sp,
                                        color = theme.textSecondary
                                    )
                                }

                                AutoTranslatedText(
                                    text = if (syncSnapshot.isAuthenticated) "Gestionar" else "Conectar →",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.primaryAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==================== SECCIÓN 2: APARIENCIA, PALETAS COMPACTAS (50) Y MARCOS ====================
        if (selectedSectionTab == 0 || selectedSectionTab == 2) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AutoTranslatedText(
                                    text = "🎨 Apariencia y Paletas de Color",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.primaryAccent
                                )
                                AutoTranslatedTemplate(
                                    "Activa: {0} ({1})",
                                    theme.name,
                                    if (isDarkMode) strings.darkModeOption else strings.lightModeOption,
                                    fontSize = 12.sp,
                                    color = theme.textSecondary
                                )
                            }

                            Switch(
                                checked = isDarkMode,
                                onCheckedChange = { onToggleDarkMode(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = theme.primaryAccent
                                )
                            )
                        }

                        // Selector rápido Modo Claro / Modo Oscuro
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.bgColor)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (!isDarkMode) theme.primaryAccent else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onToggleDarkMode(false) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.LightMode,
                                        contentDescription = null,
                                        tint = if (!isDarkMode) Color.White else theme.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.lightModeOption,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isDarkMode) Color.White else theme.textSecondary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDarkMode) theme.primaryAccent else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onToggleDarkMode(true) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.DarkMode,
                                        contentDescription = null,
                                        tint = if (isDarkMode) Color.White else theme.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.darkModeOption,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkMode) Color.White else theme.textSecondary
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.25f))

                        // Selector Compacto de las 8 Familias de Paletas (Incluyendo las 3 familias Cristalinas)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AutoTranslatedText(
                                text = if (isDarkMode) "80 Paletas Oscuras (Incluye Cristalinas)" else "80 Paletas Claras (Incluye Cristalinas)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary
                            )
                            TextButton(
                                onClick = { showAllPaletteFamilies = !showAllPaletteFamilies },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                AutoTranslatedText(
                                    text = if (showAllPaletteFamilies) "Compactar ▲" else "Ver las 8 filas ▼",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.primaryAccent
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(distinctFamilies, key = { it.familyId }) { family ->
                                val isSelectedFamily = !showAllPaletteFamilies && selectedPaletteFamilyId == family.familyId
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelectedFamily) theme.primaryAccent else theme.bgColor,
                                    border = if (isSelectedFamily) null else sectionBorder,
                                    modifier = Modifier.clickable {
                                        selectedPaletteFamilyId = family.familyId
                                        showAllPaletteFamilies = false
                                    }
                                ) {
                                    AutoTranslatedText(
                                        text = family.familyLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelectedFamily) Color.White else theme.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        val familiesToDisplay = if (showAllPaletteFamilies) {
                            distinctFamilies
                        } else {
                            distinctFamilies.filter { it.familyId == selectedPaletteFamilyId }
                                .ifEmpty { listOf(distinctFamilies.first()) }
                        }

                        familiesToDisplay.forEach { family ->
                            val familyPalettes = AvailableThemes.filter {
                                it.familyId == family.familyId && it.isDark == isDarkMode
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (showAllPaletteFamilies) {
                                    AutoTranslatedText(
                                        text = family.familyLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textSecondary
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        }

                        HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.25f))

                        // Sub-sección plegable para Bordes, Esquinas y Densidad Visual
                        val showEnvControls = selectedSectionTab == 2 || expandEnvironmentBlock
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.bgColor,
                            border = sectionBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandEnvironmentBlock = !expandEnvironmentBlock }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = resolveSettingsCopy(copy.environmentTitle, copy.autoTranslate),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary
                                    )
                                    AutoTranslatedText(
                                        text = "Bordes, forma de esquinas y densidad de tarjetas",
                                        fontSize = 11.sp,
                                        color = theme.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (showEnvControls) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = theme.primaryAccent
                                )
                            }
                        }

                        if (showEnvControls) {
                            // A. Intensidad de los Bordes / Marcos (Nulo, Suave, Medio, Fuerte)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = resolveSettingsCopy(copy.borderTitle, copy.autoTranslate),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BorderStyleMode.entries.forEach { mode ->
                                        val selected = borderStyleMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) theme.primaryAccent else theme.bgColor,
                                            border = if (mode == BorderStyleMode.NONE && !selected) null else BorderStroke(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) theme.primaryAccent else theme.surfaceBorder.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectBorderStyleMode(mode) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = resolveSettingsCopy(copy.borderLabels.getValue(mode), copy.autoTranslate),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (selected) Color.White else theme.textPrimary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = if (mode == BorderStyleMode.NONE) "0 dp" else "${mode.widthDp} dp",
                                                    fontSize = 9.sp,
                                                    color = if (selected) Color.White.copy(alpha = 0.85f) else theme.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // B. Forma de Esquinas de Tarjetas
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = resolveSettingsCopy(copy.cornerTitle, copy.autoTranslate),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CornerStyleMode.entries.forEach { corner ->
                                        val selected = cornerStyleMode == corner
                                        Surface(
                                            shape = RoundedCornerShape(corner.radiusDp.dp),
                                            color = if (selected) theme.primaryAccent else theme.bgColor,
                                            border = sectionBorder,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectCornerStyleMode(corner) }
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = resolveSettingsCopy(copy.cornerLabels.getValue(corner), copy.autoTranslate),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else theme.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // C. Densidad Visual
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = resolveSettingsCopy(copy.densityTitle, copy.autoTranslate),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LayoutDensityMode.entries.forEach { density ->
                                        val selected = layoutDensityMode == density
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) theme.primaryAccent else theme.bgColor,
                                            border = sectionBorder,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectLayoutDensityMode(density) }
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = resolveSettingsCopy(copy.densityLabels.getValue(density), copy.autoTranslate),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else theme.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== SECCIÓN 3: WIDGETS DE INICIO, IDIOMA (24) Y NOTIFICACIONES ====================
        if (selectedSectionTab == 0 || selectedSectionTab == 3) {
            item {
                val previewContainerColor = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFF232738)
                    else -> theme.cardColor
                }
                val previewHeaderColor = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFFF8FAFC)
                    else -> theme.textPrimary
                }
                val previewSecondaryColor = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFF94A3B8)
                    else -> theme.textSecondary
                }
                val previewAddPillColor = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFFB9C3F5)
                    else -> theme.secondaryAccent
                }
                val previewAddIconColor = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFF1E2336)
                    else -> theme.primaryAccent
                }
                val pill1Color = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFF57A77B)
                    WidgetColorStyle.MONOCHROME_PALETTE -> theme.primaryAccent
                    else -> theme.primaryAccent
                }
                val pill2Color = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFF5293C8)
                    WidgetColorStyle.MONOCHROME_PALETTE -> theme.primaryAccent.copy(alpha = 0.82f)
                    else -> Color(0xFF5293C8)
                }
                val pill3Color = when (selectedWidgetStyle) {
                    WidgetColorStyle.SLATE_REFERENCE -> Color(0xFF7978C7)
                    WidgetColorStyle.MONOCHROME_PALETTE -> theme.primaryAccent.copy(alpha = 0.68f)
                    else -> Color(0xFF57A77B)
                }

                fun requestPinOrRefreshWidget(providerClass: Class<*>, widgetTitleEs: String) {
                    WidgetUpdater.refreshAllWidgets(context)
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val provider = ComponentName(context, providerClass)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
                        val pinned = appWidgetManager.requestPinAppWidget(provider, null, null)
                        if (!pinned) {
                            Toast.makeText(
                                context,
                                "Widget '$widgetTitleEs' actualizado con tu paleta ${theme.name}. Agrégalo desde tu pantalla de inicio.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            context,
                            "Widget '$widgetTitleEs' actualizado con tu paleta ${theme.name}. Mantén pulsada tu pantalla de inicio > Widgets.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AutoTranslatedText(
                                    text = "📱 Widgets Interactivos (3 Tipos)",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.primaryAccent
                                )
                                AutoTranslatedTemplate(
                                    "Sincronizados con tu paleta: {0}",
                                    theme.name,
                                    fontSize = 12.sp,
                                    color = theme.textSecondary
                                )
                            }
                            TextButton(
                                onClick = {
                                    WidgetUpdater.refreshAllWidgets(context)
                                    Toast.makeText(
                                        context,
                                        "Widgets actualizados con la paleta ${theme.name}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            ) {
                                AutoTranslatedText("Refrescar", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.primaryAccent)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WidgetColorStyle.entries.forEach { style ->
                                val isSelected = selectedWidgetStyle == style
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) theme.primaryAccent else theme.bgColor,
                                    border = if (isSelected) null else sectionBorder,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            selectedWidgetStyle = style
                                            WidgetPreferencesStore.setColorStyle(context, style)
                                            WidgetUpdater.refreshAllWidgets(context)
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AutoTranslatedText(
                                            text = when (style) {
                                                WidgetColorStyle.ACTIVE_PALETTE -> "Tu Paleta"
                                                WidgetColorStyle.CRYSTAL_GLASS -> "💎 Cristal"
                                                WidgetColorStyle.SLATE_REFERENCE -> "Pizarra"
                                                WidgetColorStyle.MONOCHROME_PALETTE -> "Monocromo"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) Color.White else theme.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Vista previa en vivo lado a lado (Calendario Mensual Visual + Agenda de Hoy con Píldoras)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = previewContainerColor,
                                border = BorderStroke(1.dp, theme.surfaceBorder.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(166.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AutoTranslatedText(
                                            text = "Calendario",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = previewHeaderColor
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text("‹ ›", fontSize = 11.sp, color = previewSecondaryColor, fontWeight = FontWeight.Bold)
                                            Surface(shape = RoundedCornerShape(50), color = previewAddPillColor) {
                                                Text(
                                                    text = "+",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = previewAddIconColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        weekdayHeadersForLanguage(currentLanguageObj).forEach { d ->
                                            Text(text = d.take(1), fontSize = 8.sp, fontWeight = FontWeight.Bold, color = previewSecondaryColor)
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(shape = RoundedCornerShape(5.dp), color = pill2Color, modifier = Modifier.fillMaxWidth()) {
                                            AutoTranslatedText(
                                                text = "⊙ Entrega proyecto",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Surface(shape = RoundedCornerShape(5.dp), color = pill1Color, modifier = Modifier.weight(1f)) {
                                                AutoTranslatedText("Reunión", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                            }
                                            Surface(shape = RoundedCornerShape(5.dp), color = pill3Color, modifier = Modifier.weight(1f)) {
                                                AutoTranslatedText("⊙ Revisión", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = previewContainerColor,
                                border = BorderStroke(1.dp, theme.surfaceBorder.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(166.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AutoTranslatedText("Hoy", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = previewHeaderColor)
                                        Surface(shape = RoundedCornerShape(50), color = previewAddPillColor) {
                                            Text("+", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = previewAddIconColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp))
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        val pColors = listOf(pill1Color, pill2Color, pill3Color)
                                        val sampleItems = activeTasks.filter { !it.isCompleted }.take(3)
                                        if (sampleItems.isEmpty()) {
                                            listOf(
                                                "Jornada de diseño" to pill3Color,
                                                "Avance • 10:00 AM" to pill2Color,
                                                "⊙ Presentación" to pill1Color
                                            ).forEach { (txt, bg) ->
                                                Surface(shape = RoundedCornerShape(8.dp), color = bg, modifier = Modifier.fillMaxWidth()) {
                                                    AutoTranslatedText(txt, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp))
                                                }
                                            }
                                        } else {
                                            sampleItems.forEachIndexed { idx, task ->
                                                Surface(shape = RoundedCornerShape(8.dp), color = pColors[idx % pColors.size], modifier = Modifier.fillMaxWidth()) {
                                                    Text(task.title, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { requestPinOrRefreshWidget(TodayWidgetProvider::class.java, "Agenda de Hoy (Píldoras)") },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                AutoTranslatedText("1. Agenda Hoy", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = { requestPinOrRefreshWidget(MonthCalendarWidgetProvider::class.java, "Calendario Mensual Visual") },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                AutoTranslatedText("2. Calendario", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = { requestPinOrRefreshWidget(FocusStreakWidgetProvider::class.java, "Enfoque y Racha Compacto") },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                AutoTranslatedText("3. Enfoque #1", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.25f))

                        // Idioma de la App (24 idiomas) + Notificaciones en el mismo bloque ordenado
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.bgColor,
                            border = sectionBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLanguageDropdownList = !showLanguageDropdownList }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = strings.appLanguageTitle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = "${currentLanguageObj.flagEmoji} ${currentLanguageObj.displayName} (${currentLanguageObj.code.uppercase()})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = theme.primaryAccent
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AutoTranslatedText(
                                        text = if (showLanguageDropdownList) "Ocultar" else "24 idiomas",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.primaryAccent
                                    )
                                    Icon(
                                        imageVector = if (showLanguageDropdownList) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AppLanguage.entries) { lang ->
                                val selected = currentLanguageObj == lang
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) theme.primaryAccent else theme.bgColor,
                                    border = if (selected) null else sectionBorder,
                                    modifier = Modifier.clickable { onSelectLanguage(lang.code) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = lang.flagEmoji, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = lang.displayName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else theme.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (showLanguageDropdownList) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = theme.bgColor,
                                border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    OutlinedTextField(
                                        value = languageSearchQuery,
                                        onValueChange = { languageSearchQuery = it },
                                        placeholder = {
                                            AutoTranslatedText("Buscar idioma...", fontSize = 12.sp, color = theme.textSecondary)
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Default.Search, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = appTextFieldColors(theme = theme, accent = theme.primaryAccent, containerColor = theme.cardColor)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 200.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        items(filteredLanguages, key = { it.code }) { lang ->
                                            val selected = currentLanguageObj == lang
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (selected) theme.primaryAccent else theme.cardColor,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        onSelectLanguage(lang.code)
                                                        showLanguageDropdownList = false
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(text = lang.flagEmoji, fontSize = 16.sp)
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Text(
                                                            text = lang.displayName,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (selected) Color.White else theme.textPrimary
                                                        )
                                                    }
                                                    Text(
                                                        text = if (lang.isRtl) "${lang.code.uppercase()} • RTL" else lang.code.uppercase(),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (selected) Color.White.copy(alpha = 0.9f) else theme.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.25f))

                        // Notificaciones y Recordatorios
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (notificationsEnabled)
                                        Icons.Default.NotificationsActive
                                    else Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = strings.notificationsTitle,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary
                                    )
                                    Text(
                                        text = strings.notificationsSubtitle(notificationsEnabled),
                                        fontSize = 11.sp,
                                        color = theme.textSecondary
                                    )
                                }
                            }

                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { onToggleNotifications(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = theme.primaryAccent
                                )
                            )
                        }

                        if (notificationsEnabled) {
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val sent = NotificationHelper.sendTestNotification(context, user.name)
                                        if (!sent) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            Toast.makeText(context, "¡Notificación enviada a la barra de estado!", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        NotificationHelper.sendTestNotification(context, user.name)
                                        Toast.makeText(context, "¡Notificación enviada a la barra de estado!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(resolveSettingsCopy(copy.testNotification, copy.autoTranslate), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // ==================== SECCIÓN 4: CENTRO DE ACCESIBILIDAD (11 HERRAMIENTAS) ====================
        if (selectedSectionTab == 0 || selectedSectionTab == 4) {
            item {
                val showAccDetails = selectedSectionTab == 4 || expandAccessibilityBlock
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandAccessibilityBlock = !expandAccessibilityBlock },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(theme.secondaryAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccessibilityNew,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = resolveSettingsCopy(copy.accessibilityTitle, copy.autoTranslate),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = theme.primaryAccent
                                    )
                                    AutoTranslatedTemplate(
                                        "11 herramientas gratuitas • {0} activas",
                                        activeAccessibilityCount.toString(),
                                        fontSize = 11.sp,
                                        color = theme.textSecondary
                                    )
                                }
                            }

                            if (selectedSectionTab == 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = theme.secondaryAccent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AutoTranslatedText(
                                            text = if (showAccDetails) "Ocultar" else "Abrir",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.primaryAccent
                                        )
                                        Icon(
                                            imageVector = if (showAccDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = theme.primaryAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (showAccDetails) {
                            HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.3f))

                            // 1 y 2. Modo para Daltónicos + Símbolos Geométricos
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = resolveSettingsCopy(copy.colorVisionTitle, copy.autoTranslate),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(theme.bgColor)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TaskColorChoices.forEach { choice ->
                                        val previewColor = adaptColorForColorblindMode(choice.color, colorblindMode)
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(previewColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = choice.symbol,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            Text(
                                                text = translatedUiString(choice.name).take(3),
                                                fontSize = 9.sp,
                                                color = theme.textSecondary
                                            )
                                        }
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ColorblindMode.entries) { mode ->
                                        val isSelected = colorblindMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) theme.primaryAccent else theme.bgColor,
                                            border = sectionBorder,
                                            modifier = Modifier
                                                .width(170.dp)
                                                .clickable { onSelectColorblindMode(mode) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    AutoTranslatedText(
                                                        text = mode.labelEs,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else theme.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isSelected) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                                AutoTranslatedText(
                                                    text = mode.descriptionEs,
                                                    fontSize = 10.sp,
                                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else theme.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.25f))

                            // 3. Escalado Tipográfico (5 Niveles)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = resolveSettingsCopy(copy.typographyTitle, copy.autoTranslate),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(FontScaleMode.entries) { scaleOption ->
                                        val selected = fontScaleMode == scaleOption
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) theme.primaryAccent else theme.bgColor,
                                            border = sectionBorder,
                                            modifier = Modifier.clickable { onSelectFontScaleMode(scaleOption) }
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AutoTranslatedText(
                                                    text = scaleOption.labelEs,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else theme.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.25f))

                            // 4–11. Interruptores de accesibilidad
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.Contrast,
                                title = resolveSettingsCopy(copy.accessibilityItems[0].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[0].second, copy.autoTranslate),
                                checked = highContrastEnabled,
                                onCheckedChange = onToggleHighContrast
                            )
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.FormatSize,
                                title = resolveSettingsCopy(copy.accessibilityItems[1].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[1].second, copy.autoTranslate),
                                checked = dyslexiaFriendlyEnabled,
                                onCheckedChange = onToggleDyslexiaFriendly
                            )
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.PanTool,
                                title = resolveSettingsCopy(copy.accessibilityItems[2].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[2].second, copy.autoTranslate),
                                checked = leftHandedMode,
                                onCheckedChange = onToggleLeftHandedMode
                            )
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.MotionPhotosOff,
                                title = resolveSettingsCopy(copy.accessibilityItems[3].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[3].second, copy.autoTranslate),
                                checked = reduceMotion,
                                onCheckedChange = onToggleReduceMotion
                            )
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.TouchApp,
                                title = resolveSettingsCopy(copy.accessibilityItems[4].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[4].second, copy.autoTranslate),
                                checked = largeTouchTargets,
                                onCheckedChange = onToggleLargeTouchTargets
                            )
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.SelfImprovement,
                                title = resolveSettingsCopy(copy.accessibilityItems[5].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[5].second, copy.autoTranslate),
                                checked = zenFocusMode,
                                onCheckedChange = onToggleZenFocusMode
                            )
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.Vibration,
                                title = resolveSettingsCopy(copy.accessibilityItems[6].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[6].second, copy.autoTranslate),
                                checked = hapticFeedbackEnabled,
                                onCheckedChange = onToggleHapticFeedback
                            )
                            AccessibilitySwitchItem(
                                theme = theme,
                                icon = Icons.Default.VisibilityOff,
                                title = resolveSettingsCopy(copy.accessibilityItems[7].first, copy.autoTranslate),
                                subtitle = resolveSettingsCopy(copy.accessibilityItems[7].second, copy.autoTranslate),
                                checked = privacyBlurMode,
                                onCheckedChange = onTogglePrivacyBlur
                            )
                        }
                    }
                }
            }
        }

        // ==================== SECCIÓN 4B: SENSORES DE MOVIMIENTO (AGITAR TELÉFONO) ====================
        if (selectedSectionTab == 0 || selectedSectionTab == 5) {
            item {
                val hasAccelerometer = remember(context) { hasAccelerometerSensor(context) }
                var draftCustomTitle by remember(shakeCustomQuickTaskTitle) {
                    mutableStateOf(shakeCustomQuickTaskTitle)
                }
                var draftCustomCategory by remember(shakeCustomQuickTaskCategory) {
                    mutableStateOf(shakeCustomQuickTaskCategory)
                }
                val isCustomTemplateSelected = shakeQuickTemplateId == ShakeSecondAction.CUSTOM_TEMPLATE_ID
                val activeTemplatePreview = remember(shakeQuickTemplateId, draftCustomTitle, draftCustomCategory) {
                    if (isCustomTemplateSelected) {
                        val title = draftCustomTitle.trim().ifBlank { "Escribe tu tarea rápida personalizada" }
                        "$title (${draftCustomCategory.ifBlank { "Personal" }})"
                    } else {
                        val tpl = QuickTaskTemplates.firstOrNull { it.id == shakeQuickTemplateId }
                            ?: QuickTaskTemplates.first()
                        "${tpl.defaultTitle} (${tpl.category})"
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    AutoTranslatedText(
                                        text = "Sensores de Movimiento (Agitar)",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = theme.primaryAccent
                                    )
                                    AutoTranslatedText(
                                        text = if (hasAccelerometer)
                                            "Acelerómetro detectado • Control rápido por gestos"
                                        else
                                            "Sin acelerómetro físico (usa el botón de prueba)",
                                        fontSize = 11.sp,
                                        color = if (hasAccelerometer) AccentGreen else theme.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Switch(
                                checked = shakeSensorEnabled,
                                onCheckedChange = onToggleShakeSensor,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = theme.primaryAccent
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.bgColor,
                            border = sectionBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AutoTranslatedText(
                                    text = "1er agitado (fuera de la ventana): Abre la ventana de Nueva Tarea.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.textPrimary
                                )
                                AutoTranslatedText(
                                    text = "2do agitado (dentro de la ventana de tarea): Ejecuta la segunda función (por defecto, rellena tu tarea rápida).",
                                    fontSize = 11.sp,
                                    color = theme.textSecondary
                                )
                                AutoTranslatedText(
                                    text = "3er agitado (con la tarea lista en la ventana): Guarda la tarea automáticamente y cierra la ventana.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.primaryAccent
                                )
                            }
                        }

                        if (shakeSensorEnabled) {
                            // Sensibilidad del acelerómetro
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AutoTranslatedText(
                                    text = "Sensibilidad al agitar",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ShakeSensitivity.entries.forEach { level ->
                                        val isSelected = shakeSensitivity == level
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) theme.primaryAccent else theme.bgColor,
                                            border = if (isSelected) null else sectionBorder,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectShakeSensitivity(level) }
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AutoTranslatedText(
                                                    text = level.labelEs,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Color.White else theme.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.5f))

                            // Segunda función configurable dentro de la ventana de tareas
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AutoTranslatedText(
                                    text = "Segunda función (al agitar dentro de la ventana de tarea)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )

                                ShakeSecondAction.entries.forEach { actionOption ->
                                    val selected = shakeSecondAction == actionOption
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) theme.primaryAccent.copy(alpha = 0.14f) else theme.bgColor,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) theme.primaryAccent else theme.surfaceBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectShakeSecondAction(actionOption) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = { onSelectShakeSecondAction(actionOption) },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = theme.primaryAccent
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                AutoTranslatedText(
                                                    text = actionOption.labelEs,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = theme.textPrimary
                                                )
                                                AutoTranslatedText(
                                                    text = actionOption.descriptionEs,
                                                    fontSize = 11.sp,
                                                    color = theme.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Selector de la tarea rápida cuando la segunda función es poner o guardar tarea rápida
                            if (shakeSecondAction == ShakeSecondAction.FILL_QUICK_TASK ||
                                shakeSecondAction == ShakeSecondAction.AUTO_CREATE_QUICK_TASK
                            ) {
                                HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.5f))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AutoTranslatedText(
                                        text = "Tarea rápida predeterminada al agitar la segunda vez",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary
                                    )
                                    AutoTranslatedTemplate(
                                        "Seleccionada: {0}",
                                        activeTemplatePreview,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = theme.primaryAccent
                                    )

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        item(key = ShakeSecondAction.CUSTOM_TEMPLATE_ID) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isCustomTemplateSelected) theme.primaryAccent else theme.bgColor,
                                                border = if (isCustomTemplateSelected) null else sectionBorder,
                                                modifier = Modifier.clickable {
                                                    onSelectShakeQuickTemplate(ShakeSecondAction.CUSTOM_TEMPLATE_ID)
                                                }
                                            ) {
                                                AutoTranslatedText(
                                                    text = "Personalizada",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isCustomTemplateSelected) Color.White else theme.textPrimary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                        items(QuickTaskTemplates, key = { it.id }) { tpl ->
                                            val isSelected = shakeQuickTemplateId == tpl.id
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSelected) theme.primaryAccent else theme.bgColor,
                                                border = if (isSelected) null else sectionBorder,
                                                modifier = Modifier.clickable {
                                                    onSelectShakeQuickTemplate(tpl.id)
                                                }
                                            ) {
                                                AutoTranslatedText(
                                                    text = tpl.name,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Color.White else theme.textPrimary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (isCustomTemplateSelected) {
                                        OutlinedTextField(
                                            value = draftCustomTitle,
                                            onValueChange = {
                                                draftCustomTitle = it
                                                onUpdateShakeCustomQuickTask(it, draftCustomCategory)
                                            },
                                            label = {
                                                AutoTranslatedText(
                                                    "Título de tu tarea rápida personalizada",
                                                    color = theme.textSecondary
                                                )
                                            },
                                            placeholder = {
                                                Text(
                                                    "Ej. Tomar agua y revisar pendientes",
                                                    fontSize = 12.sp,
                                                    color = theme.textSecondary
                                                )
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = appTextFieldColors(
                                                theme = theme,
                                                accent = theme.primaryAccent,
                                                containerColor = theme.bgColor
                                            )
                                        )

                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(BuiltInTaskCategories, key = { it }) { cat ->
                                                val catSelected = draftCustomCategory == cat
                                                FilterChip(
                                                    selected = catSelected,
                                                    onClick = {
                                                        draftCustomCategory = cat
                                                        onUpdateShakeCustomQuickTask(draftCustomTitle, cat)
                                                    },
                                                    label = {
                                                        AutoTranslatedText(cat, fontSize = 11.sp)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { onSimulatePhoneShake() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, theme.primaryAccent)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                AutoTranslatedText(
                                    text = "Probar agitado ahora (abrir ventana de tarea)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.primaryAccent
                                )
                            }
                        }
                    }
                }
            }

            // ==================== PANEL DOBLE: SENSOR DE LUZ AMBIENTAL (TYPE_LIGHT) ====================
            item {
                val hasLight = remember(context) { hasLightSensor(context) }
                val luxDisplay = remember(liveAmbientLux) {
                    val v = liveAmbientLux
                    if (v == null) "Sin lectura" else "${v.toInt()} lx"
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    AutoTranslatedText(
                                        text = "Sensor de Luz Ambiental (Tema Automático)",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = theme.primaryAccent
                                    )
                                    AutoTranslatedText(
                                        text = if (hasLight)
                                            "Sensor TYPE_LIGHT detectado • Lectura en vivo: $luxDisplay"
                                        else
                                            "Sin sensor de luz físico en este dispositivo",
                                        fontSize = 11.sp,
                                        color = if (hasLight) AccentGreen else theme.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Switch(
                                checked = autoLightThemeSensorEnabled,
                                onCheckedChange = onToggleAutoLightThemeSensor,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = theme.primaryAccent
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.bgColor,
                            border = sectionBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    AutoTranslatedText(
                                        text = "Cambia automáticamente entre Modo Oscuro y Modo Claro según la iluminación del lugar (con histéresis anti-parpadeo).",
                                        fontSize = 11.sp,
                                        color = theme.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = theme.primaryAccent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = luxDisplay,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = theme.primaryAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (autoLightThemeSensorEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AutoTranslatedText(
                                    text = "Umbral para activar Modo Oscuro",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LightSensorThreshold.entries.forEach { level ->
                                        val selected = lightSensorThreshold == level
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) theme.primaryAccent else theme.bgColor,
                                            border = if (selected) null else sectionBorder,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectLightSensorThreshold(level) }
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AutoTranslatedText(
                                                    text = level.labelEs,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else theme.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==================== PANEL DOBLE: SENSOR DE PROXIMIDAD (TYPE_PROXIMITY) ====================
            item {
                val hasProximity = remember(context) { hasProximitySensor(context) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                    border = sectionBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PanTool,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    AutoTranslatedText(
                                        text = "Sensor de Proximidad (Privacidad y Enfoque)",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = theme.primaryAccent
                                    )
                                    AutoTranslatedText(
                                        text = if (hasProximity) {
                                            val stateLabel = if (liveProximityNear) "Objeto cerca / Cubierto" else "Despejado"
                                            "Sensor TYPE_PROXIMITY detectado • Estado: $stateLabel"
                                        } else {
                                            "Sin sensor de proximidad físico (usa el botón de prueba)"
                                        },
                                        fontSize = 11.sp,
                                        color = if (hasProximity) AccentGreen else theme.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Switch(
                                checked = proximitySensorEnabled,
                                onCheckedChange = onToggleProximitySensor,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = theme.primaryAccent
                                )
                            )
                        }

                        if (proximitySensorEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AutoTranslatedText(
                                    text = "Acción al pasar la mano o cubrir la parte superior del teléfono",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )

                                ProximitySensorAction.entries.forEach { actionOption ->
                                    val selected = proximitySensorAction == actionOption
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) theme.primaryAccent.copy(alpha = 0.14f) else theme.bgColor,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) theme.primaryAccent else theme.surfaceBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectProximitySensorAction(actionOption) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = { onSelectProximitySensorAction(actionOption) },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = theme.primaryAccent
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                AutoTranslatedText(
                                                    text = actionOption.labelEs,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = theme.textPrimary
                                                )
                                                AutoTranslatedText(
                                                    text = actionOption.descriptionEs,
                                                    fontSize = 11.sp,
                                                    color = theme.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onSimulateProximityTrigger() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, theme.primaryAccent)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AutoTranslatedText(
                                        text = "Probar sensor de proximidad ahora",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== SECCIÓN 5: INFORMACIÓN Y RESTABLECIMIENTO ====================
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                border = sectionBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = theme.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                AutoTranslatedText(
                                    text = "Todas las funciones están activas gratis",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                AutoTranslatedText(
                                    text = "Sin cobros ni anuncios simulados",
                                    fontSize = 11.sp,
                                    color = theme.textSecondary
                                )
                            }
                        }

                        TextButton(onClick = { onOpenProPaywall("Compras y anuncios") }) {
                            AutoTranslatedText("Ver detalle", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.primaryAccent)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onResetDefaultPreferences()
                                Toast.makeText(context, strings.resetDefaultsDoneToast, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DangerRed)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.resetDefaultsButton,
                                color = DangerRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDataDisclosure) {
        AlertDialog(
            onDismissRequest = { showDataDisclosure = false },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedText(
                    text = "Datos y privacidad",
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        "Los perfiles, correos, tareas, notas, recordatorios, PIN y fotos se guardan en el almacenamiento privado de este dispositivo. El PIN solo bloquea el cambio de perfil; no cifra los datos.",
                        "Las contraseñas y PIN se guardan como verificadores derivados con sal, no como texto legible.",
                        "Por defecto tus datos permanecen solo en este dispositivo. Si configuras voluntariamente un servidor HTTPS de sincronización, las tareas (sin rutas locales de fotos) se sincronizan mediante TLS y puedes cerrar sesión o eliminar tu cuenta remota desde Ajustes.",
                        "Si activas recordatorios, Android puede mostrar el título y la prioridad de la tarea en una notificación.",
                        "La traducción usa modelos de ML Kit descargados al dispositivo; el texto se traduce localmente y no se envía al servicio de traducción.",
                        "Los archivos JSON solo se exportan si tú inicias la exportación y eliges dónde guardarlos.",
                        "Los datos locales se conservan hasta que elimines el perfil o borres los datos de la app; los archivos exportados siguen donde los guardes.",
                        "Puedes borrar un perfil local desde la pantalla de selección y eliminar tu cuenta remota desde el panel de sincronización HTTPS.",
                        "Antes de distribuir la app, publica también una política de privacidad con el responsable legal, contacto y mercados de lanzamiento."
                    ).forEach { disclosure ->
                        AutoTranslatedText(
                            text = "• $disclosure",
                            fontSize = 13.sp,
                            color = theme.textSecondary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDataDisclosure = false }) {
                    AutoTranslatedText("Cerrar", color = theme.primaryAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showGoogleLinkManualDialog) {
        AlertDialog(
            onDismissRequest = { showGoogleLinkManualDialog = false },
            containerColor = theme.cardColor,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoogleBrandGIcon(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    AutoTranslatedText(
                        text = "Vincular con Google",
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.textPrimary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AutoTranslatedText(
                        text = "Ingresa tu correo de Google para vincular este perfil:",
                        fontSize = 12.sp,
                        color = theme.textSecondary
                    )
                    OutlinedTextField(
                        value = draftGoogleLinkEmail,
                        onValueChange = { draftGoogleLinkEmail = it },
                        label = { AutoTranslatedText("Correo @gmail.com", color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = appTextFieldColors(theme = theme, accent = theme.primaryAccent, containerColor = theme.bgColor)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val raw = draftGoogleLinkEmail.trim().lowercase()
                        val finalEmail = if (raw.isNotBlank() && !raw.contains("@")) "$raw@gmail.com" else raw
                        if (finalEmail.isNotBlank() && finalEmail.contains("@")) {
                            onLinkWithGoogle(finalEmail, null)
                            syncRefreshTrigger++
                            showGoogleLinkManualDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                ) {
                    AutoTranslatedText("Vincular", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleLinkManualDialog = false }) {
                    AutoTranslatedText("Cancelar", color = theme.textSecondary)
                }
            }
        )
    }

    if (showSyncConfigDialog) {
        var showAdvancedServerSection by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSyncBusy) showSyncConfigDialog = false },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedText(
                    text = "Sincronización con tu cuenta",
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AutoTranslatedText(
                        text = "Tus tareas siempre están guardadas en tu teléfono. Si conectas tu cuenta, se actualizarán automáticamente entre tus dispositivos cuando tengas internet.",
                        fontSize = 12.sp,
                        color = theme.textSecondary
                    )

                    // Interruptor simple de sincronización automática
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = theme.bgColor,
                        border = sectionBorder
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AutoTranslatedText(
                                    text = "Sincronización automática",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary
                                )
                                AutoTranslatedText(
                                    text = "Actualiza tus tareas sola en segundo plano",
                                    fontSize = 11.sp,
                                    color = theme.textSecondary
                                )
                            }
                            Switch(
                                checked = syncSnapshot.autoSyncEnabled,
                                onCheckedChange = { enabled ->
                                    syncStore.setAutoSyncEnabled(user.id, enabled)
                                    syncRefreshTrigger++
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = theme.primaryAccent
                                )
                            )
                        }
                    }

                    if (!syncSnapshot.isAuthenticated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !isRemoteRegisterMode,
                                onClick = { isRemoteRegisterMode = false },
                                label = { AutoTranslatedText("Iniciar sesión", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = isRemoteRegisterMode,
                                onClick = { isRemoteRegisterMode = true },
                                label = { AutoTranslatedText("Crear cuenta", fontSize = 11.sp) }
                            )
                        }

                        OutlinedTextField(
                            value = draftServerUrl,
                            onValueChange = {
                                draftServerUrl = it
                                syncFeedbackMessage = null
                            },
                            label = { AutoTranslatedText("IP de tu PC o URL del servidor (http:// o https://)", color = theme.textSecondary) },
                            placeholder = { Text(TaskSyncClient.FALLBACK_PC_WIFI_URL, fontSize = 12.sp, color = theme.textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = appTextFieldColors(theme = theme, accent = theme.primaryAccent, containerColor = theme.bgColor)
                        )

                        if (draftServerUrl.isNotBlank() && !draftServerUrl.trim().startsWith("https://", ignoreCase = true)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AutoTranslatedText(
                                    text = "Aviso de seguridad: Estás usando una conexión HTTP sin HTTPS. La app permite el acceso libremente, pero usar HTTP sin cifrado puede tener riesgos de seguridad en redes públicas.",
                                    fontSize = 11.sp,
                                    color = theme.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = !isSyncBusy,
                                onClick = {
                                    isSyncBusy = true
                                    syncFeedbackMessage = "Buscando PC en la red Wi-Fi..."
                                    coroutineScope.launch {
                                        val (foundUrl, msg) = TaskSyncClient.discoverLocalServer()
                                        if (!foundUrl.isNullOrBlank()) {
                                            draftServerUrl = foundUrl
                                            syncStore.setServerUrl(user.id, foundUrl)
                                            syncRefreshTrigger++
                                        } else {
                                            draftServerUrl = TaskSyncClient.FALLBACK_PC_WIFI_URL
                                        }
                                        syncFeedbackMessage = msg
                                        isSyncBusy = false
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Buscar PC (Wi-Fi)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    draftServerUrl = "http://10.0.2.2:8080"
                                    syncFeedbackMessage = null
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Emulador PC", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedTextField(
                            value = draftRemoteEmail,
                            onValueChange = { draftRemoteEmail = it },
                            label = { AutoTranslatedText("Correo electrónico", color = theme.textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = appTextFieldColors(theme = theme, accent = theme.primaryAccent, containerColor = theme.bgColor)
                        )

                        OutlinedTextField(
                            value = draftRemotePassword,
                            onValueChange = { draftRemotePassword = it },
                            label = { AutoTranslatedText("Contraseña (mín. 4 caracteres)", color = theme.textSecondary) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = appTextFieldColors(theme = theme, accent = theme.primaryAccent, containerColor = theme.bgColor)
                        )

                        Button(
                            onClick = {
                                if (draftServerUrl.isBlank()) {
                                    showAdvancedServerSection = true
                                    syncFeedbackMessage = "Ingresa la IP de tu PC (ej. http://10.140.250.218:8080) o toca 'Mi PC (Wi-Fi)' para conectar con TodoListServer."
                                } else if (!isSyncBusy) {
                                    isSyncBusy = true
                                    coroutineScope.launch {
                                        val authRes = TaskSyncClient.authenticateRemote(
                                            context = context,
                                            userId = user.id,
                                            serverUrl = draftServerUrl,
                                            isRegister = isRemoteRegisterMode,
                                            name = user.name,
                                            email = draftRemoteEmail,
                                            password = draftRemotePassword
                                        )
                                        draftRemotePassword = ""
                                        if (authRes.success) {
                                            val syncRes = TaskSyncClient.syncUserTasks(
                                                context = context,
                                                dbHelper = dbHelper,
                                                userId = user.id
                                            )
                                            syncFeedbackMessage = syncRes.message
                                            onTasksSynced()
                                        } else {
                                            syncFeedbackMessage = authRes.message
                                        }
                                        isSyncBusy = false
                                        syncRefreshTrigger++
                                    }
                                }
                            },
                            enabled = !isSyncBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                        ) {
                            AutoTranslatedText(
                                text = if (isRemoteRegisterMode) "Crear cuenta y conectar" else "Conectar mi cuenta",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
                        AutoTranslatedTemplate(
                            "Conectado como {0}",
                            syncSnapshot.remoteEmail,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentGreen
                        )

                        Button(
                            onClick = {
                                if (!isSyncBusy) {
                                    isSyncBusy = true
                                    coroutineScope.launch {
                                        val result = TaskSyncClient.syncUserTasks(
                                            context = context,
                                            dbHelper = dbHelper,
                                            userId = user.id
                                        )
                                        isSyncBusy = false
                                        syncFeedbackMessage = result.message
                                        syncRefreshTrigger++
                                        onTasksSynced()
                                    }
                                }
                            },
                            enabled = !isSyncBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                        ) {
                            AutoTranslatedText(
                                text = if (isSyncBusy) "Actualizando..." else "Actualizar ahora",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isSyncBusy) {
                                        isSyncBusy = true
                                        coroutineScope.launch {
                                            val res = TaskSyncClient.logoutRemote(context, user.id)
                                            isSyncBusy = false
                                            syncFeedbackMessage = res.message
                                            syncRefreshTrigger++
                                        }
                                    }
                                },
                                enabled = !isSyncBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                AutoTranslatedText("Desconectar cuenta", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { showDeleteRemoteAccountConfirm = true },
                                enabled = !isSyncBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DangerRed)
                            ) {
                                AutoTranslatedText("Eliminar cuenta en nube", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DangerRed)
                            }
                        }
                    }

                    // Sección avanzada oculta por defecto para no confundir a usuarios normales
                    TextButton(
                        onClick = { showAdvancedServerSection = !showAdvancedServerSection },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AutoTranslatedText(
                            text = if (showAdvancedServerSection)
                                "Ocultar opciones avanzadas ▲"
                            else
                                "Opciones avanzadas (Servidor propio) ▼",
                            fontSize = 11.sp,
                            color = theme.textSecondary
                        )
                    }

                    if (showAdvancedServerSection) {
                        OutlinedTextField(
                            value = draftServerUrl,
                            onValueChange = {
                                draftServerUrl = it
                                syncFeedbackMessage = null
                            },
                            label = { AutoTranslatedText("Dirección IP o URL del servidor (http:// o https://)", color = theme.textSecondary) },
                            placeholder = { Text(TaskSyncClient.FALLBACK_PC_WIFI_URL, fontSize = 12.sp, color = theme.textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = appTextFieldColors(theme = theme, accent = theme.primaryAccent, containerColor = theme.bgColor)
                        )

                        if (draftServerUrl.isNotBlank() && !draftServerUrl.trim().startsWith("https://", ignoreCase = true)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AutoTranslatedText(
                                    text = "Aviso de seguridad: Conexión HTTP (sin HTTPS) habilitada. Usar HTTP sin cifrado puede tener riesgos si te conectas fuera de tu red local.",
                                    fontSize = 11.sp,
                                    color = theme.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isSyncBusy) {
                                        isSyncBusy = true
                                        coroutineScope.launch {
                                            val res = TaskSyncClient.checkHealth(draftServerUrl)
                                            isSyncBusy = false
                                            syncFeedbackMessage = res.message
                                            if (res.success) {
                                                syncStore.setServerUrl(user.id, draftServerUrl)
                                                syncRefreshTrigger++
                                            }
                                        }
                                    }
                                },
                                enabled = !isSyncBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                AutoTranslatedText("Probar conexión", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            if (syncSnapshot.serverUrl.isNotBlank() && !syncSnapshot.isAuthenticated) {
                                TextButton(
                                    onClick = {
                                        syncStore.clearSessionForUser(user.id, clearServerUrl = true)
                                        draftServerUrl = ""
                                        syncFeedbackMessage = "Guardado solo en este teléfono."
                                        syncRefreshTrigger++
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    AutoTranslatedText("Restablecer", fontSize = 11.sp, color = theme.textSecondary)
                                }
                            }
                        }
                    }

                    if (!syncFeedbackMessage.isNullOrBlank()) {
                        Text(
                            text = syncFeedbackMessage.orEmpty(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryAccent
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSyncConfigDialog = false },
                    enabled = !isSyncBusy
                ) {
                    AutoTranslatedText("Cerrar", color = theme.primaryAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDeleteRemoteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isSyncBusy) showDeleteRemoteAccountConfirm = false },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedText(
                    text = "Eliminar cuenta remota permanentemente",
                    fontWeight = FontWeight.ExtraBold,
                    color = DangerRed
                )
            },
            text = {
                AutoTranslatedText(
                    text = "Se revocarán todas las sesiones y se eliminarán del servidor HTTP/HTTPS tu cuenta remota y todas tus tareas sincronizadas. Tus tareas locales en este dispositivo se conservarán en modo solo local.",
                    fontSize = 13.sp,
                    color = theme.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!isSyncBusy) {
                            isSyncBusy = true
                            coroutineScope.launch {
                                val res = TaskSyncClient.deleteRemoteAccount(
                                    context = context,
                                    dbHelper = dbHelper,
                                    userId = user.id
                                )
                                isSyncBusy = false
                                showDeleteRemoteAccountConfirm = false
                                syncFeedbackMessage = res.message
                                syncRefreshTrigger++
                                onTasksSynced()
                                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isSyncBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    AutoTranslatedText("Eliminar del servidor", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteRemoteAccountConfirm = false },
                    enabled = !isSyncBusy
                ) {
                    AutoTranslatedText("Cancelar", color = theme.textSecondary)
                }
            }
        )
    }

    // Modal para configurar el PIN de 4 dígitos
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedText(text = "🔒 Configurar PIN de 4 Dígitos",
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AutoTranslatedTemplate(
                        "Este PIN se solicitará antes de abrir el perfil de {0} desde la pantalla de selección de cuentas.",
                        user.name,
                        fontSize = 13.sp,
                        color = theme.textSecondary
                    )
                    OutlinedTextField(
                        value = draftPinCode,
                        onValueChange = {
                            if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                                draftPinCode = it
                                pinDialogError = ""
                            }
                        },
                        label = { AutoTranslatedText("PIN de 4 dígitos", color = theme.textSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = pinDialogError.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = appTextFieldColors(
                            theme = theme,
                            accent = theme.primaryAccent,
                            isError = pinDialogError.isNotEmpty(),
                            containerColor = theme.bgColor
                        )
                    )
                    if (pinDialogError.isNotEmpty()) {
                        Text(
                            text = pinDialogError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DangerRed
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftPinCode.length == 4) {
                            onUpdateUserPin(draftPinCode)
                            showPinDialog = false
                            Toast.makeText(
                                context,
                                "🔒 PIN de 4 dígitos guardado en el perfil",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            pinDialogError = "⚠️ El PIN debe tener exactamente 4 números."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                ) {
                    AutoTranslatedText("Guardar PIN", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    AutoTranslatedText("Cancelar", color = theme.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun AccessibilitySwitchItem(
    theme: AppThemePalette,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = theme.primaryAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = theme.textSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = theme.primaryAccent
            )
        )
    }
}

internal data class SettingsTranslations(
    val testNotification: String,
    val environmentTitle: String,
    val environmentSubtitle: String,
    val borderTitle: String,
    val borderLabels: Map<BorderStyleMode, String>,
    val borderDescriptions: Map<BorderStyleMode, String>,
    val cornerTitle: String,
    val cornerLabels: Map<CornerStyleMode, String>,
    val densityTitle: String,
    val densityLabels: Map<LayoutDensityMode, String>,
    val accessibilityTitle: String,
    val accessibilitySubtitle: String,
    val colorVisionTitle: String,
    val typographyTitle: String,
    val accessibilityItems: List<Pair<String, String>>,
    val autoTranslate: Boolean = false
)

internal fun settingsTranslations(language: AppLanguage): SettingsTranslations = when (language) {
    AppLanguage.ZH_CN -> SettingsTranslations(
        testNotification = "发送测试通知",
        environmentTitle = "界面与边框自定义",
        environmentSubtitle = "调整边框强度、卡片形状和界面密度，打造专属体验",
        borderTitle = "边框样式与强度",
        borderLabels = mapOf(
            BorderStyleMode.NONE to "无",
            BorderStyleMode.SUBTLE to "轻柔",
            BorderStyleMode.MEDIUM to "中等",
            BorderStyleMode.STRONG to "强烈"
        ),
        borderDescriptions = mapOf(
            BorderStyleMode.NONE to "卡片不显示外框",
            BorderStyleMode.SUBTLE to "细腻柔和的边框，不会造成视觉干扰",
            BorderStyleMode.MEDIUM to "边框清晰，强度均衡",
            BorderStyleMode.STRONG to "粗边框，最高对比度"
        ),
        cornerTitle = "卡片与容器形状",
        cornerLabels = mapOf(
            CornerStyleMode.SHARP to "简约直角",
            CornerStyleMode.ROUNDED to "经典圆角",
            CornerStyleMode.PILL to "超圆润气泡"
        ),
        densityTitle = "界面布局密度",
        densityLabels = mapOf(
            LayoutDensityMode.COMPACT to "紧凑",
            LayoutDensityMode.COMFORTABLE to "舒适",
            LayoutDensityMode.SPACIOUS to "宽松"
        ),
        accessibilityTitle = "视觉、认知与行动无障碍中心",
        accessibilitySubtitle = "永久免费 • 无障碍工具已保存至 DataStore",
        colorVisionTitle = "1–2. 色觉辅助与几何符号",
        typographyTitle = "3. 字体缩放（5 个级别，最高 145%）",
        accessibilityItems = listOf(
            "4. 文字与边框高对比" to "将次要文字调整为清晰易读",
            "5. 易读 / 阅读障碍模式" to "增加字母间距、行高和字重",
            "6. 左手 / 单手模式" to "将浮动按钮（+）移到屏幕左侧",
            "7. 减少动态效果（光敏）" to "关闭滑动和动画，减少眩晕不适",
            "8. 加大触控区域（52dp+）" to "放大按钮、复选框和间距，提升操作精度",
            "9. 禅意专注 / ADHD 模式" to "隐藏次要内容，仅显示最紧急的 3 项",
            "10. 触觉反馈（振动）" to "完成任务或更改设置时提供触觉确认",
            "11. 公共视图隐私模式" to "在概览屏幕隐藏任务标题"
        )
    )
    AppLanguage.ZH_TW -> SettingsTranslations(
        testNotification = "傳送測試通知",
        environmentTitle = "介面與邊框自訂",
        environmentSubtitle = "調整邊框強度、卡片形狀與介面密度，打造專屬體驗",
        borderTitle = "邊框樣式與強度",
        borderLabels = mapOf(BorderStyleMode.NONE to "無", BorderStyleMode.SUBTLE to "柔和", BorderStyleMode.MEDIUM to "中等", BorderStyleMode.STRONG to "強烈"),
        borderDescriptions = mapOf(BorderStyleMode.NONE to "卡片不顯示外框", BorderStyleMode.SUBTLE to "細緻柔和的邊框", BorderStyleMode.MEDIUM to "邊框清晰且強度均衡", BorderStyleMode.STRONG to "粗邊框，最高對比度"),
        cornerTitle = "卡片與容器形狀",
        cornerLabels = mapOf(CornerStyleMode.SHARP to "簡約直角", CornerStyleMode.ROUNDED to "經典圓角", CornerStyleMode.PILL to "超圓潤氣泡"),
        densityTitle = "介面版面密度",
        densityLabels = mapOf(LayoutDensityMode.COMPACT to "緊湊", LayoutDensityMode.COMFORTABLE to "舒適", LayoutDensityMode.SPACIOUS to "寬敞"),
        accessibilityTitle = "視覺、認知與行動無障礙中心",
        accessibilitySubtitle = "永久免费 • 無障礙工具已儲存至 DataStore",
        colorVisionTitle = "1–2. 色覺輔助與幾何符號",
        typographyTitle = "3. 字體縮放（5 個級別，最高 145%）",
        accessibilityItems = listOf(
            "4. 文字與邊框高對比" to "讓次要文字清晰易讀",
            "5. 易讀 / 閱讀障礙模式" to "增加字母間距、行高與字重",
            "6. 左手 / 單手模式" to "將浮動按鈕（+）移至螢幕左側",
            "7. 減少動態效果（光敏）" to "關閉滑動與動畫，減少暈眩不適",
            "8. 加大觸控區域（52dp+）" to "放大按鈕、核取方塊與間距，提升操作精確度",
            "9. 禪意專注 / ADHD 模式" to "隱藏次要內容，只顯示最緊急的 3 項",
            "10. 觸覺回饋（震動）" to "完成任務或變更設定時提供觸覺確認",
            "11. 公開檢視隱私模式" to "在總覽畫面隱藏任務標題"
        )
    )
    AppLanguage.EN -> SettingsTranslations(
        testNotification = "Send test notification",
        environmentTitle = "Interface and Border Customization",
        environmentSubtitle = "Adjust border strength, card shapes, and layout density to make the app your own",
        borderTitle = "Border Style and Strength",
        borderLabels = mapOf(BorderStyleMode.NONE to "None", BorderStyleMode.SUBTLE to "Subtle", BorderStyleMode.MEDIUM to "Medium", BorderStyleMode.STRONG to "Strong"),
        borderDescriptions = mapOf(BorderStyleMode.NONE to "Cards without outer borders", BorderStyleMode.SUBTLE to "Thin, soft borders that stay out of the way", BorderStyleMode.MEDIUM to "Clear borders with balanced emphasis", BorderStyleMode.STRONG to "Thick, high-contrast borders"),
        cornerTitle = "Card and Container Shapes",
        cornerLabels = mapOf(CornerStyleMode.SHARP to "Minimal square", CornerStyleMode.ROUNDED to "Classic rounded", CornerStyleMode.PILL to "Extra round / Bubble"),
        densityTitle = "Interface Layout Density",
        densityLabels = mapOf(LayoutDensityMode.COMPACT to "Compact", LayoutDensityMode.COMFORTABLE to "Comfortable", LayoutDensityMode.SPACIOUS to "Spacious"),
        accessibilityTitle = "Visual, Cognitive, and Motor Accessibility",
        accessibilitySubtitle = "Always free • Inclusive tools saved in DataStore",
        colorVisionTitle = "1–2. Color vision support and geometric symbols",
        typographyTitle = "3. Font scaling (5 levels up to 145%)",
        accessibilityItems = listOf(
            "4. High contrast text and borders" to "Make secondary text fully clear",
            "5. Easy reading / dyslexia mode" to "Increase letter spacing, line height, and weight",
            "6. Left-handed / one-handed mode" to "Move the floating (+) button to the left side",
            "7. Reduce motion (photosensitivity)" to "Disable swipes and animations to reduce discomfort",
            "8. Larger touch targets (52dp+)" to "Enlarge buttons, checkboxes, and spacing for accuracy",
            "9. Zen focus / ADHD mode" to "Hide secondary items and show only the top 3 urgent tasks",
            "10. Haptic feedback (vibration)" to "Confirm task completion and setting changes with a vibration",
            "11. Privacy mode for public view" to "Hide task titles on the Summary screen"
        )
    )
    AppLanguage.ES -> spanishSettingsTranslations(autoTranslate = false)
    AppLanguage.FR, AppLanguage.PT, AppLanguage.DE, AppLanguage.IT, AppLanguage.JA,
    AppLanguage.KO, AppLanguage.RU, AppLanguage.AR, AppLanguage.HI, AppLanguage.TR,
    AppLanguage.NL, AppLanguage.PL, AppLanguage.SV, AppLanguage.EL, AppLanguage.HE,
    AppLanguage.VI, AppLanguage.TH, AppLanguage.ID, AppLanguage.UK, AppLanguage.CA ->
        spanishSettingsTranslations(autoTranslate = true)
}

private fun spanishSettingsTranslations(autoTranslate: Boolean) = SettingsTranslations(
        testNotification = "Enviar notificación de prueba",
        environmentTitle = "Personalización de Entorno y Marcos",
        environmentSubtitle = "Ajusta la intensidad de los bordes, la forma de las tarjetas y la densidad visual para que tu entorno sea único",
        borderTitle = "Estilo e Intensidad de Bordes",
        borderLabels = mapOf(BorderStyleMode.NONE to "Nulo", BorderStyleMode.SUBTLE to "Suave", BorderStyleMode.MEDIUM to "Medio", BorderStyleMode.STRONG to "Fuerte"),
        borderDescriptions = BorderStyleMode.entries.associateWith { it.descriptionEs },
        cornerTitle = "Geometría de Tarjetas y Contenedores",
        cornerLabels = CornerStyleMode.entries.associateWith { it.labelEs },
        densityTitle = "Densidad Visual del Entorno",
        densityLabels = LayoutDensityMode.entries.associateWith { it.labelEs },
        accessibilityTitle = "Centro de Accesibilidad Visual, Cognitiva y Motora",
        accessibilitySubtitle = "100% Gratuito siempre • Herramientas inclusivas persistidas en DataStore",
        colorVisionTitle = "1–2. Modo para Daltónicos y Símbolos Geométricos",
        typographyTitle = "3. Escalado Tipográfico (5 Niveles hasta 145%)",
        accessibilityItems = listOf(
            "4. Contraste Máximo de Textos y Marcos" to "Fuerza texto secundario al 100% de nitidez",
            "5. Modo Lectura Fácil / Dislexia" to "Incrementa espaciado de letras, altura de línea y grosor",
            "6. Modo Zurdo / Una Sola Mano" to "Mueve el botón flotante (+) al lado izquierdo de la pantalla",
            "7. Reducción de Movimiento (Fotosensibilidad)" to "Desactiva barridos y animaciones para evitar fatiga vestibular",
            "8. Objetivos Táctiles Ampliados (52dp+)" to "Agranda botones, checkboxes y separación para precisión motora",
            "9. Modo Enfoque Zen / TDAH" to "Oculta elementos secundarios y muestra solo el Top 3 urgente",
            "10. Respuesta Háptica Táctil (Vibración)" to "Confirmación física al completar tareas y cambiar ajustes",
            "11. Modo Privacidad en Vista Pública" to "Enmascara los títulos de tus tareas en la pantalla de Resumen"
        ),
        autoTranslate = autoTranslate
    )

@Composable
private fun resolveSettingsCopy(text: String, autoTranslate: Boolean): String =
    if (autoTranslate) translatedUiString(text) else text
