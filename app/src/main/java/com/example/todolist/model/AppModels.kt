package com.example.todolist.model

enum class AppScreen {
    LOGIN,
    MAIN_DASHBOARD,
    TASK_DETAIL
}

/** Stored plan codes retained for migration; this build has no active billing provider. */
enum class SubscriptionPlan(val code: String) {
    FREE("FREE"),
    MONTHLY_PRO("MONTHLY_PRO"),
    ANNUAL_PRO("ANNUAL_PRO");

    companion object {
        fun fromCode(code: String): SubscriptionPlan =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FREE
    }
}

data class ProStatus(
    val plan: SubscriptionPlan = SubscriptionPlan.FREE,
    val rewardedUnlockUntilMillis: Long = 0L
) {
    // No verified Play Billing or ad SDK is integrated yet. Keep all features usable
    // and do not represent a local DataStore flag as a paid entitlement.
    val hasProAccess: Boolean
        get() = true

    val isRewardedActive: Boolean
        get() = false
}

/**
 * Formatos del Panel Desplegable "Mostrar" (Todoist / TickTick superado con Matriz 2x2).
 */
enum class TaskViewFormat(val code: String, val labelEs: String) {
    LIST("LIST", "Lista"),
    BOARD("BOARD", "Panel"),
    CALENDAR("CALENDAR", "Calendario"),
    MATRIX("MATRIX", "Matriz");

    companion object {
        fun fromCode(code: String): TaskViewFormat =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LIST
    }
}

/**
 * Opciones de Agrupación para el Panel "Mostrar".
 */
enum class GroupByMode(val code: String, val labelEs: String) {
    NONE("NONE", "Ninguno"),
    CATEGORY("CATEGORY", "Proyecto / Categoría"),
    PRIORITY("PRIORITY", "Prioridad"),
    DUE_DATE("DUE_DATE", "Fecha límite"),
    ASSIGNEE("ASSIGNEE", "Responsable");

    companion object {
        fun fromCode(code: String): GroupByMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NONE
    }
}

/**
 * Modos de Ordenamiento (incluyendo Ordenamiento Inteligente por Relevancia).
 */
enum class SortByMode(val code: String, val labelEs: String) {
    SMART("SMART", "Inteligente"),
    DUE_DATE("DUE_DATE", "Fecha límite"),
    PRIORITY("PRIORITY", "Prioridad"),
    ALPHABETICAL("ALPHABETICAL", "Alfabético"),
    MANUAL("MANUAL", "Manual");

    companion object {
        fun fromCode(code: String): SortByMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SMART
    }
}

/**
 * Filtros rápidos de Fecha límite en el Panel "Mostrar".
 */
enum class DueDateFilter(val code: String, val labelEs: String) {
    ANY("ANY", "Cualquier fecha"),
    TODAY("TODAY", "Hoy"),
    NEXT_7_DAYS("NEXT_7_DAYS", "Próximos 7 días"),
    OVERDUE("OVERDUE", "Vencidas"),
    NO_DATE("NO_DATE", "Sin fecha");

    companion object {
        fun fromCode(code: String): DueDateFilter =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ANY
    }
}

/**
 * Primer día de la semana para el Calendario Mensual y la Tira Semanal.
 */
enum class FirstDayOfWeekMode(val code: String, val labelEs: String, val startIsoDay: Int) {
    SYSTEM("SYSTEM", "Sistema por defecto", 1),
    MONDAY("MONDAY", "Lunes", 1),
    SUNDAY("SUNDAY", "Domingo", 7),
    SATURDAY("SATURDAY", "Sábado", 6);

    companion object {
        fun fromCode(code: String): FirstDayOfWeekMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Algoritmo de Ordenamiento Inteligente (`calculateSmartScore`):
 * Suma puntos por vencimiento (+100), vencimiento hoy (+60), sin fecha (+15),
 * prioridad Crítica (+50) / Alta (+30), fijada (+80) o si bloquea otra tarea activa (+40).
 * Penaliza tareas bloqueadas por otra tarea pendiente (-120) y excluye completadas/eliminadas.
 */
fun calculateSmartScore(task: TodoTask, allTasks: List<TodoTask>, todayIso: String): Int {
    if (task.isCompleted || task.isDeleted) return -1000
    var score = 0
    if (task.isPinned) score += 80
    if (task.dueDate.isNotBlank()) {
        when {
            task.dueDate < todayIso -> score += 100
            task.dueDate == todayIso -> score += 60
        }
    } else {
        score += 15
    }
    score += when (task.priority) {
        3 -> 50
        2 -> 30
        1 -> 10
        else -> 0
    }
    val blocksAnotherTask = allTasks.any {
        !it.isDeleted && !it.isCompleted && it.blockedByTaskId == task.id
    }
    if (blocksAnotherTask) score += 40

    val blockedByIncompleteTask = task.blockedByTaskId?.let { blockerId ->
        allTasks.any { it.id == blockerId && !it.isDeleted && !it.isCompleted }
    } == true
    if (blockedByIncompleteTask) score -= 120

    return score
}

/**
 * Explica de manera transparente el motivo por el cual una tarea aparece en "Tu enfoque de hoy".
 */
fun explainDailySuggestionReason(task: TodoTask, allTasks: List<TodoTask>, todayIso: String): String {
    val activeBlocker = task.blockedByTaskId?.let { blockerId ->
        allTasks.firstOrNull { it.id == blockerId && !it.isDeleted && !it.isCompleted }
    }
    val unblocksAnother = allTasks.any {
        !it.isDeleted && !it.isCompleted && it.blockedByTaskId == task.id
    }
    return when {
        activeBlocker != null -> "Revisa primero la dependencia pendiente"
        unblocksAnother && task.dueDate.isNotBlank() && task.dueDate < todayIso ->
            "Vencida y desbloquea otra tarea pendiente"
        task.dueDate.isNotBlank() && task.dueDate < todayIso ->
            "Vencida: revisa si debes reprogramarla"
        unblocksAnother -> "Desbloquea otra tarea pendiente"
        task.dueDate == todayIso -> "Programada para hoy"
        task.isPinned -> "La fijaste para tenerla presente"
        task.priority >= 3 -> "Prioridad crítica"
        task.priority == 2 -> "Prioridad alta"
        task.dueDate.isBlank() -> "Sin fecha límite: puedes planificarla para hoy"
        else -> "Siguiente tarea sugerida"
    }
}

/**
 * Estados de sincronización offline-first para tareas locales.
 */
enum class TaskSyncState(val code: String, val labelEs: String) {
    LOCAL_ONLY("LOCAL_ONLY", "Solo en este dispositivo"),
    PENDING("PENDING", "Pendiente de sincronizar"),
    SYNCED("SYNCED", "Sincronizada"),
    ERROR("ERROR", "Error de sincronización");

    companion object {
        fun fromCode(code: String?): TaskSyncState =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LOCAL_ONLY
    }
}

/**
 * 24 Idiomas soportados en tiempo real con bandera, nombre nativo y soporte RTL automático.
 */
enum class AppLanguage(
    val code: String,
    val displayName: String,
    val flagEmoji: String,
    val isRtl: Boolean = false
) {
    ES("es", "Español", "🇲🇽", false),
    EN("en", "English", "🇺🇸", false),
    FR("fr", "Français", "🇫🇷", false),
    PT("pt", "Português", "🇧🇷", false),
    DE("de", "Deutsch", "🇩🇪", false),
    IT("it", "Italiano", "🇮🇹", false),
    JA("ja", "日本語", "🇯🇵", false),
    ZH_CN("zh-CN", "简体中文", "🇨🇳", false),
    ZH_TW("zh-TW", "繁體中文", "🇹🇼", false),
    KO("ko", "한국어", "🇰🇷", false),
    RU("ru", "Русский", "🇷🇺", false),
    AR("ar", "العربية", "🇸🇦", true),
    HI("hi", "हिन्दी", "🇮🇳", false),
    TR("tr", "Türkçe", "🇹🇷", false),
    NL("nl", "Nederlands", "🇳🇱", false),
    PL("pl", "Polski", "🇵🇱", false),
    SV("sv", "Svenska", "🇸🇪", false),
    EL("el", "Ελληνικά", "🇬🇷", false),
    HE("he", "עברית", "🇮🇱", true),
    VI("vi", "Tiếng Việt", "🇻🇳", false),
    TH("th", "ไทย", "🇹🇭", false),
    ID("id", "Bahasa Indonesia", "🇮🇩", false),
    UK("uk", "Українська", "🇺🇦", false),
    CA("ca", "Català", "🇪🇸", false);

    companion object {
        fun fromCode(code: String): AppLanguage {
            val normalized = code.trim()
            if (normalized.equals("zh", ignoreCase = true)) return ZH_CN
            return entries.firstOrNull { it.code.equals(normalized, ignoreCase = true) } ?: ES
        }
    }
}

enum class TaskPriority(val level: Int, val labelEs: String, val badgeSymbol: String) {
    LOW(0, "Baja", "▽"),
    MEDIUM(1, "Media", "◇"),
    HIGH(2, "Alta", "▲"),
    CRITICAL(3, "Crítica", "⚡");

    companion object {
        fun fromLevel(level: Int): TaskPriority =
            entries.firstOrNull { it.level == level } ?: MEDIUM
    }
}

enum class TaskRecurrence(val code: String, val labelEs: String) {
    NONE("NONE", "No repetir"),
    DAILY("DAILY", "Diariamente"),
    WEEKDAYS("WEEKDAYS", "Lunes a Viernes"),
    WEEKLY("WEEKLY", "Semanalmente"),
    MONTHLY("MONTHLY", "Mensualmente");

    companion object {
        fun fromCode(code: String): TaskRecurrence =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NONE
    }
}

data class SubtaskItem(
    val id: String,
    val title: String,
    val isCompleted: Boolean
)

fun serializeSubtasks(list: List<SubtaskItem>): String {
    if (list.isEmpty()) return ""
    return list.joinToString(";;") { item ->
        val safeTitle = item.title.replace("|", "/").replace(";;", ";")
        "${item.id}|$safeTitle|${if (item.isCompleted) "1" else "0"}"
    }
}

fun deserializeSubtasks(raw: String): List<SubtaskItem> {
    if (raw.isBlank()) return emptyList()
    return raw.split(";;").mapNotNull { token ->
        val parts = token.split("|")
        if (parts.size >= 3 && parts[1].isNotBlank()) {
            SubtaskItem(
                id = parts[0],
                title = parts[1],
                isCompleted = parts[2] == "1" || parts[2].equals("true", ignoreCase = true)
            )
        } else null
    }
}

enum class ColorblindMode(val code: String, val labelEs: String, val descriptionEs: String) {
    NONE("none", "Estándar (Sin filtro)", "Colores originales de la paleta"),
    PROTANOPIA("protanopia", "Protanopía (Rojo-Verde)", "Ajusta tonos rojos hacia azul/ámbar de alta distinción"),
    DEUTERANOPIA("deuteranopia", "Deuteranopía (Verde-Rojo)", "Sustituye verdes confusos por índigo, cian y dorado"),
    TRITANOPIA("tritanopia", "Tritanopía (Azul-Amarillo)", "Optimiza contraste con carmesí, turquesa y grafito"),
    ACHROMATOPSIA("achromatopsia", "Acromatopsia (Monocromo)", "Escala de grises de alto contraste con símbolos");

    companion object {
        fun fromCode(code: String): ColorblindMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NONE
    }
}

enum class FontScaleMode(val code: String, val scale: Float, val labelEs: String) {
    SMALL("small", 0.90f, "Compacto (90%)"),
    NORMAL("normal", 1.00f, "Normal (100%)"),
    LARGE("large", 1.15f, "Grande (115%)"),
    EXTRA_LARGE("xlarge", 1.30f, "Extra Grande (130%)"),
    MAX_LOW_VISION("max", 1.45f, "Máximo Baja Visión (145%)");

    companion object {
        fun fromCode(code: String): FontScaleMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NORMAL
    }
}

enum class BorderStyleMode(
    val code: String,
    val labelEs: String,
    val descriptionEs: String,
    val widthDp: Float,
    val alphaFactor: Float
) {
    NONE("none", "Nulo (Sin bordes)", "Tarjetas limpias sin marco exterior", 0f, 0f),
    SUBTLE("subtle", "Suave (Discreto)", "Bordes finos y suaves que no saturan la vista", 0.8f, 0.22f),
    MEDIUM("medium", "Medio (Remarcado)", "Marcos definidos con intensidad equilibrada", 1.4f, 0.55f),
    STRONG("strong", "Fuerte (Alto Contraste)", "Bordes gruesos y remarcados al 100%", 2.4f, 1.0f);

    companion object {
        fun fromCode(code: String): BorderStyleMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SUBTLE
    }
}

enum class CornerStyleMode(val code: String, val labelEs: String, val radiusDp: Int) {
    SHARP("sharp", "Recto Minimalista", 6),
    ROUNDED("rounded", "Redondeado Clásico", 18),
    PILL("pill", "Súper Curvo / Burbuja", 28);

    companion object {
        fun fromCode(code: String): CornerStyleMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ROUNDED
    }
}

enum class LayoutDensityMode(val code: String, val labelEs: String, val spacingDp: Int) {
    COMPACT("compact", "Compacto", 8),
    COMFORTABLE("comfortable", "Cómodo", 14),
    SPACIOUS("spacious", "Amplio / Aireado", 20);

    companion object {
        fun fromCode(code: String): LayoutDensityMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: COMFORTABLE
    }
}

/**
 * Nivel de sensibilidad del sensor acelerómetro al agitar el teléfono.
 */
enum class ShakeSensitivity(
    val code: String,
    val gForceThreshold: Float,
    val labelEs: String
) {
    HIGH("high", 1.9f, "Suave"),
    MEDIUM("medium", 2.4f, "Normal"),
    LOW("low", 3.1f, "Fuerte");

    companion object {
        fun fromCode(code: String?): ShakeSensitivity =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MEDIUM
    }
}

/**
 * Segunda función configurable al agitar el teléfono cuando el usuario YA está
 * dentro de la ventana de Nueva Tarea (evita reabrirla o generar errores).
 */
enum class ShakeSecondAction(
    val code: String,
    val labelEs: String,
    val descriptionEs: String
) {
    FILL_QUICK_TASK(
        "fill_quick_task",
        "Poner tarea rápida en la ventana",
        "Rellena automáticamente el formulario con la tarea rápida predeterminada o la que escojas"
    ),
    AUTO_CREATE_QUICK_TASK(
        "auto_create_quick_task",
        "Guardar tarea rápida al instante",
        "Crea y guarda directamente la tarea rápida elegida y cierra la ventana"
    ),
    CLEAR_FORM(
        "clear_form",
        "Limpiar formulario de tarea",
        "Vacía los campos escritos en la ventana para empezar una tarea desde cero"
    ),
    CLOSE_WINDOW(
        "close_window",
        "Cerrar ventana de tarea",
        "Cierra la ventana de nueva tarea de forma segura sin guardar"
    ),
    NONE(
        "none",
        "No hacer nada dentro de la ventana",
        "Ignora el segundo agitado mientras la ventana de tarea está abierta"
    );

    companion object {
        const val CUSTOM_TEMPLATE_ID = "custom_quick_task"

        fun fromCode(code: String?): ShakeSecondAction =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FILL_QUICK_TASK
    }
}

/**
 * Umbral de luz ambiental (en lux) con histéresis para evitar parpadeos entre Modo Oscuro y Claro.
 */
enum class LightSensorThreshold(
    val code: String,
    val darkLux: Float,
    val lightLux: Float,
    val labelEs: String
) {
    LOW_DARK("low_dark", 15f, 45f, "Muy oscuro (< 15 lx)"),
    NORMAL("normal", 35f, 95f, "Interior (< 35 lx)"),
    SENSITIVE("sensitive", 80f, 180f, "Sensible (< 80 lx)");

    companion object {
        fun fromCode(code: String?): LightSensorThreshold =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NORMAL
    }
}

/**
 * Acción configurable al activar el sensor de proximidad (`Sensor.TYPE_PROXIMITY`).
 */
enum class ProximitySensorAction(
    val code: String,
    val labelEs: String,
    val descriptionEs: String
) {
    TOGGLE_PRIVACY_BLUR(
        "toggle_privacy",
        "Alternar Modo Privacidad (ocultar títulos)",
        "Al pasar la mano sobre la parte superior del teléfono oculta o muestra tus tareas en público"
    ),
    PRIVACY_WHILE_COVERED(
        "privacy_hold",
        "Privacidad solo mientras está cubierto",
        "Oculta los títulos mientras el sensor está tapado y los muestra al retirar la mano"
    ),
    TOGGLE_ZEN_FOCUS(
        "toggle_zen",
        "Alternar Modo Enfoque Zen (Top 3)",
        "Al pasar la mano cambia entre vista completa y las 3 tareas más urgentes"
    );

    companion object {
        fun fromCode(code: String?): ProximitySensorAction =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TOGGLE_PRIVACY_BLUR
    }
}

/**
 * Estado reactivo de las preferencias almacenadas en Android DataStore.
 */
data class UserPreferencesState(
    val isLoaded: Boolean = false,
    val loggedInUserId: Int = -1,
    val isDarkMode: Boolean = false,
    val followSystemTheme: Boolean = false,
    val themeId: Int = 0,
    val notificationsEnabled: Boolean = true,
    val languageCode: String = AppLanguage.ES.code,
    val colorblindMode: ColorblindMode = ColorblindMode.NONE,
    val fontScaleMode: FontScaleMode = FontScaleMode.NORMAL,
    val highContrastEnabled: Boolean = false,
    val dyslexiaFriendlyEnabled: Boolean = false,
    val leftHandedMode: Boolean = false,
    val reduceMotion: Boolean = false,
    val largeTouchTargets: Boolean = false,
    val zenFocusMode: Boolean = false,
    val borderStyleMode: BorderStyleMode = BorderStyleMode.SUBTLE,
    val cornerStyleMode: CornerStyleMode = CornerStyleMode.ROUNDED,
    val layoutDensityMode: LayoutDensityMode = LayoutDensityMode.COMFORTABLE,
    val hapticFeedbackEnabled: Boolean = true,
    val privacyBlurMode: Boolean = false,
    val streakDays: Int = 1,
    val subscriptionPlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val rewardedUnlockUntilMillis: Long = 0L,
    val firstDayOfWeekMode: FirstDayOfWeekMode = FirstDayOfWeekMode.SYSTEM,
    val lastDriveSyncMillis: Long = 0L,
    val driveAutoBackupEnabled: Boolean = true,
    val defaultReminderTime: String = "09:00 AM",
    val shakeSensorEnabled: Boolean = true,
    val shakeSensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM,
    val shakeSecondAction: ShakeSecondAction = ShakeSecondAction.FILL_QUICK_TASK,
    val shakeQuickTemplateId: String = "personal_task",
    val shakeCustomQuickTaskTitle: String = "",
    val shakeCustomQuickTaskCategory: String = "Personal",
    val autoLightThemeSensorEnabled: Boolean = false,
    val lightSensorThreshold: LightSensorThreshold = LightSensorThreshold.NORMAL,
    val proximitySensorEnabled: Boolean = false,
    val proximitySensorAction: ProximitySensorAction = ProximitySensorAction.TOGGLE_PRIVACY_BLUR
) {
    val proStatus: ProStatus
        get() = ProStatus(subscriptionPlan, rewardedUnlockUntilMillis)

    val hasProAccess: Boolean
        get() = proStatus.hasProAccess
}

data class TaskQuickTemplate(
    val id: String,
    val name: String,
    val defaultTitle: String,
    val defaultDesc: String,
    val category: String,
    val priority: Int,
    val recurrence: String,
    val colorHex: String,
    val subtasks: List<String>
)

val BuiltInTaskCategories = listOf(
    "Universidad",
    "Aprendizaje",
    "Proyecto",
    "Personal",
    "Trabajo",
    "Salud",
    "Urgente",
    "Hogar",
    "Familia",
    "Finanzas"
)

val QuickTaskTemplates = listOf(
    TaskQuickTemplate(
        id = "personal_task",
        name = "Tarea personal",
        defaultTitle = "Completar una tarea",
        defaultDesc = "Añade los detalles y el siguiente paso que necesitas completar.",
        category = "Personal",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#7C3AED",
        subtasks = listOf(
            "Revisar qué necesitas hacer",
            "Completar el siguiente paso",
            "Confirmar que quedó terminado"
        )
    ),
    TaskQuickTemplate(
        id = "focus_block",
        name = "Bloque de enfoque",
        defaultTitle = "Completar un bloque de enfoque",
        defaultDesc = "Trabaja en una sola tarea durante un período definido y luego toma un descanso.",
        category = "Personal",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#E11D48",
        subtasks = listOf(
            "Elegir una tarea y reunir lo necesario",
            "Trabajar sin interrupciones",
            "Tomar un descanso breve"
        )
    ),
    TaskQuickTemplate(
        id = "learning_session",
        name = "Sesión de aprendizaje",
        defaultTitle = "Aprender un tema",
        defaultDesc = "Revisa el material, anota las ideas principales y repasa lo aprendido.",
        category = "Aprendizaje",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#2563EB",
        subtasks = listOf(
            "Reunir el material de consulta",
            "Estudiar y anotar las ideas principales",
            "Repasar lo aprendido"
        )
    ),
    TaskQuickTemplate(
        id = "project_progress",
        name = "Avance de proyecto",
        defaultTitle = "Avanzar en un proyecto",
        defaultDesc = "Define el siguiente paso, completa una parte y revisa el progreso.",
        category = "Proyecto",
        priority = TaskPriority.HIGH.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#7C3AED",
        subtasks = listOf(
            "Definir el siguiente paso",
            "Completar una parte del proyecto",
            "Revisar el avance y anotar lo pendiente"
        )
    ),
    TaskQuickTemplate(
        id = "work_task",
        name = "Tarea de trabajo",
        defaultTitle = "Completar una tarea de trabajo",
        defaultDesc = "Organiza el trabajo necesario y registra el resultado esperado.",
        category = "Trabajo",
        priority = TaskPriority.HIGH.level,
        recurrence = TaskRecurrence.WEEKDAYS.code,
        colorHex = "#2563EB",
        subtasks = listOf(
            "Revisar los requisitos",
            "Completar el trabajo principal",
            "Compartir o revisar el resultado"
        )
    ),
    TaskQuickTemplate(
        id = "wellbeing_routine",
        name = "Rutina de bienestar",
        defaultTitle = "Dedicar tiempo al bienestar",
        defaultDesc = "Haz una pausa, hidrátate y elige una actividad que te haga bien.",
        category = "Salud",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.DAILY.code,
        colorHex = "#059669",
        subtasks = listOf(
            "Tomar agua",
            "Mover el cuerpo o salir a caminar",
            "Tomar una pausa de descanso"
        )
    ),
    TaskQuickTemplate(
        id = "urgent_pending",
        name = "Resolver un pendiente urgente",
        defaultTitle = "Resolver un pendiente prioritario",
        defaultDesc = "Identifica lo más importante y avanza hasta dejarlo resuelto.",
        category = "Urgente",
        priority = TaskPriority.CRITICAL.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#DC2626",
        subtasks = listOf(
            "Aclarar qué debe resolverse primero",
            "Realizar la acción necesaria",
            "Confirmar que el pendiente quedó resuelto"
        )
    ),
    TaskQuickTemplate(
        id = "home_task",
        name = "Tarea del hogar",
        defaultTitle = "Completar una tarea del hogar",
        defaultDesc = "Anota una tarea para mantener tu espacio organizado.",
        category = "Hogar",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.WEEKLY.code,
        colorHex = "#D97706",
        subtasks = listOf(
            "Reunir lo necesario",
            "Completar la tarea",
            "Guardar los materiales"
        )
    ),
    TaskQuickTemplate(
        id = "finance_task",
        name = "Organizar mis finanzas",
        defaultTitle = "Revisar un asunto financiero",
        defaultDesc = "Anota un pago, presupuesto o asunto financiero que quieras revisar.",
        category = "Finanzas",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.MONTHLY.code,
        colorHex = "#059669",
        subtasks = listOf(
            "Reunir la información necesaria",
            "Revisar el monto y la fecha",
            "Guardar la confirmación o el comprobante"
        )
    ),
    TaskQuickTemplate(
        id = "family_task",
        name = "Tiempo con familia y amistades",
        defaultTitle = "Dedicar tiempo a alguien importante",
        defaultDesc = "Planea una actividad o un momento para conectar con alguien cercano.",
        category = "Familia",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#DB2777",
        subtasks = listOf(
            "Elegir una actividad o momento",
            "Coordinar el horario",
            "Disfrutar el tiempo juntos"
        )
    ),
    TaskQuickTemplate(
        id = "meal_planning",
        name = "Planificar comidas",
        defaultTitle = "Organizar las comidas de la semana",
        defaultDesc = "Piensa en algunas comidas, revisa lo que ya tienes y anota lo que hace falta.",
        category = "Hogar",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.WEEKLY.code,
        colorHex = "#059669",
        subtasks = listOf(
            "Elegir algunas comidas",
            "Revisar los ingredientes disponibles",
            "Anotar lo que hace falta"
        )
    ),
    TaskQuickTemplate(
        id = "shopping_list",
        name = "Preparar lista de compras",
        defaultTitle = "Preparar una lista de compras",
        defaultDesc = "Anota lo que necesitas comprar y revisa la lista antes de salir.",
        category = "Hogar",
        priority = TaskPriority.LOW.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#D97706",
        subtasks = listOf(
            "Revisar qué hace falta",
            "Anotar los artículos",
            "Confirmar la lista antes de salir"
        )
    ),
    TaskQuickTemplate(
        id = "weekly_planning",
        name = "Planificación semanal",
        defaultTitle = "Planificar la semana",
        defaultDesc = "Revisa tus compromisos y elige las prioridades para los próximos días.",
        category = "Personal",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.WEEKLY.code,
        colorHex = "#7C3AED",
        subtasks = listOf(
            "Revisar fechas y compromisos",
            "Elegir las prioridades",
            "Reservar tiempo para cada actividad"
        )
    ),
    TaskQuickTemplate(
        id = "bill_payment",
        name = "Registrar un pago",
        defaultTitle = "Realizar o revisar un pago",
        defaultDesc = "Anota el pago pendiente, su fecha límite y guarda la confirmación al terminar.",
        category = "Finanzas",
        priority = TaskPriority.HIGH.level,
        recurrence = TaskRecurrence.MONTHLY.code,
        colorHex = "#059669",
        subtasks = listOf(
            "Confirmar el monto y la fecha límite",
            "Realizar o programar el pago",
            "Guardar la confirmación"
        )
    ),
    TaskQuickTemplate(
        id = "budget_review",
        name = "Revisar presupuesto",
        defaultTitle = "Revisar mi presupuesto",
        defaultDesc = "Compara tus gastos con el plan y anota cualquier ajuste que quieras hacer.",
        category = "Finanzas",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.MONTHLY.code,
        colorHex = "#2563EB",
        subtasks = listOf(
            "Reunir los gastos recientes",
            "Compararlos con el presupuesto",
            "Anotar los ajustes necesarios"
        )
    ),
    TaskQuickTemplate(
        id = "appointment_prep",
        name = "Preparar una cita",
        defaultTitle = "Preparar una cita o reunión",
        defaultDesc = "Confirma el horario, reúne la información necesaria y anota tus preguntas.",
        category = "Personal",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#2563EB",
        subtasks = listOf(
            "Confirmar la fecha y el lugar",
            "Reunir documentos o información",
            "Anotar los temas que quieres tratar"
        )
    ),
    TaskQuickTemplate(
        id = "health_appointment",
        name = "Cita de bienestar",
        defaultTitle = "Preparar una cita de bienestar",
        defaultDesc = "Organiza los datos y preguntas que quieras llevar a tu próxima cita.",
        category = "Salud",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#059669",
        subtasks = listOf(
            "Confirmar fecha y horario",
            "Anotar preguntas o información importante",
            "Preparar lo que necesitas llevar"
        )
    ),
    TaskQuickTemplate(
        id = "movement_break",
        name = "Pausa para moverse",
        defaultTitle = "Tomar una pausa para moverse",
        defaultDesc = "Haz una pausa breve para estirarte, caminar o cambiar de postura.",
        category = "Salud",
        priority = TaskPriority.LOW.level,
        recurrence = TaskRecurrence.DAILY.code,
        colorHex = "#059669",
        subtasks = listOf(
            "Dejar lo que estás haciendo por un momento",
            "Estirarte o caminar un poco",
            "Volver cuando te sientas listo"
        )
    ),
    TaskQuickTemplate(
        id = "organize_space",
        name = "Ordenar un espacio",
        defaultTitle = "Ordenar un espacio de mi hogar",
        defaultDesc = "Elige un área pequeña y ordénala paso a paso, sin intentar hacerlo todo a la vez.",
        category = "Hogar",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.WEEKLY.code,
        colorHex = "#D97706",
        subtasks = listOf(
            "Elegir el área que vas a ordenar",
            "Separar lo que se queda y lo que se retira",
            "Dejar el espacio listo"
        )
    ),
    TaskQuickTemplate(
        id = "home_maintenance",
        name = "Revisión del hogar",
        defaultTitle = "Revisar algo que necesita atención en casa",
        defaultDesc = "Anota una reparación o revisión pendiente y define el siguiente paso.",
        category = "Hogar",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.MONTHLY.code,
        colorHex = "#D97706",
        subtasks = listOf(
            "Identificar qué necesita atención",
            "Reunir materiales o buscar ayuda",
            "Revisar que haya quedado resuelto"
        )
    ),
    TaskQuickTemplate(
        id = "shared_activity",
        name = "Planear una actividad compartida",
        defaultTitle = "Planear una actividad con alguien cercano",
        defaultDesc = "Elige una actividad sencilla y coordina un momento que funcione para todos.",
        category = "Familia",
        priority = TaskPriority.LOW.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#DB2777",
        subtasks = listOf(
            "Elegir una actividad",
            "Consultar horarios disponibles",
            "Confirmar el plan"
        )
    ),
    TaskQuickTemplate(
        id = "skill_practice",
        name = "Practicar una habilidad",
        defaultTitle = "Practicar una habilidad que quiero desarrollar",
        defaultDesc = "Dedica un bloque breve a practicar y anota qué te gustaría mejorar después.",
        category = "Aprendizaje",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.DAILY.code,
        colorHex = "#2563EB",
        subtasks = listOf(
            "Elegir qué vas a practicar",
            "Hacer una práctica enfocada",
            "Anotar un avance o una duda"
        )
    ),
    TaskQuickTemplate(
        id = "project_review",
        name = "Revisar el avance de un proyecto",
        defaultTitle = "Revisar el avance de un proyecto",
        defaultDesc = "Repasa lo que ya está hecho, identifica pendientes y define la siguiente acción.",
        category = "Proyecto",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.WEEKLY.code,
        colorHex = "#7C3AED",
        subtasks = listOf(
            "Revisar lo completado",
            "Actualizar la lista de pendientes",
            "Elegir el siguiente paso"
        )
    ),
    TaskQuickTemplate(
        id = "meeting_prep",
        name = "Preparar una reunión",
        defaultTitle = "Preparar una reunión",
        defaultDesc = "Aclara el objetivo, reúne la información y anota los puntos que quieres conversar.",
        category = "Trabajo",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#2563EB",
        subtasks = listOf(
            "Definir el objetivo de la reunión",
            "Reunir información relevante",
            "Anotar preguntas y acuerdos esperados"
        )
    ),
    TaskQuickTemplate(
        id = "important_reply",
        name = "Responder un mensaje pendiente",
        defaultTitle = "Responder un mensaje importante",
        defaultDesc = "Revisa el contexto, prepara una respuesta clara y confirma que la enviaste.",
        category = "Personal",
        priority = TaskPriority.MEDIUM.level,
        recurrence = TaskRecurrence.NONE.code,
        colorHex = "#7C3AED",
        subtasks = listOf(
            "Leer el mensaje y revisar el contexto",
            "Preparar una respuesta",
            "Enviar y confirmar"
        )
    )
)

val DefaultQuickTaskTemplateIds = QuickTaskTemplates.take(10).map { it.id }.toSet()

val DefaultCollaborators = listOf(
    "Solo a mí",
    "Equipo",
    "Claudia",
    "Proyecto UTNA",
    "Laboratorio"
)

data class UserAccount(
    val id: Int,
    val name: String,
    val email: String,
    val password: String,
    val themeId: Int = 0,
    val profileImagePath: String? = null,
    val pinCode: String? = null
)

data class TodoTask(
    val id: Int,
    val userId: Int,
    val title: String,
    val description: String,
    val category: String,
    val time: String,
    val dayIndex: Int,
    val isCompleted: Boolean = false,
    val dueDate: String = "",
    val colorHex: String = "#7C3AED",
    val priority: Int = 1,
    val recurrence: String = "NONE",
    val subtasksJson: String = "",
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val isDeleted: Boolean = false,
    val reminderEnabled: Boolean = false,
    val focusMinutes: Int = 0,
    val colorTag: Int = 0,
    val assignee: String = "Solo a mí",
    val kanbanStatus: Int = if (isCompleted) 2 else 0,
    val attachmentImagePath: String? = null,
    val blockedByTaskId: Int? = null,
    val completedDate: String? = null,
    val syncId: String = "",
    val updatedAt: Long = 0L,
    val syncState: String = TaskSyncState.LOCAL_ONLY.code,
    val deletedAt: Long? = null
) {
    val subtasks: List<SubtaskItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        deserializeSubtasks(subtasksJson)
    }

    val attachmentPaths: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        parseAttachmentPaths(attachmentImagePath)
    }
}

fun parseAttachmentPaths(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(";;")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

fun serializeAttachmentPaths(paths: List<String>): String? {
    val cleaned = paths.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    return if (cleaned.isEmpty()) null else cleaned.joinToString(";;")
}
