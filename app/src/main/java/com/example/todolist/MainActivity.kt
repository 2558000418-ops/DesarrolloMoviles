package com.example.todolist

import android.net.Uri
import android.os.Bundle
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.todolist.data.TodoDatabaseHelper
import com.example.todolist.data.UserPreferencesRepository
import com.example.todolist.model.AppLanguage
import com.example.todolist.model.AppScreen
import com.example.todolist.model.BorderStyleMode
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.CornerStyleMode
import com.example.todolist.model.FontScaleMode
import com.example.todolist.model.LayoutDensityMode
import com.example.todolist.model.LightSensorThreshold
import com.example.todolist.model.ProStatus
import com.example.todolist.model.ProximitySensorAction
import com.example.todolist.model.ShakeSecondAction
import com.example.todolist.model.ShakeSensitivity
import com.example.todolist.model.TaskRecurrence
import com.example.todolist.model.TodoTask
import com.example.todolist.model.UserAccount
import com.example.todolist.model.UserPreferencesState
import com.example.todolist.ui.components.ProPaywallSheet
import com.example.todolist.ui.screens.AuthAndUserPickerScreen
import com.example.todolist.ui.screens.MainDashboardContainer
import com.example.todolist.ui.screens.TaskDetailView
import com.example.todolist.ui.theme.AvailableThemes
import com.example.todolist.ui.theme.ProvideDynamicAppTheme
import com.example.todolist.ui.components.LocalSelectedLanguage
import com.example.todolist.ui.components.ProvideSelectedLanguage
import com.example.todolist.ui.theme.TaskColorChoices
import com.example.todolist.ui.theme.applyAccessibilityToTheme
import com.example.todolist.ui.theme.resolveThemeIdForMode
import com.example.todolist.util.NotificationHelper
import com.example.todolist.util.VoiceAndShareHelper
import com.example.todolist.util.exportTasksToJsonString
import com.example.todolist.util.importTasksFromJsonString
import com.example.todolist.util.saveImageFromUriToInternalStorage
import com.example.todolist.util.stringsForLanguage
import com.example.todolist.widget.TodayWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private fun defaultDemoProfileName(languageCode: String): String =
    when (AppLanguage.fromCode(languageCode)) {
        AppLanguage.EN -> "Demo user"
        AppLanguage.FR -> "Utilisateur de démonstration"
        AppLanguage.PT -> "Usuário de demonstração"
        AppLanguage.DE -> "Demo-Benutzer"
        AppLanguage.IT -> "Utente demo"
        AppLanguage.JA -> "デモユーザー"
        AppLanguage.ZH_CN -> "演示用户"
        AppLanguage.ZH_TW -> "示範使用者"
        AppLanguage.KO -> "데모 사용자"
        AppLanguage.RU -> "Демонстрационный пользователь"
        AppLanguage.AR -> "مستخدم تجريبي"
        AppLanguage.HI -> "डेमो उपयोगकर्ता"
        AppLanguage.TR -> "Demo kullanıcısı"
        AppLanguage.NL -> "Demogebruiker"
        AppLanguage.PL -> "Użytkownik demonstracyjny"
        AppLanguage.SV -> "Dem användare"
        AppLanguage.EL -> "Δοκιμαστικός χρήστης"
        AppLanguage.HE -> "משתמש הדגמה"
        AppLanguage.VI -> "Người dùng mẫu"
        AppLanguage.TH -> "ผู้ใช้ตัวอย่าง"
        AppLanguage.ID -> "Pengguna demo"
        AppLanguage.UK -> "Демонстраційний користувач"
        AppLanguage.CA -> "Usuari de prova"
        AppLanguage.ES -> "Usuario de prueba"
    }

private fun sendWidgetRefresh(context: Context) {
    com.example.todolist.widget.WidgetUpdater.refreshAllWidgets(context)
}

private fun updateLauncherShortcuts(context: Context, strings: com.example.todolist.util.LocalizedStrings) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return
    fun shortcut(id: String, label: String, tab: Int) = ShortcutInfo.Builder(context, id)
        .setShortLabel(label.take(25))
        .setLongLabel(label)
        .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
        .setIntent(
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .putExtra(MainActivity.EXTRA_START_TAB, tab.toString())
        )
        .build()
    manager.dynamicShortcuts = listOf(
        shortcut("selected-language-today", strings.navSummary, 0),
        shortcut("selected-language-tasks", strings.navMyTasks, 1),
        ShortcutInfo.Builder(context, "selected-language-add")
            .setShortLabel(strings.addTaskShort.take(25))
            .setLongLabel(strings.addTaskShort)
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(
                Intent(context, MainActivity::class.java)
                    .setAction(Intent.ACTION_MAIN)
                    .putExtra(MainActivity.EXTRA_START_TAB, "0")
                    .putExtra(MainActivity.EXTRA_FOCUS_QUICK_ADD, true)
            )
            .build()
    )
}

class MainActivity : ComponentActivity() {
    private var incomingSharedText by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var requestedStartTab by androidx.compose.runtime.mutableStateOf<Int?>(null)
    private var requestedQuickAdd by androidx.compose.runtime.mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingSharedText = sharedTextFromIntent(intent)
        requestedStartTab = intent?.getStringExtra(EXTRA_START_TAB)?.toIntOrNull()?.takeIf { it in 0..3 }
        requestedQuickAdd = intent?.getBooleanExtra(EXTRA_FOCUS_QUICK_ADD, false) == true
        NotificationHelper.ensureChannelCreated(this)
        setContent {
            MaterialTheme {
                TodoAppRoot(
                    sharedTaskText = incomingSharedText,
                    startTabRequest = requestedStartTab,
                    onStartTabRequestConsumed = { requestedStartTab = null },
                    focusQuickAdd = requestedQuickAdd,
                    onQuickAddFocusConsumed = { requestedQuickAdd = false },
                    onSharedTaskConsumed = { incomingSharedText = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingSharedText = sharedTextFromIntent(intent)
        requestedStartTab = intent.getStringExtra(EXTRA_START_TAB)?.toIntOrNull()?.takeIf { it in 0..3 }
        requestedQuickAdd = intent.getBooleanExtra(EXTRA_FOCUS_QUICK_ADD, false)
    }

    override fun onResume() {
        super.onResume()
        com.example.todolist.widget.WidgetUpdater.refreshAllWidgets(this)
    }

    private fun sharedTextFromIntent(intent: Intent?): String? =
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()
                ?.take(2_000)?.takeIf(String::isNotBlank)
        } else null

    companion object {
        const val EXTRA_START_TAB = "com.example.todolist.EXTRA_START_TAB"
        const val EXTRA_FOCUS_QUICK_ADD = "com.example.todolist.EXTRA_FOCUS_QUICK_ADD"
    }
}

private data class InitialStartupState(
    val activeUser: UserAccount?,
    val initialScreen: AppScreen,
    val savedUsers: List<UserAccount>,
    val initialTasks: List<TodoTask>,
    val themeId: Int,
    val isDarkMode: Boolean,
    val languageCode: String
)

private fun resolveInitialStartupState(
    context: Context,
    dbHelper: TodoDatabaseHelper,
    preferencesRepository: UserPreferencesRepository
): InitialStartupState {
    val fastBoot = preferencesRepository.readFastBootSnapshot()
    val bootstrapPreferences = context.getSharedPreferences("local_profile_bootstrap", Context.MODE_PRIVATE)
    var existingUsers = dbHelper.getAllSavedUsers()
    if (!bootstrapPreferences.getBoolean("initial_profile_created", false)) {
        val hasInitialProfile = if (existingUsers.isEmpty()) {
            dbHelper.registerLocalDemoProfile(
                name = defaultDemoProfileName(fastBoot.languageCode),
                defaultThemeId = 0
            ) != null
        } else {
            true
        }
        if (hasInitialProfile) {
            bootstrapPreferences.edit().putBoolean("initial_profile_created", true).apply()
            existingUsers = dbHelper.getAllSavedUsers()
        }
    }

    val matchedSessionUser = if (fastBoot.loggedInUserId != UserPreferencesRepository.NO_USER_LOGGED_IN) {
        existingUsers.firstOrNull { it.id == fastBoot.loggedInUserId }
    } else {
        null
    }

    val autoSelectedUser = matchedSessionUser ?: if (!fastBoot.explicitLogout) {
        val unlockedUsers = existingUsers.filter { it.pinCode.isNullOrBlank() }
        unlockedUsers.firstOrNull { !it.email.endsWith("@todolist.local", ignoreCase = true) }
            ?: unlockedUsers.firstOrNull()
    } else {
        null
    }

    val effectiveThemeId = if (autoSelectedUser != null) {
        if (matchedSessionUser != null) fastBoot.themeId else autoSelectedUser.themeId
    } else {
        fastBoot.themeId
    }
    val palette = AvailableThemes.find { it.id == effectiveThemeId } ?: AvailableThemes[0]

    if (autoSelectedUser != null && matchedSessionUser == null) {
        preferencesRepository.cacheSessionImmediately(autoSelectedUser.id, palette.id)
    }

    val adjustedUser = autoSelectedUser?.copy(themeId = palette.id)
    val initialTasks = if (adjustedUser != null) {
        dbHelper.getTasksForUser(adjustedUser.id)
    } else {
        emptyList()
    }

    return InitialStartupState(
        activeUser = adjustedUser,
        initialScreen = if (adjustedUser != null) AppScreen.MAIN_DASHBOARD else AppScreen.LOGIN,
        savedUsers = existingUsers,
        initialTasks = initialTasks,
        themeId = palette.id,
        isDarkMode = palette.isDark,
        languageCode = fastBoot.languageCode
    )
}

@Composable
fun TodoAppRoot(
    sharedTaskText: String? = null,
    startTabRequest: Int? = null,
    onStartTabRequestConsumed: () -> Unit = {},
    focusQuickAdd: Boolean = false,
    onQuickAddFocusConsumed: () -> Unit = {},
    onSharedTaskConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val dbHelper = remember { TodoDatabaseHelper(context) }
    val preferencesRepository = remember { UserPreferencesRepository(context) }
    val startupState = remember {
        resolveInitialStartupState(context, dbHelper, preferencesRepository)
    }

    // Lectura desde Android DataStore
    val prefsState by preferencesRepository.preferencesFlow.collectAsState(
        initial = UserPreferencesState(
            isLoaded = true,
            loggedInUserId = startupState.activeUser?.id ?: UserPreferencesRepository.NO_USER_LOGGED_IN,
            themeId = startupState.themeId,
            isDarkMode = startupState.isDarkMode,
            languageCode = startupState.languageCode
        )
    )

    // ==================== ESTADO INSTANTÁNEO EN MEMORIA (0ms DELAY EN UI) ====================
    var instantThemeId by remember { mutableIntStateOf(startupState.themeId) }
    var instantDarkMode by remember { mutableStateOf(startupState.isDarkMode) }
    var instantNotifications by remember { mutableStateOf(true) }
    var instantLanguageCode by remember { mutableStateOf(startupState.languageCode) }
    var instantColorblindMode by remember { mutableStateOf(ColorblindMode.NONE) }
    var instantFontScale by remember { mutableStateOf(FontScaleMode.NORMAL) }
    var instantHighContrast by remember { mutableStateOf(false) }
    var instantDyslexia by remember { mutableStateOf(false) }
    var instantLeftHanded by remember { mutableStateOf(false) }
    var instantReduceMotion by remember { mutableStateOf(false) }
    var instantLargeTouch by remember { mutableStateOf(false) }
    var instantZenFocus by remember { mutableStateOf(false) }
    var instantBorderStyle by remember { mutableStateOf(BorderStyleMode.SUBTLE) }
    var instantCornerStyle by remember { mutableStateOf(CornerStyleMode.ROUNDED) }
    var instantLayoutDensity by remember { mutableStateOf(LayoutDensityMode.COMFORTABLE) }
    var instantHaptic by remember { mutableStateOf(true) }
    var instantPrivacyBlur by remember { mutableStateOf(false) }
    var instantStreakDays by remember { mutableIntStateOf(1) }
    var instantShakeSensorEnabled by remember { mutableStateOf(true) }
    var instantShakeSensitivity by remember { mutableStateOf(ShakeSensitivity.MEDIUM) }
    var instantShakeSecondAction by remember { mutableStateOf(ShakeSecondAction.FILL_QUICK_TASK) }
    var instantShakeQuickTemplateId by remember { mutableStateOf(UserPreferencesRepository.DEFAULT_SHAKE_QUICK_TEMPLATE_ID) }
    var instantShakeCustomQuickTaskTitle by remember { mutableStateOf("") }
    var instantShakeCustomQuickTaskCategory by remember { mutableStateOf("Personal") }
    var instantAutoLightThemeSensor by remember { mutableStateOf(false) }
    var instantLightSensorThreshold by remember { mutableStateOf(LightSensorThreshold.NORMAL) }
    var instantProximitySensorEnabled by remember { mutableStateOf(false) }
    var instantProximitySensorAction by remember { mutableStateOf(ProximitySensorAction.TOGGLE_PRIVACY_BLUR) }
    var globalPaywallFeature by remember { mutableStateOf<String?>(null) }

    val currentProStatus = remember { ProStatus() }

    // Sincroniza los estados instantáneos cuando DataStore carga o emite cambios externos
    LaunchedEffect(prefsState) {
        if (prefsState.isLoaded) {
            instantThemeId = prefsState.themeId
            instantDarkMode = prefsState.isDarkMode
            instantNotifications = prefsState.notificationsEnabled
            instantLanguageCode = prefsState.languageCode
            instantColorblindMode = prefsState.colorblindMode
            instantFontScale = prefsState.fontScaleMode
            instantHighContrast = prefsState.highContrastEnabled
            instantDyslexia = prefsState.dyslexiaFriendlyEnabled
            instantLeftHanded = prefsState.leftHandedMode
            instantReduceMotion = prefsState.reduceMotion
            instantLargeTouch = prefsState.largeTouchTargets
            instantZenFocus = prefsState.zenFocusMode
            instantBorderStyle = prefsState.borderStyleMode
            instantCornerStyle = prefsState.cornerStyleMode
            instantLayoutDensity = prefsState.layoutDensityMode
            instantHaptic = prefsState.hapticFeedbackEnabled
            instantPrivacyBlur = prefsState.privacyBlurMode
            instantStreakDays = prefsState.streakDays
            instantShakeSensorEnabled = prefsState.shakeSensorEnabled
            instantShakeSensitivity = prefsState.shakeSensitivity
            instantShakeSecondAction = prefsState.shakeSecondAction
            instantShakeQuickTemplateId = prefsState.shakeQuickTemplateId
            instantShakeCustomQuickTaskTitle = prefsState.shakeCustomQuickTaskTitle
            instantShakeCustomQuickTaskCategory = prefsState.shakeCustomQuickTaskCategory
            instantAutoLightThemeSensor = prefsState.autoLightThemeSensorEnabled
            instantLightSensorThreshold = prefsState.lightSensorThreshold
            instantProximitySensorEnabled = prefsState.proximitySensorEnabled
            instantProximitySensorAction = prefsState.proximitySensorAction
        }
    }

    var currentScreen by remember { mutableStateOf(startupState.initialScreen) }
    var currentUser by remember { mutableStateOf(startupState.activeUser) }
    var selectedTask by remember { mutableStateOf<TodoTask?>(null) }
    var lastDashboardTab by remember { mutableIntStateOf(startTabRequest?.coerceIn(0, 3) ?: 0) }
    LaunchedEffect(startTabRequest) {
        startTabRequest?.let {
            lastDashboardTab = it.coerceIn(0, 3)
            onStartTabRequestConsumed()
        }
    }
    var sessionRestoredOnce by remember { mutableStateOf(startupState.activeUser != null) }

    val activeTheme = remember(
        instantThemeId,
        instantColorblindMode,
        instantHighContrast,
        instantBorderStyle,
        instantCornerStyle,
        instantLayoutDensity
    ) {
        val base = AvailableThemes.find { it.id == instantThemeId } ?: AvailableThemes[0]
        applyAccessibilityToTheme(
            base = base,
            colorblindMode = instantColorblindMode,
            highContrast = instantHighContrast,
            borderStyleMode = instantBorderStyle,
            cornerStyleMode = instantCornerStyle,
            layoutDensityMode = instantLayoutDensity
        )
    }

    val localizedStrings = remember(instantLanguageCode) {
        stringsForLanguage(instantLanguageCode)
    }
    LaunchedEffect(instantLanguageCode) {
        updateLauncherShortcuts(context, localizedStrings)
        sendWidgetRefresh(context)
    }

    val savedUsers = remember {
        mutableStateListOf<UserAccount>().apply { addAll(startupState.savedUsers) }
    }
    val userTasks = remember {
        mutableStateListOf<TodoTask>().apply { addAll(startupState.initialTasks) }
    }

    // Si se auto-seleccionó una cuenta existente en el arranque directo, persiste la sesión en DataStore en segundo plano
    LaunchedEffect(startupState.activeUser?.id) {
        val initialUser = startupState.activeUser
        if (initialUser != null) {
            withContext(Dispatchers.IO) {
                preferencesRepository.saveUserSession(initialUser.id, initialUser.themeId)
                val pulledChanges = com.example.todolist.data.remote.TaskSyncClient
                    .tryAutoSyncInBackground(context, dbHelper, initialUser.id)
                if (pulledChanges) {
                    val afterSync = dbHelper.getTasksForUser(initialUser.id)
                    withContext(Dispatchers.Main) {
                        if (currentUser?.id == initialUser.id) {
                            userTasks.clear()
                            userTasks.addAll(afterSync)
                            sendWidgetRefresh(context)
                        }
                    }
                }
            }
        }
    }

    fun refreshUsers() {
        savedUsers.clear()
        savedUsers.addAll(dbHelper.getAllSavedUsers())
    }

    fun refreshCurrentUserTasks(triggerAutoSync: Boolean = true) {
        currentUser?.let { user ->
            val fresh = dbHelper.getTasksForUser(user.id)
            userTasks.clear()
            userTasks.addAll(fresh)
            sendWidgetRefresh(context)
            if (triggerAutoSync) {
                coroutineScope.launch(Dispatchers.IO) {
                    val pulledChanges = com.example.todolist.data.remote.TaskSyncClient
                        .tryAutoSyncInBackground(context, dbHelper, user.id)
                    if (pulledChanges) {
                        val afterSync = dbHelper.getTasksForUser(user.id)
                        withContext(Dispatchers.Main) {
                            userTasks.clear()
                            userTasks.addAll(afterSync)
                            sendWidgetRefresh(context)
                        }
                    }
                }
            }
        }
    }

    // Si otro celular envía un paquete TODOLIST_BACKUP por Quick Share / WhatsApp a ToDoList, lo importa en 1 paso
    LaunchedEffect(sharedTaskText, currentUser?.id) {
        val active = currentUser
        val incoming = sharedTaskText?.trim()
        if (active != null && !incoming.isNullOrBlank() && incoming.startsWith("TODOLIST_BACKUP")) {
            val count = withContext(Dispatchers.IO) {
                dbHelper.importTasksFromBackupString(active.id, incoming)
            }
            onSharedTaskConsumed()
            if (count > 0) {
                refreshCurrentUserTasks()
                Toast.makeText(
                    context,
                    "📥 ¡Se recibieron e importaron $count tareas en tu perfil!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Selector de fotos de perfil desde la galería del dispositivo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val active = currentUser
        if (uri != null && active != null) {
            val savedPath = saveImageFromUriToInternalStorage(context, uri, active.id)
            if (savedPath != null) {
                dbHelper.updateUserProfileImage(active.id, savedPath)
                currentUser = active.copy(profileImagePath = savedPath)
                refreshUsers()
            }
        }
    }

    // Restaurar sesión desde DataStore únicamente si no fue resuelta síncronamente en el primer frame
    LaunchedEffect(prefsState.isLoaded, prefsState.loggedInUserId) {
        if (prefsState.isLoaded && !sessionRestoredOnce) {
            sessionRestoredOnce = true
            if (prefsState.loggedInUserId != UserPreferencesRepository.NO_USER_LOGGED_IN) {
                val restoredUser = withContext(Dispatchers.IO) {
                    dbHelper.getUserById(prefsState.loggedInUserId)
                }
                if (restoredUser != null) {
                    val initialTasks = withContext(Dispatchers.IO) {
                        dbHelper.getTasksForUser(restoredUser.id)
                    }
                    preferencesRepository.cacheSessionImmediately(restoredUser.id, prefsState.themeId)
                    instantThemeId = prefsState.themeId
                    instantDarkMode = prefsState.isDarkMode
                    currentUser = restoredUser.copy(themeId = prefsState.themeId)
                    userTasks.clear()
                    userTasks.addAll(initialTasks)
                    currentScreen = AppScreen.MAIN_DASHBOARD
                }
            }
        }
    }

    val baseDensity = LocalDensity.current
    val customDensity = remember(baseDensity, instantFontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * instantFontScale.scale
        )
    }

    val layoutDirection = if (localizedStrings.language.isRtl) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    ProvideSelectedLanguage(languageCode = instantLanguageCode) {
        CompositionLocalProvider(
            LocalDensity provides customDensity,
            LocalLayoutDirection provides layoutDirection
        ) {
            ProvideDynamicAppTheme(theme = activeTheme) {
            Surface(modifier = Modifier.fillMaxSize(), color = activeTheme.bgColor) {
                when (currentScreen) {
                    AppScreen.LOGIN -> {
                        val syncStore = remember { com.example.todolist.data.remote.SecureSyncStore(context) }
                        var configuredServerUrl by remember {
                            mutableStateOf(syncStore.getDefaultServerUrl())
                        }
                        AuthAndUserPickerScreen(
                            theme = activeTheme,
                            savedUsers = savedUsers,
                            initialServerUrl = configuredServerUrl,
                            onServerUrlChanged = { newUrl ->
                                configuredServerUrl = newUrl
                                syncStore.setDefaultServerUrl(newUrl)
                            },
                            onTestServerConnection = { urlToTest ->
                                val res = com.example.todolist.data.remote.TaskSyncClient.checkHealth(urlToTest)
                                if (res.success) {
                                    syncStore.setDefaultServerUrl(urlToTest)
                                }
                                res.success to res.message
                            },
                            onSelectSavedUser = { user ->
                                val pal = AvailableThemes.find { it.id == user.themeId } ?: AvailableThemes[0]
                                preferencesRepository.cacheSessionImmediately(user.id, pal.id)
                                instantThemeId = pal.id
                                instantDarkMode = pal.isDark
                                currentUser = user
                                refreshCurrentUserTasks()
                                currentScreen = AppScreen.MAIN_DASHBOARD
                                coroutineScope.launch(Dispatchers.IO) {
                                    preferencesRepository.saveUserSession(user.id, user.themeId)
                                }
                            },
                            onDeleteSavedUser = { user ->
                                val shouldClearSession = prefsState.loggedInUserId == user.id
                                if (shouldClearSession) {
                                    preferencesRepository.clearSessionImmediately()
                                }
                                coroutineScope.launch(Dispatchers.IO) {
                                    val taskIds = dbHelper.getTasksForUser(user.id).map { it.id }
                                    withContext(Dispatchers.Main) {
                                        taskIds.forEach { taskId ->
                                            NotificationHelper.cancelTaskReminder(context, taskId)
                                        }
                                    }
                                    dbHelper.deleteUserAccount(user.id)
                                    if (shouldClearSession) {
                                        preferencesRepository.clearUserSession()
                                    }
                                    val usersAfterDelete = dbHelper.getAllSavedUsers()
                                    withContext(Dispatchers.Main) {
                                        savedUsers.clear()
                                        savedUsers.addAll(usersAfterDelete)
                                    }
                                }
                            },
                            onLoginAttempt = { email, password ->
                                val activeServerUrl = configuredServerUrl.trim()
                                val logged = withContext(Dispatchers.IO) {
                                    var localUser = dbHelper.loginUser(email, password)
                                    if (activeServerUrl.isNotBlank() &&
                                        com.example.todolist.data.remote.SecureSyncStore.isValidServerUrl(activeServerUrl)
                                    ) {
                                        // Si el usuario aún no existe localmente pero está iniciando sesión contra el servidor HTTP
                                        if (localUser == null) {
                                            localUser = dbHelper.getAllSavedUsers().firstOrNull {
                                                it.email.equals(email.trim(), ignoreCase = true)
                                            } ?: dbHelper.registerUser(
                                                email.substringBefore("@").ifBlank { "Usuario" },
                                                email,
                                                password,
                                                instantThemeId
                                            )
                                        }
                                        if (localUser != null) {
                                            val authRes = com.example.todolist.data.remote.TaskSyncClient.authenticateRemote(
                                                context = context,
                                                userId = localUser.id,
                                                serverUrl = activeServerUrl,
                                                isRegister = false,
                                                name = localUser.name,
                                                email = email,
                                                password = password
                                            )
                                            if (authRes.success) {
                                                com.example.todolist.data.remote.TaskSyncClient.syncUserTasks(
                                                    context = context,
                                                    dbHelper = dbHelper,
                                                    userId = localUser.id
                                                )
                                            }
                                        }
                                    }
                                    localUser
                                }
                                if (logged != null) {
                                    val pal = AvailableThemes.find { it.id == logged.themeId } ?: AvailableThemes[0]
                                    preferencesRepository.cacheSessionImmediately(logged.id, pal.id)
                                    instantThemeId = pal.id
                                    instantDarkMode = pal.isDark
                                    refreshUsers()
                                    currentUser = logged
                                    refreshCurrentUserTasks()
                                    currentScreen = AppScreen.MAIN_DASHBOARD
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.saveUserSession(logged.id, logged.themeId)
                                    }
                                    true
                                } else {
                                    false
                                }
                            },
                            onRegisterAttempt = { name, email, password ->
                                val selectedThemeId = instantThemeId
                                val activeServerUrl = configuredServerUrl.trim()
                                val registered = withContext(Dispatchers.IO) {
                                    val created = dbHelper.registerUser(
                                        name,
                                        email,
                                        password,
                                        selectedThemeId
                                    ) ?: dbHelper.loginUser(email, password)
                                    if (created != null &&
                                        activeServerUrl.isNotBlank() &&
                                        com.example.todolist.data.remote.SecureSyncStore.isValidServerUrl(activeServerUrl)
                                    ) {
                                        val authRes = com.example.todolist.data.remote.TaskSyncClient.authenticateRemote(
                                            context = context,
                                            userId = created.id,
                                            serverUrl = activeServerUrl,
                                            isRegister = true,
                                            name = created.name,
                                            email = email,
                                            password = password
                                        )
                                        if (authRes.success) {
                                            com.example.todolist.data.remote.TaskSyncClient.syncUserTasks(
                                                context = context,
                                                dbHelper = dbHelper,
                                                userId = created.id
                                            )
                                        }
                                    }
                                    created
                                }
                                if (registered != null) {
                                    preferencesRepository.cacheSessionImmediately(registered.id, registered.themeId)
                                    refreshUsers()
                                    currentUser = registered
                                    refreshCurrentUserTasks()
                                    currentScreen = AppScreen.MAIN_DASHBOARD
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.saveUserSession(
                                            registered.id,
                                            registered.themeId
                                        )
                                    }
                                    true
                                } else {
                                    false
                                }
                            },
                            onGoogleSignIn = { googleEmail, displayName ->
                                val selectedThemeId = instantThemeId
                                val activeServerUrl = configuredServerUrl.trim()
                                val googleAccount = withContext(Dispatchers.IO) {
                                    val acc = dbHelper.loginOrRegisterGoogleUser(
                                        googleEmail = googleEmail,
                                        suggestedName = displayName,
                                        defaultThemeId = selectedThemeId
                                    )
                                    if (acc != null &&
                                        activeServerUrl.isNotBlank() &&
                                        com.example.todolist.data.remote.SecureSyncStore.isValidServerUrl(activeServerUrl)
                                    ) {
                                        val authRes = com.example.todolist.data.remote.TaskSyncClient.authenticateGoogleRemote(
                                            context = context,
                                            userId = acc.id,
                                            serverUrl = activeServerUrl,
                                            name = acc.name,
                                            googleEmail = acc.email
                                        )
                                        if (authRes.success) {
                                            com.example.todolist.data.remote.TaskSyncClient.syncUserTasks(
                                                context = context,
                                                dbHelper = dbHelper,
                                                userId = acc.id
                                            )
                                        }
                                    }
                                    acc
                                }
                                if (googleAccount != null) {
                                    val pal = AvailableThemes.find { it.id == googleAccount.themeId } ?: AvailableThemes[0]
                                    preferencesRepository.cacheSessionImmediately(googleAccount.id, pal.id)
                                    instantThemeId = pal.id
                                    instantDarkMode = pal.isDark
                                    refreshUsers()
                                    currentUser = googleAccount
                                    com.example.todolist.data.remote.SecureSyncStore(context)
                                        .setLinkedGoogleEmail(googleAccount.id, googleAccount.email)
                                    refreshCurrentUserTasks()
                                    currentScreen = AppScreen.MAIN_DASHBOARD
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.saveUserSession(
                                            googleAccount.id,
                                            googleAccount.themeId
                                        )
                                    }
                                    Toast.makeText(
                                        context,
                                        "✓ Sesión iniciada con Google (${googleAccount.email})",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    true
                                } else {
                                    false
                                }
                            }
                        )
                    }

                    AppScreen.MAIN_DASHBOARD -> {
                        val activeUser = currentUser
                        if (activeUser != null) {
                            MainDashboardContainer(
                                theme = activeTheme,
                                user = activeUser,
                                tasks = userTasks,
                                strings = localizedStrings,
                                isDarkMode = instantDarkMode,
                                notificationsEnabled = instantNotifications,
                                selectedLanguageCode = instantLanguageCode,
                                colorblindMode = instantColorblindMode,
                                fontScaleMode = instantFontScale,
                                highContrastEnabled = instantHighContrast,
                                dyslexiaFriendlyEnabled = instantDyslexia,
                                leftHandedMode = instantLeftHanded,
                                reduceMotion = instantReduceMotion,
                                largeTouchTargets = instantLargeTouch,
                                zenFocusMode = instantZenFocus,
                                borderStyleMode = instantBorderStyle,
                                cornerStyleMode = instantCornerStyle,
                                layoutDensityMode = instantLayoutDensity,
                                hapticFeedbackEnabled = instantHaptic,
                                privacyBlurMode = instantPrivacyBlur,
                                streakDays = instantStreakDays,
                                shakeSensorEnabled = instantShakeSensorEnabled,
                                shakeSensitivity = instantShakeSensitivity,
                                shakeSecondAction = instantShakeSecondAction,
                                shakeQuickTemplateId = instantShakeQuickTemplateId,
                                shakeCustomQuickTaskTitle = instantShakeCustomQuickTaskTitle,
                                shakeCustomQuickTaskCategory = instantShakeCustomQuickTaskCategory,
                                autoLightThemeSensorEnabled = instantAutoLightThemeSensor,
                                lightSensorThreshold = instantLightSensorThreshold,
                                proximitySensorEnabled = instantProximitySensorEnabled,
                                proximitySensorAction = instantProximitySensorAction,
                                proStatus = currentProStatus,
                                sharedTaskText = sharedTaskText,
                                onSharedTaskConsumed = onSharedTaskConsumed,
                                focusQuickAdd = focusQuickAdd,
                                onQuickAddFocusConsumed = onQuickAddFocusConsumed,
                                onLinkWithGoogle = { googleEmail, displayName ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val linkedUser = dbHelper.linkExistingUserWithGoogle(
                                            userId = activeUser.id,
                                            googleEmail = googleEmail,
                                            suggestedName = displayName
                                        )
                                        if (linkedUser != null) {
                                            com.example.todolist.data.remote.SecureSyncStore(context)
                                                .setLinkedGoogleEmail(linkedUser.id, linkedUser.email)
                                            preferencesRepository.saveUserSession(linkedUser.id, linkedUser.themeId)
                                            val allUsers = dbHelper.getAllSavedUsers()
                                            withContext(Dispatchers.Main) {
                                                currentUser = linkedUser
                                                savedUsers.clear()
                                                savedUsers.addAll(allUsers)
                                                refreshCurrentUserTasks()
                                                Toast.makeText(
                                                    context,
                                                    "✓ Perfil vinculado con Google (${linkedUser.email})",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onUpdateUserPin = { newPin ->
                                    currentUser = activeUser.copy(
                                        pinCode = if (newPin.isNullOrBlank()) null else activeUser.pinCode ?: "configured"
                                    )
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateUserPinCode(activeUser.id, newPin)
                                        val updatedUser = dbHelper.getUserById(activeUser.id)
                                        val updatedUsers = dbHelper.getAllSavedUsers()
                                        withContext(Dispatchers.Main) {
                                            if (currentUser?.id == activeUser.id) currentUser = updatedUser
                                            savedUsers.clear()
                                            savedUsers.addAll(updatedUsers)
                                        }
                                    }
                                },
                                onExportJsonUri = { uri ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        runCatching {
                                            val json = exportTasksToJsonString(userTasks)
                                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                                out.write(json.toByteArray(Charsets.UTF_8))
                                            }
                                        }.onSuccess {
                                            launch(Dispatchers.Main) {
                                                Toast.makeText(
                                                    context,
                                                    "💾 Archivo .JSON guardado correctamente",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onImportJsonUri = { uri ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val imported = runCatching {
                                            val rawJson = context.contentResolver
                                                .openInputStream(uri)
                                                ?.bufferedReader(Charsets.UTF_8)
                                                ?.use { it.readText() } ?: ""
                                            importTasksFromJsonString(dbHelper, activeUser.id, rawJson)
                                        }.getOrDefault(0)
                                        launch(Dispatchers.Main) {
                                            if (imported > 0) {
                                                refreshCurrentUserTasks()
                                                Toast.makeText(
                                                    context,
                                                    "📂 ¡Se importaron $imported tareas desde el archivo .JSON!",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "No se encontraron tareas válidas en el archivo .JSON",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onQuickCreateSmartTask = { parsed ->
                                    dbHelper.insertTask(
                                        userId = activeUser.id,
                                        title = parsed.cleanTitle,
                                        description = "Creada con Entrada Inteligente NLP",
                                        category = parsed.category,
                                        time = parsed.time,
                                        dayIndex = 1,
                                        dueDate = parsed.dueDate,
                                        colorHex = TaskColorChoices.first().hex,
                                        priority = parsed.priority,
                                        recurrence = TaskRecurrence.NONE.code,
                                        subtasksJson = "",
                                        isPinned = false,
                                        reminderEnabled = false,
                                        assignee = parsed.assignee
                                    )
                                    refreshCurrentUserTasks()
                                    Toast.makeText(
                                        context,
                                        "✨ Creada: ${parsed.cleanTitle} (${parsed.category} • ${parsed.dueDate})",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onScheduleTaskToday = { task ->
                                    val todayIso = LocalDate.now().toString()
                                    val index = userTasks.indexOfFirst { it.id == task.id }
                                    if (index >= 0) userTasks[index] = userTasks[index].copy(dueDate = todayIso)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskSchedule(task.id, todayIso, task.time)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onMoveTaskKanban = { task, newStage ->
                                    val isDone = newStage == 2
                                    val completedIso = if (isDone) LocalDate.now().toString() else null
                                    val idx = userTasks.indexOfFirst { it.id == task.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(
                                            kanbanStatus = newStage,
                                            isCompleted = isDone,
                                            completedDate = completedIso
                                        )
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskKanbanStatus(task.id, newStage)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                initialTab = lastDashboardTab,
                                onTabChanged = { lastDashboardTab = it },
                                onPickProfilePhoto = {
                                    photoPickerLauncher.launch("image/*")
                                },
                                onRemoveProfilePhoto = {
                                    currentUser = activeUser.copy(profileImagePath = null)
                                    dbHelper.updateUserProfileImage(activeUser.id, null)
                                    refreshUsers()
                                },
                                onToggleDarkMode = { isDark ->
                                    // Actualización instantánea en 0ms
                                    val newThemeId = resolveThemeIdForMode(instantThemeId, isDark)
                                    instantDarkMode = isDark
                                    instantThemeId = newThemeId
                                    currentUser = activeUser.copy(themeId = newThemeId)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateUserTheme(activeUser.id, newThemeId)
                                        preferencesRepository.setDarkMode(isDark)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onSelectTheme = { newThemeId ->
                                    // Actualización instantánea en 0ms
                                    val pal = AvailableThemes.find { it.id == newThemeId } ?: AvailableThemes[0]
                                    instantThemeId = pal.id
                                    instantDarkMode = pal.isDark
                                    currentUser = activeUser.copy(themeId = pal.id)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateUserTheme(activeUser.id, pal.id)
                                        preferencesRepository.setThemePalette(pal.id)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onToggleNotifications = { enabled ->
                                    instantNotifications = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setNotificationsEnabled(enabled)
                                    }
                                },
                                onSelectLanguage = { langCode ->
                                    instantLanguageCode = langCode
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setLanguage(langCode)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onSelectColorblindMode = { mode ->
                                    instantColorblindMode = mode
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setColorblindMode(mode)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onSelectFontScaleMode = { scaleMode ->
                                    instantFontScale = scaleMode
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setFontScaleMode(scaleMode)
                                    }
                                },
                                onToggleHighContrast = { enabled ->
                                    instantHighContrast = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setHighContrastEnabled(enabled)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onToggleDyslexiaFriendly = { enabled ->
                                    instantDyslexia = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setDyslexiaFriendlyEnabled(enabled)
                                    }
                                },
                                onToggleLeftHandedMode = { enabled ->
                                    instantLeftHanded = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setLeftHandedMode(enabled)
                                    }
                                },
                                onToggleReduceMotion = { enabled ->
                                    instantReduceMotion = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setReduceMotion(enabled)
                                    }
                                },
                                onToggleLargeTouchTargets = { enabled ->
                                    instantLargeTouch = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setLargeTouchTargets(enabled)
                                    }
                                },
                                onToggleZenFocusMode = { enabled ->
                                    instantZenFocus = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setZenFocusMode(enabled)
                                    }
                                },
                                onSelectBorderStyleMode = { mode ->
                                    instantBorderStyle = mode
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setBorderStyleMode(mode)
                                    }
                                },
                                onSelectCornerStyleMode = { mode ->
                                    instantCornerStyle = mode
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setCornerStyleMode(mode)
                                    }
                                },
                                onSelectLayoutDensityMode = { mode ->
                                    instantLayoutDensity = mode
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setLayoutDensityMode(mode)
                                    }
                                },
                                onToggleHapticFeedback = { enabled ->
                                    instantHaptic = enabled
                                    VoiceAndShareHelper.triggerHapticFeedback(context, enabled)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setHapticFeedbackEnabled(enabled)
                                    }
                                },
                                onTogglePrivacyBlur = { enabled ->
                                    instantPrivacyBlur = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setPrivacyBlurMode(enabled)
                                    }
                                },
                                onToggleShakeSensor = { enabled ->
                                    instantShakeSensorEnabled = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setShakeSensorEnabled(enabled)
                                    }
                                },
                                onSelectShakeSensitivity = { sensitivity ->
                                    instantShakeSensitivity = sensitivity
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setShakeSensitivity(sensitivity)
                                    }
                                },
                                onSelectShakeSecondAction = { action ->
                                    instantShakeSecondAction = action
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setShakeSecondAction(action)
                                    }
                                },
                                onSelectShakeQuickTemplate = { templateId ->
                                    instantShakeQuickTemplateId = templateId
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setShakeQuickTemplateId(templateId)
                                    }
                                },
                                onUpdateShakeCustomQuickTask = { title, category ->
                                    instantShakeCustomQuickTaskTitle = title
                                    instantShakeCustomQuickTaskCategory = category
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setShakeCustomQuickTask(title, category)
                                    }
                                },
                                onToggleAutoLightThemeSensor = { enabled ->
                                    instantAutoLightThemeSensor = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setAutoLightThemeSensorEnabled(enabled)
                                    }
                                },
                                onSelectLightSensorThreshold = { threshold ->
                                    instantLightSensorThreshold = threshold
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setLightSensorThreshold(threshold)
                                    }
                                },
                                onToggleProximitySensor = { enabled ->
                                    instantProximitySensorEnabled = enabled
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setProximitySensorEnabled(enabled)
                                    }
                                },
                                onSelectProximitySensorAction = { action ->
                                    instantProximitySensorAction = action
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.setProximitySensorAction(action)
                                    }
                                },
                                onRescheduleOverdueTasks = {
                                    val moved = dbHelper.rescheduleOverdueTasksToToday(activeUser.id)
                                    if (moved > 0) refreshCurrentUserTasks()
                                    moved
                                },
                                onImportBackupTasks = { rawBackup ->
                                    val count = dbHelper.importTasksFromBackupString(
                                        activeUser.id,
                                        rawBackup
                                    )
                                    if (count > 0) refreshCurrentUserTasks()
                                    count
                                },
                                onTasksSynced = {
                                    refreshCurrentUserTasks()
                                },
                                onResetDefaultPreferences = {
                                    // Restauración instantánea en 0ms
                                    instantThemeId = UserPreferencesRepository.DEFAULT_THEME_ID
                                    instantDarkMode = UserPreferencesRepository.DEFAULT_DARK_MODE
                                    instantNotifications = UserPreferencesRepository.DEFAULT_NOTIFICATIONS
                                    instantLanguageCode = UserPreferencesRepository.DEFAULT_LANGUAGE
                                    instantColorblindMode = ColorblindMode.NONE
                                    instantFontScale = FontScaleMode.NORMAL
                                    instantHighContrast = false
                                    instantDyslexia = false
                                    instantLeftHanded = false
                                    instantReduceMotion = false
                                    instantLargeTouch = false
                                    instantZenFocus = false
                                    instantBorderStyle = BorderStyleMode.SUBTLE
                                    instantCornerStyle = CornerStyleMode.ROUNDED
                                    instantLayoutDensity = LayoutDensityMode.COMFORTABLE
                                    instantShakeSensorEnabled = UserPreferencesRepository.DEFAULT_SHAKE_SENSOR_ENABLED
                                    instantShakeSensitivity = ShakeSensitivity.MEDIUM
                                    instantShakeSecondAction = ShakeSecondAction.FILL_QUICK_TASK
                                    instantShakeQuickTemplateId = UserPreferencesRepository.DEFAULT_SHAKE_QUICK_TEMPLATE_ID
                                    instantShakeCustomQuickTaskTitle = UserPreferencesRepository.DEFAULT_SHAKE_CUSTOM_TITLE
                                    instantShakeCustomQuickTaskCategory = UserPreferencesRepository.DEFAULT_SHAKE_CUSTOM_CATEGORY
                                    instantAutoLightThemeSensor = UserPreferencesRepository.DEFAULT_AUTO_LIGHT_THEME_SENSOR_ENABLED
                                    instantLightSensorThreshold = LightSensorThreshold.NORMAL
                                    instantProximitySensorEnabled = UserPreferencesRepository.DEFAULT_PROXIMITY_SENSOR_ENABLED
                                    instantProximitySensorAction = ProximitySensorAction.TOGGLE_PRIVACY_BLUR
                                    currentUser = activeUser.copy(
                                        themeId = UserPreferencesRepository.DEFAULT_THEME_ID
                                    )
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateUserTheme(
                                            activeUser.id,
                                            UserPreferencesRepository.DEFAULT_THEME_ID
                                        )
                                        preferencesRepository.resetToDefaultPreferences()
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onToggleTask = { task ->
                                    // Actualización optimista inmediata en lista + Respuesta Háptica + Racha
                                    val becomingCompleted = !task.isCompleted
                                    val todayStr = LocalDate.now().toString()
                                    VoiceAndShareHelper.triggerHapticFeedback(context, instantHaptic)
                                    val idx = userTasks.indexOfFirst { it.id == task.id }
                                    if (idx != -1) {
                                        userTasks[idx] = task.copy(
                                            isCompleted = becomingCompleted,
                                            kanbanStatus = if (becomingCompleted) 2 else 0,
                                            completedDate = if (becomingCompleted) todayStr else null
                                        )
                                    }
                                    if (becomingCompleted) {
                                        NotificationHelper.cancelTaskReminder(context, task.id)
                                        instantStreakDays += 1
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        if (becomingCompleted) {
                                            preferencesRepository.incrementStreakDays()
                                        }
                                        val nextDate = dbHelper.updateTaskCompletionWithRecurrence(
                                            task,
                                            becomingCompleted
                                        )
                                        if (nextDate != null) {
                                            val fresh = dbHelper.getTasksForUser(activeUser.id)
                                            withContext(Dispatchers.Main) {
                                                userTasks.clear()
                                                userTasks.addAll(fresh)
                                                sendWidgetRefresh(context)
                                                Toast.makeText(
                                                    context,
                                                    "🔄 Tarea recurrente: siguiente ocurrencia creada para $nextDate",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        } else {
                                            withContext(Dispatchers.Main) {
                                                sendWidgetRefresh(context)
                                            }
                                        }
                                    }
                                },
                                onDeleteTask = { taskId ->
                                    NotificationHelper.cancelTaskReminder(context, taskId)
                                    val idx = userTasks.indexOfFirst { it.id == taskId }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(isDeleted = true)
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.softDeleteTask(taskId)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onTogglePin = { task ->
                                    val newPinnedState = !task.isPinned
                                    val idx = userTasks.indexOfFirst { it.id == task.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(isPinned = newPinnedState)
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskPin(task.id, newPinnedState)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onMoveTaskUp = { task ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.moveTaskOrder(activeUser.id, task.id, moveUp = true)
                                        val fresh = dbHelper.getTasksForUser(activeUser.id)
                                        withContext(Dispatchers.Main) {
                                            userTasks.clear()
                                            userTasks.addAll(fresh)
                                            sendWidgetRefresh(context)
                                        }
                                    }
                                },
                                onMoveTaskDown = { task ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.moveTaskOrder(activeUser.id, task.id, moveUp = false)
                                        val fresh = dbHelper.getTasksForUser(activeUser.id)
                                        withContext(Dispatchers.Main) {
                                            userTasks.clear()
                                            userTasks.addAll(fresh)
                                            sendWidgetRefresh(context)
                                        }
                                    }
                                },
                                onRestoreTask = { taskId ->
                                    val idx = userTasks.indexOfFirst { it.id == taskId }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(isDeleted = false)
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.restoreTaskFromTrash(taskId)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onDeletePermanently = { taskId ->
                                    NotificationHelper.cancelTaskReminder(context, taskId)
                                    userTasks.removeAll { it.id == taskId }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.deleteTaskPermanently(taskId)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onEmptyTrash = {
                                    userTasks.filter { it.isDeleted }.forEach { task ->
                                        NotificationHelper.cancelTaskReminder(context, task.id)
                                    }
                                    userTasks.removeAll { it.isDeleted }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.emptyTrashForUser(activeUser.id)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onAddTask = { title, desc, category, time, dueDate, colorHex, priority, recurrence, subtasksJson, isPinned, reminderEnabled, attachmentImagePath ->
                                    dbHelper.insertTask(
                                        userId = activeUser.id,
                                        title = title,
                                        description = desc,
                                        category = category,
                                        time = time,
                                        dayIndex = 1,
                                        dueDate = dueDate,
                                        colorHex = colorHex,
                                        priority = priority,
                                        recurrence = recurrence,
                                        subtasksJson = subtasksJson,
                                        isPinned = isPinned,
                                        reminderEnabled = reminderEnabled,
                                        attachmentImagePath = attachmentImagePath
                                    )
                                    refreshCurrentUserTasks()
                                    if (reminderEnabled && instantNotifications) {
                                        userTasks.maxByOrNull { it.id }?.let { newest ->
                                            NotificationHelper.scheduleTaskReminder(context, newest)
                                        }
                                    }
                                },
                                onChangeTaskColor = { taskId, hex ->
                                    // Cambio de color instantáneo en 0ms en memoria + guardado en segundo plano
                                    val idx = userTasks.indexOfFirst { it.id == taskId }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(colorHex = hex)
                                    }
                                    if (selectedTask?.id == taskId) {
                                        selectedTask = selectedTask?.copy(colorHex = hex)
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskColor(taskId, hex)
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onAssignDateToTask = { task, targetDate ->
                                    val newIso = targetDate.toString()
                                    val idx = userTasks.indexOfFirst { it.id == task.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(dueDate = newIso)
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskSchedule(
                                            task.id,
                                            newIso,
                                            task.time
                                        )
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                },
                                onOpenDetail = { task ->
                                    selectedTask = task
                                    currentScreen = AppScreen.TASK_DETAIL
                                },
                                onSwitchUserOrLogout = {
                                    preferencesRepository.clearSessionImmediately()
                                    lastDashboardTab = 0
                                    currentUser = null
                                    userTasks.clear()
                                    refreshUsers()
                                    currentScreen = AppScreen.LOGIN
                                    coroutineScope.launch(Dispatchers.IO) {
                                        preferencesRepository.clearUserSession()
                                        withContext(Dispatchers.Main) { sendWidgetRefresh(context) }
                                    }
                                }
                            )
                        }
                    }

                    AppScreen.TASK_DETAIL -> {
                        val activeUser = currentUser
                        val currentTask = userTasks.find { it.id == selectedTask?.id } ?: selectedTask
                        if (currentTask != null) {
                            TaskDetailView(
                                theme = activeTheme,
                                task = currentTask,
                                allUserTasks = userTasks,
                                hasProAccess = currentProStatus.hasProAccess,
                                languageCode = instantLanguageCode,
                                colorblindMode = instantColorblindMode,
                                notificationsEnabled = instantNotifications,
                                onRequestProPaywall = { globalPaywallFeature = it },
                                onBack = { currentScreen = AppScreen.MAIN_DASHBOARD },
                                onToggleComplete = {
                                    val nextDate = dbHelper.updateTaskCompletionWithRecurrence(
                                        currentTask,
                                        !currentTask.isCompleted
                                    )
                                    refreshCurrentUserTasks()
                                    selectedTask = userTasks.find { it.id == currentTask.id }
                                    if (nextDate != null) {
                                        Toast.makeText(
                                            context,
                                            "🔄 Tarea recurrente: siguiente ocurrencia creada para $nextDate",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                onDelete = {
                                    NotificationHelper.cancelTaskReminder(context, currentTask.id)
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(isDeleted = true)
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.softDeleteTask(currentTask.id)
                                    }
                                    currentScreen = AppScreen.MAIN_DASHBOARD
                                },
                                onChangeColor = { hex ->
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(colorHex = hex)
                                    }
                                    selectedTask = currentTask.copy(colorHex = hex)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskColor(currentTask.id, hex)
                                    }
                                },
                                onUpdateSchedule = { date, time ->
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(dueDate = date, time = time)
                                    }
                                    selectedTask = currentTask.copy(dueDate = date, time = time)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskSchedule(currentTask.id, date, time)
                                    }
                                },
                                onUpdateSubtasksLive = { subtasksJson, autoCompleteFlag ->
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        val updated = userTasks[idx].copy(
                                            subtasksJson = subtasksJson,
                                            isCompleted = autoCompleteFlag ?: userTasks[idx].isCompleted
                                        )
                                        userTasks[idx] = updated
                                        selectedTask = updated
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskSubtasks(
                                            currentTask.id,
                                            subtasksJson,
                                            autoCompleteFlag
                                        )
                                    }
                                },
                                onAddFocusMinutes = { addedMins ->
                                    val newTotal = (currentTask.focusMinutes + addedMins).coerceAtLeast(0)
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(focusMinutes = newTotal)
                                    }
                                    selectedTask = currentTask.copy(focusMinutes = newTotal)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.addFocusMinutes(
                                            currentTask.id,
                                            currentTask.focusMinutes,
                                            addedMins
                                        )
                                    }
                                },
                                onUpdateAttachment = { path ->
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(attachmentImagePath = path)
                                    }
                                    selectedTask = currentTask.copy(attachmentImagePath = path)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskAttachment(currentTask.id, path)
                                    }
                                },
                                onUpdateBlocker = { blockerId ->
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        userTasks[idx] = userTasks[idx].copy(blockedByTaskId = blockerId)
                                    }
                                    selectedTask = currentTask.copy(blockedByTaskId = blockerId)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskBlocker(currentTask.id, blockerId)
                                    }
                                },
                                onUpdateKanbanStatus = { newStage ->
                                    val isDone = newStage == 2
                                    val completedIso = if (isDone) LocalDate.now().toString() else null
                                    val idx = userTasks.indexOfFirst { it.id == currentTask.id }
                                    if (idx != -1) {
                                        val updated = userTasks[idx].copy(
                                            kanbanStatus = newStage,
                                            isCompleted = isDone,
                                            completedDate = completedIso
                                        )
                                        userTasks[idx] = updated
                                        selectedTask = updated
                                    }
                                    coroutineScope.launch(Dispatchers.IO) {
                                        dbHelper.updateTaskKanbanStatus(currentTask.id, newStage)
                                    }
                                },
                                onSaveFullChanges = { title, desc, category, dueDate, time, colorHex, priority, recurrence, subtasksJson, isPinned, reminderEnabled ->
                                    dbHelper.updateTaskFull(
                                        taskId = currentTask.id,
                                        title = title,
                                        description = desc,
                                        category = category,
                                        dueDate = dueDate,
                                        time = time,
                                        colorHex = colorHex,
                                        priority = priority,
                                        recurrence = recurrence,
                                        subtasksJson = subtasksJson,
                                        isPinned = isPinned,
                                        reminderEnabled = reminderEnabled
                                    )
                                    refreshCurrentUserTasks()
                                    selectedTask = userTasks.find { it.id == currentTask.id }
                                },
                                onDuplicateTask = { copyTask ->
                                    if (activeUser != null) {
                                        dbHelper.insertTask(
                                            userId = activeUser.id,
                                            title = copyTask.title,
                                            description = copyTask.description,
                                            category = copyTask.category,
                                            time = copyTask.time,
                                            dayIndex = 1,
                                            dueDate = copyTask.dueDate,
                                            colorHex = copyTask.colorHex,
                                            priority = copyTask.priority,
                                            recurrence = copyTask.recurrence,
                                            subtasksJson = copyTask.subtasksJson,
                                            isPinned = copyTask.isPinned,
                                            reminderEnabled = copyTask.reminderEnabled,
                                            kanbanStatus = copyTask.kanbanStatus,
                                            attachmentImagePath = copyTask.attachmentImagePath,
                                            blockedByTaskId = copyTask.blockedByTaskId
                                        )
                                        refreshCurrentUserTasks()
                                    }
                                }
                            )
                        }
                    }
                }

                if (globalPaywallFeature != null) {
                    ProPaywallSheet(
                        theme = activeTheme,
                        featureName = globalPaywallFeature ?: "Funciones Pro",
                        onDismiss = { globalPaywallFeature = null }
                    )
                }
            }
        }
    }
    }
}
