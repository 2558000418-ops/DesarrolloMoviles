package com.example.todolist.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.example.todolist.data.TodoDatabaseHelper
import com.example.todolist.data.UserPreferencesRepository
import com.example.todolist.model.AppLanguage
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.TodoTask
import com.example.todolist.model.calculateSmartScore
import com.example.todolist.ui.screens.weekdayHeadersForLanguage
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.AvailableThemes
import com.example.todolist.ui.theme.applyAccessibilityToTheme
import com.example.todolist.ui.theme.resolveThemeIdForMode
import com.example.todolist.ui.theme.taskAccent
import com.example.todolist.util.LocalizedStrings
import com.example.todolist.util.localeForLanguageCode
import com.example.todolist.util.stringsForLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Modos de personalización visual para los widgets de pantalla de inicio.
 */
enum class WidgetColorStyle(val code: String, val labelEs: String, val descriptionEs: String) {
    ACTIVE_PALETTE(
        "ACTIVE_PALETTE",
        "Paleta Activa del Tema",
        "Usa exactamente el fondo, bordes y acentos de la paleta que tengas seleccionada en la app"
    ),
    CRYSTAL_GLASS(
        "CRYSTAL_GLASS",
        "💎 Cristal Translúcido",
        "Acabado de vidrio esmerilado semitransparente con bordes luminosos y píldoras cristalinas"
    ),
    SLATE_REFERENCE(
        "SLATE_REFERENCE",
        "Pizarra Moderna (Referencia)",
        "Acabado oscuro elegante con píldoras esmeralda, azul cielo e índigo suave"
    ),
    MONOCHROME_PALETTE(
        "MONOCHROME_PALETTE",
        "Armonía Monocromática",
        "Tiñe todas las píldoras de tareas con variaciones del color principal de tu paleta activa"
    );

    companion object {
        fun fromCode(code: String?): WidgetColorStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ACTIVE_PALETTE
    }
}

data class ResolvedWidgetColors(
    val containerBg: Int,
    val containerBorder: Int,
    val headerText: Int,
    val secondaryText: Int,
    val gridLine: Int,
    val addPillBg: Int,
    val addPillIcon: Int,
    val todayBadgeBg: Int,
    val todayBadgeText: Int,
    val primaryAccent: Int,
    val isDark: Boolean,
    val style: WidgetColorStyle,
    val activePalette: AppThemePalette,
    val colorblindMode: ColorblindMode
)

data class WidgetSnapshotData(
    val strings: LocalizedStrings,
    val language: AppLanguage,
    val colors: ResolvedWidgetColors,
    val allActiveTasks: List<TodoTask>,
    val pendingTasksRanked: List<TodoTask>,
    val completedTodayCount: Int,
    val streakDays: Int,
    val today: LocalDate
)

object WidgetPreferencesStore {
    private const val PREFS_NAME = "todo_widget_customization"
    private const val KEY_STYLE = "widget_color_style"
    private const val KEY_CALENDAR_MONTH_OFFSET = "calendar_month_offset"

    fun getColorStyle(context: Context): WidgetColorStyle {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetColorStyle.fromCode(prefs.getString(KEY_STYLE, WidgetColorStyle.ACTIVE_PALETTE.code))
    }

    fun setColorStyle(context: Context, style: WidgetColorStyle) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STYLE, style.code)
            .apply()
    }

    fun getCalendarMonthOffset(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_CALENDAR_MONTH_OFFSET, 0).coerceIn(-24, 24)
    }

    fun setCalendarMonthOffset(context: Context, offset: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CALENDAR_MONTH_OFFSET, offset.coerceIn(-24, 24))
            .apply()
    }
}

object WidgetUpdater {
    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val providers = listOf(
            TodayWidgetProvider::class.java,
            MonthCalendarWidgetProvider::class.java,
            FocusStreakWidgetProvider::class.java
        )
        val manager = AppWidgetManager.getInstance(appContext)
        providers.forEach { providerClass ->
            val component = ComponentName(appContext, providerClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(appContext, providerClass).apply {
                    action = TodayWidgetProvider.ACTION_REFRESH
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(intent)
            }
        }
    }
}

object WidgetThemeAndRenderer {

    private const val COLOR_WHITE = 0xFFFFFFFF.toInt()
    private const val COLOR_BLACK = 0xFF000000.toInt()

    private val referencePillColors = intArrayOf(
        0xFF57A77B.toInt(), // Esmeralda suave (como "Zürich design days" / "Store opening")
        0xFF5293C8.toInt(), // Azul cielo (como "Project update")
        0xFF7978C7.toInt(), // Índigo lavanda (como "Finalize presentation")
        0xFFD4845A.toInt()  // Coral cálido
    )

    fun loadSnapshot(context: Context): WidgetSnapshotData {
        val appContext = context.applicationContext
        val prefs = runBlocking(Dispatchers.IO) {
            UserPreferencesRepository(appContext).preferencesFlow.first()
        }
        val dbHelper = TodoDatabaseHelper(appContext)
        val activeUserId = prefs.loggedInUserId
        val userAccount = if (activeUserId > 0) {
            runCatching { dbHelper.getUserById(activeUserId) }.getOrNull()
        } else null

        val rawThemeId = userAccount?.themeId ?: prefs.themeId
        val resolvedThemeId = resolveThemeIdForMode(rawThemeId, prefs.isDarkMode)
        val basePalette = AvailableThemes.find { it.id == resolvedThemeId } ?: AvailableThemes.first()
        val activePalette = applyAccessibilityToTheme(
            base = basePalette,
            colorblindMode = prefs.colorblindMode,
            highContrast = prefs.highContrastEnabled,
            borderStyleMode = prefs.borderStyleMode,
            cornerStyleMode = prefs.cornerStyleMode,
            layoutDensityMode = prefs.layoutDensityMode
        )

        val style = WidgetPreferencesStore.getColorStyle(appContext)
        val colors = resolveWidgetColors(activePalette, style, prefs.colorblindMode)

        val today = LocalDate.now(ZoneId.systemDefault())
        val todayIso = today.toString()

        val allUserTasks = if (activeUserId > 0) {
            runCatching { dbHelper.getTasksForUser(activeUserId) }.getOrDefault(emptyList())
        } else emptyList()

        val activeTasks = allUserTasks.filter { !it.isDeleted }
        val pendingTasks = activeTasks.filter { !it.isCompleted }
        val rankedPending = pendingTasks.sortedWith(
            compareByDescending<TodoTask> {
                calculateSmartScore(it, pendingTasks, todayIso)
            }.thenBy { if (it.dueDate.isBlank()) "9999-12-31" else it.dueDate }
        )
        val completedToday = activeTasks.count {
            it.isCompleted && (it.completedDate == todayIso || it.dueDate == todayIso)
        }

        val language = AppLanguage.fromCode(prefs.languageCode)
        val strings = stringsForLanguage(language.code)

        return WidgetSnapshotData(
            strings = strings,
            language = language,
            colors = colors,
            allActiveTasks = activeTasks,
            pendingTasksRanked = rankedPending,
            completedTodayCount = completedToday,
            streakDays = prefs.streakDays.coerceAtLeast(1),
            today = today
        )
    }

    fun resolveWidgetColors(
        palette: AppThemePalette,
        style: WidgetColorStyle,
        colorblindMode: ColorblindMode
    ): ResolvedWidgetColors {
        if (style == WidgetColorStyle.SLATE_REFERENCE) {
            return ResolvedWidgetColors(
                containerBg = 0xFF232738.toInt(),
                containerBorder = 0xFF3B425E.toInt(),
                headerText = 0xFFF8FAFC.toInt(),
                secondaryText = 0xFF94A3B8.toInt(),
                gridLine = 0xFF383E56.toInt(),
                addPillBg = 0xFFB9C3F5.toInt(),
                addPillIcon = 0xFF1E2336.toInt(),
                todayBadgeBg = 0xFFB9C3F5.toInt(),
                todayBadgeText = 0xFF1E2336.toInt(),
                primaryAccent = 0xFF5293C8.toInt(),
                isDark = true,
                style = style,
                activePalette = palette,
                colorblindMode = colorblindMode
            )
        }

        val rawCard = palette.cardColor.toArgb()
        val rawBg = palette.bgColor.toArgb()
        val primary = palette.primaryAccent.toArgb()
        val secondary = palette.secondaryAccent.toArgb()
        val textPrimary = palette.textPrimary.toArgb()
        val textSecondary = palette.textSecondary.toArgb()

        val isCrystalMode = style == WidgetColorStyle.CRYSTAL_GLASS || palette.isCrystalline
        val baseContainerBg = if (palette.isDark) {
            blendColors(rawCard, primary, if (isCrystalMode) 0.16f else 0.08f)
        } else {
            blendColors(rawCard, rawBg, if (isCrystalMode) 0.48f else 0.35f)
        }
        val containerBg = if (isCrystalMode) {
            withAlpha(baseContainerBg, if (palette.isDark) 216 else 226)
        } else {
            baseContainerBg
        }
        val border = if (isCrystalMode) {
            blendColors(primary, COLOR_WHITE, if (palette.isDark) 0.35f else 0.18f)
        } else if (palette.isDark) {
            blendColors(containerBg, primary, 0.35f)
        } else {
            blendColors(containerBg, primary, 0.25f)
        }
        val gridLine = if (palette.isDark) {
            withAlpha(textSecondary, 55)
        } else {
            withAlpha(primary, 42)
        }
        val addPillBg = if (palette.isDark) {
            blendColors(primary, COLOR_WHITE, 0.52f)
        } else {
            blendColors(secondary, primary, 0.22f)
        }
        val addPillIcon = if (isColorLight(addPillBg)) 0xFF15192B.toInt() else COLOR_WHITE

        return ResolvedWidgetColors(
            containerBg = containerBg,
            containerBorder = border,
            headerText = textPrimary,
            secondaryText = textSecondary,
            gridLine = gridLine,
            addPillBg = addPillBg,
            addPillIcon = addPillIcon,
            todayBadgeBg = addPillBg,
            todayBadgeText = addPillIcon,
            primaryAccent = primary,
            isDark = palette.isDark,
            style = style,
            activePalette = palette,
            colorblindMode = colorblindMode
        )
    }

    fun resolveTaskPillColor(
        task: TodoTask,
        index: Int,
        colors: ResolvedWidgetColors
    ): Int {
        if (colors.style == WidgetColorStyle.SLATE_REFERENCE) {
            val isDefaultPurple = task.colorHex.equals("#7C3AED", ignoreCase = true) ||
                task.colorHex.equals("#3F51B5", ignoreCase = true)
            return if (isDefaultPurple) {
                referencePillColors[index % referencePillColors.size]
            } else {
                val base = taskAccent(task.colorHex, colors.colorblindMode).toArgb()
                blendColors(base, referencePillColors[index % referencePillColors.size], 0.35f)
            }
        }

        if (colors.style == WidgetColorStyle.MONOCHROME_PALETTE) {
            val factor = when (index % 4) {
                0 -> 0.0f
                1 -> 0.18f
                2 -> 0.30f
                else -> 0.12f
            }
            val target = if (colors.isDark) 0xFF4A90E2.toInt() else COLOR_BLACK
            return softenPillColor(blendColors(colors.primaryAccent, target, factor), colors.isDark)
        }

        // ACTIVE_PALETTE: combina el color de la tarea y el acento de la paleta activa con acabado satinado moderno
        val defaultHex = task.colorHex.equals("#7C3AED", ignoreCase = true)
        val rawTaskColor = if (defaultHex) {
            when (index % 4) {
                0 -> colors.primaryAccent
                1 -> blendColors(colors.primaryAccent, referencePillColors[0], 0.55f)
                2 -> blendColors(colors.primaryAccent, referencePillColors[1], 0.55f)
                else -> blendColors(colors.primaryAccent, referencePillColors[2], 0.50f)
            }
        } else {
            taskAccent(task.colorHex, colors.colorblindMode).toArgb()
        }
        return softenPillColor(rawTaskColor, colors.isDark)
    }

    private fun softenPillColor(color: Int, isDarkTheme: Boolean): Int {
        // Ajusta saturación/brillo para que el texto blanco encima tenga excelente contraste como en la foto de referencia
        return if (isDarkTheme) {
            blendColors(color, 0xFF6B82A8.toInt(), 0.16f)
        } else {
            blendColors(color, 0xFF1E293B.toInt(), 0.10f)
        }
    }

    fun renderContainerBackgroundBitmap(
        widthPx: Int,
        heightPx: Int,
        colors: ResolvedWidgetColors,
        cornerRadiusPx: Float = 48f
    ): Bitmap {
        val w = widthPx.coerceAtLeast(100)
        val h = heightPx.coerceAtLeast(100)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = colors.containerBg
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = colors.containerBorder
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, borderPaint)
        return bmp
    }

    fun renderAddPillButtonBitmap(
        widthPx: Int,
        heightPx: Int,
        colors: ResolvedWidgetColors
    ): Bitmap {
        val w = widthPx.coerceAtLeast(64)
        val h = heightPx.coerceAtLeast(40)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = h / 2f
        val rect = RectF(1f, 1f, w - 1f, h - 1f)

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = colors.addPillBg
        }
        canvas.drawRoundRect(rect, radius, radius, pillPaint)

        val plusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (h * 0.075f).coerceAtLeast(3.2f)
            strokeCap = Paint.Cap.ROUND
            color = colors.addPillIcon
        }
        val cx = w / 2f
        val cy = h / 2f
        val arm = h * 0.21f
        canvas.drawLine(cx - arm, cy, cx + arm, cy, plusPaint)
        canvas.drawLine(cx, cy - arm, cx, cy + arm, plusPaint)
        return bmp
    }

    fun renderTaskPillBackgroundBitmap(
        widthPx: Int,
        heightPx: Int,
        pillColor: Int,
        cornerRadiusPx: Float = 28f
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(1f, 1f, w - 1f, h - 1f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = pillColor
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint)
        return bmp
    }

    /**
     * Renderiza la cuadrícula completa del Calendario Mensual (7 columnas x 5/6 semanas)
     * con encabezados de días en los 24 idiomas, círculo de Hoy y píldoras de color para cada tarea del mes.
     */
    fun renderMonthCalendarGridBitmap(
        snapshot: WidgetSnapshotData,
        visibleMonth: YearMonth,
        widthPx: Int = 840,
        heightPx: Int = 680
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val colors = snapshot.colors

        val weekdayHeaders = weekdayHeadersForLanguage(snapshot.language)
        val headerHeight = 46f
        val colWidth = widthPx / 7f

        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.secondaryText
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        // Encabezados de los 7 días (L M M J V S D / M T W T F S S en los 24 idiomas)
        weekdayHeaders.forEachIndexed { col, dayLabel ->
            val shortHeader = if (dayLabel.length > 3) dayLabel.take(3) else dayLabel
            val cx = col * colWidth + colWidth / 2f
            canvas.drawText(shortHeader, cx, 30f, headerTextPaint)
        }

        val gridLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.gridLine
            strokeWidth = 1.6f
            style = Paint.Style.STROKE
        }

        // Línea horizontal bajo los encabezados de día
        canvas.drawLine(0f, headerHeight, widthPx.toFloat(), headerHeight, gridLinePaint)

        val firstOfMonth = visibleMonth.atDay(1)
        val firstDayOffset = firstOfMonth.dayOfWeek.value - 1 // Lunes = 0 .. Domingo = 6
        val daysInMonth = visibleMonth.lengthOfMonth()
        val totalCells = firstDayOffset + daysInMonth
        val weekRows = ((totalCells + 6) / 7).coerceIn(5, 6)
        val rowHeight = (heightPx - headerHeight) / weekRows.toFloat()

        // Líneas verticales de las 7 columnas
        for (col in 1..6) {
            val x = col * colWidth
            canvas.drawLine(x, headerHeight, x, heightPx.toFloat(), gridLinePaint)
        }

        // Líneas horizontales de las semanas
        for (row in 1 until weekRows) {
            val y = headerHeight + row * rowHeight
            canvas.drawLine(0f, y, widthPx.toFloat(), y, gridLinePaint)
        }

        val dayNumberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val todayBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = colors.todayBadgeBg
        }

        val pillFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }

        val tasksByDate = snapshot.allActiveTasks
            .filter { it.dueDate.isNotBlank() }
            .groupBy { it.dueDate }

        for (row in 0 until weekRows) {
            for (col in 0..6) {
                val cellIndex = row * 7 + col
                val dayOffset = cellIndex - firstDayOffset
                val cellDate = firstOfMonth.plusDays(dayOffset.toLong())
                val isCurrentMonth = cellDate.month == visibleMonth.month
                val isToday = cellDate == snapshot.today

                val cellLeft = col * colWidth
                val cellTop = headerHeight + row * rowHeight
                val cx = cellLeft + colWidth / 2f
                val numberCy = cellTop + 21f

                if (isToday) {
                    val badgeRect = RectF(cx - 19f, numberCy - 15f, cx + 19f, numberCy + 11f)
                    canvas.drawRoundRect(badgeRect, 13f, 13f, todayBadgePaint)
                    dayNumberPaint.color = colors.todayBadgeText
                } else {
                    dayNumberPaint.color = if (isCurrentMonth) {
                        colors.headerText
                    } else {
                        withAlpha(colors.secondaryText, 115)
                    }
                }

                canvas.drawText(cellDate.dayOfMonth.toString(), cx, numberCy + 5f, dayNumberPaint)

                // Píldoras de tareas dentro de la celda del día (hasta 3 píldoras por día)
                val dayTasks = tasksByDate[cellDate.toString()].orEmpty()
                    .sortedWith(compareBy<TodoTask> { it.isCompleted }.thenByDescending { it.priority })

                val maxPills = if (rowHeight >= 115f) 3 else 2
                val pillHeight = 22f
                val pillSpacing = 3.5f
                var pillTop = cellTop + 36f

                dayTasks.take(maxPills).forEachIndexed { idx, task ->
                    if (pillTop + pillHeight <= cellTop + rowHeight - 3f) {
                        val pillColor = resolveTaskPillColor(task, idx + col, colors)
                        pillFillPaint.color = if (task.isCompleted) withAlpha(pillColor, 175) else pillColor
                        val pillRect = RectF(
                            cellLeft + 4f,
                            pillTop,
                            cellLeft + colWidth - 4f,
                            pillTop + pillHeight
                        )
                        canvas.drawRoundRect(pillRect, 7f, 7f, pillFillPaint)

                        val prefix = when {
                            task.isCompleted -> "✓ "
                            task.priority >= 2 -> "⊙ "
                            else -> ""
                        }
                        val rawLabel = "$prefix${task.title}"
                        val clipped = ellipsizeText(rawLabel, pillTextPaint, colWidth - 16f)
                        canvas.drawText(clipped, cellLeft + 8f, pillTop + 16f, pillTextPaint)
                        pillTop += pillHeight + pillSpacing
                    }
                }

                if (dayTasks.size > maxPills && pillTop + 14f <= cellTop + rowHeight) {
                    val morePaint = Paint(headerTextPaint).apply {
                        textSize = 13f
                        color = colors.primaryAccent
                    }
                    canvas.drawText("+${dayTasks.size - maxPills}", cx, pillTop + 11f, morePaint)
                }
            }
        }

        return bmp
    }

    fun formatShortDayHeader(date: LocalDate, languageCode: String): String {
        val locale = localeForLanguageCode(languageCode)
        val formatted = runCatching {
            date.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
        }.getOrDefault(date.toString())
        return formatted.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    fun formatMonthYearHeader(yearMonth: YearMonth, languageCode: String): String {
        val locale = localeForLanguageCode(languageCode)
        val formatted = runCatching {
            yearMonth.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
        }.getOrDefault(yearMonth.toString())
        return formatted.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    fun blendColors(from: Int, to: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        val a = (((from ushr 24) and 0xFF) * inv + ((to ushr 24) and 0xFF) * r).toInt().coerceIn(0, 255)
        val red = (((from ushr 16) and 0xFF) * inv + ((to ushr 16) and 0xFF) * r).toInt().coerceIn(0, 255)
        val green = (((from ushr 8) and 0xFF) * inv + ((to ushr 8) and 0xFF) * r).toInt().coerceIn(0, 255)
        val blue = ((from and 0xFF) * inv + (to and 0xFF) * r).toInt().coerceIn(0, 255)
        return (a shl 24) or (red shl 16) or (green shl 8) or blue
    }

    fun withAlpha(color: Int, alpha: Int): Int {
        val a = alpha.coerceIn(0, 255)
        return (a shl 24) or (color and 0x00FFFFFF)
    }

    private fun isColorLight(color: Int): Boolean {
        val red = (color ushr 16) and 0xFF
        val green = (color ushr 8) and 0xFF
        val blue = color and 0xFF
        val luminance = (0.299 * red + 0.587 * green + 0.114 * blue) / 255.0
        return luminance > 0.58
    }
}
