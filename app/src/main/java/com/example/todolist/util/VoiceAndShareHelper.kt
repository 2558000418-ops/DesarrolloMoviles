package com.example.todolist.util

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import com.example.todolist.model.TaskPriority
import com.example.todolist.model.TodoTask
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

data class ParsedSmartTask(
    val cleanTitle: String,
    val category: String,
    val priority: Int,
    val dueDate: String,
    val time: String,
    val assignee: String = "Solo a mí",
    val hasExplicitDate: Boolean = false,
    val hasExplicitTime: Boolean = false,
    val isDateAmbiguous: Boolean = false,
    val isPriorityAmbiguous: Boolean = false,
    val ambiguityReasons: List<String> = emptyList()
) {
    val hasAmbiguity: Boolean
        get() = isDateAmbiguous || isPriorityAmbiguous || ambiguityReasons.isNotEmpty()
}

object VoiceAndShareHelper {

    private var ttsEngine: TextToSpeech? = null
    private var isTtsReady = false

    fun speakText(context: Context, text: String, languageCode: String = "es") {
        val targetLocale = localeForLanguageCode(languageCode)
        if (ttsEngine == null) {
            ttsEngine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    ttsEngine?.language = targetLocale
                    ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "todolist_tts_utt")
                }
            }
        } else if (isTtsReady) {
            ttsEngine?.language = targetLocale
            ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "todolist_tts_utt")
        }
    }

    fun stopSpeaking() {
        runCatching { ttsEngine?.stop() }
    }

    /**
     * Crea un Intent nativo para reconocimiento de voz (`SpeechToText`).
     */
    fun createSpeechRecognizerIntent(languageCode: String = "es"): Intent {
        val locale = localeForLanguageCode(languageCode)
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Dicta tu tarea (ej: Entregar reporte mañana 16:00 #Universidad !critica)"
            )
        }
    }

    /**
     * Parser NLP Local en 1 línea con soporte para los 24 idiomas de la app y detección de ambigüedades:
     * - Detecta @Responsable, #Categoría (integrada o personalizada), !Prioridad en 24 idiomas,
     *   fechas relativas (hoy, mañana, pasado mañana, próxima semana, YYYY-MM-DD) y horas.
     * - Conserva intacto cualquier texto que no sea un token reconocido.
     * - Marca ambigüedad cuando se detectan múltiples fechas/prioridades en conflicto o una hora sin AM/PM.
     */
    fun parseSmartTaskInput(
        rawText: String,
        referenceDate: LocalDate = LocalDate.now(ZoneId.systemDefault()),
        defaultTime: String = formatTaskTime(LocalTime.now(ZoneId.systemDefault()).hour, LocalTime.now(ZoneId.systemDefault()).minute)
    ): ParsedSmartTask {
        var working = rawText.trim()
        var detectedCategory = "Personal"
        var detectedPriority = TaskPriority.MEDIUM.level
        var detectedDate = referenceDate
        var detectedTime = defaultTime
        var detectedAssignee = "Solo a mí"
        var hasExplicitDate = false
        var hasExplicitTime = false
        var isDateAmbiguous = false
        var isPriorityAmbiguous = false
        val ambiguityReasons = mutableListOf<String>()

        // 0. Detectar @Responsable (ej. @Equipo, @Claudia, @Proyecto_UTNA)
        val assigneeRegex = Regex("(?<!\\S)@([\\p{L}0-9_]+)")
        val assigneeMatch = assigneeRegex.find(working)
        if (assigneeMatch != null) {
            val rawName = assigneeMatch.groupValues[1].replace("_", " ").trim()
            if (rawName.isNotEmpty()) {
                detectedAssignee = rawName.replaceFirstChar { it.uppercase() }
            }
            working = working.removeRange(assigneeMatch.range)
        }

        // 1. Detectar #Categoría integrada (en los 24 idiomas) o categoría personalizada
        val categoryMap = mapOf(
            "#universidad" to "Universidad",
            "#uni" to "Universidad",
            "#university" to "Universidad",
            "#université" to "Universidad",
            "#universitat" to "Universidad",
            "#universität" to "Universidad",
            "#aprendizaje" to "Aprendizaje",
            "#learning" to "Aprendizaje",
            "#estudio" to "Estudio",
            "#study" to "Estudio",
            "#étude" to "Estudio",
            "#etude" to "Estudio",
            "#études" to "Estudio",
            "#estudo" to "Estudio",
            "#studium" to "Estudio",
            "#studio" to "Estudio",
            "#学习" to "Estudio",
            "#學習" to "Estudio",
            "#勉強" to "Estudio",
            "#공부" to "Estudio",
            "#учеба" to "Estudio",
            "#دراسة" to "Estudio",
            "#पढ़ाई" to "Estudio",
            "#eğitim" to "Estudio",
            "#studie" to "Estudio",
            "#nauka" to "Estudio",
            "#studier" to "Estudio",
            "#μελέτη" to "Estudio",
            "#לימודים" to "Estudio",
            "#học" to "Estudio",
            "#เรียน" to "Estudio",
            "#belajar" to "Estudio",
            "#навчання" to "Estudio",
            "#estudi" to "Estudio",
            "#proyecto" to "Proyecto",
            "#project" to "Proyecto",
            "#projet" to "Proyecto",
            "#projeto" to "Proyecto",
            "#projekt" to "Proyecto",
            "#progetto" to "Proyecto",
            "#personal" to "Personal",
            "#personnel" to "Personal",
            "#pessoal" to "Personal",
            "#persönlich" to "Personal",
            "#personale" to "Personal",
            "#个人" to "Personal",
            "#個人" to "Personal",
            "#개인" to "Personal",
            "#личное" to "Personal",
            "#شخصي" to "Personal",
            "#trabajo" to "Trabajo",
            "#work" to "Trabajo",
            "#travail" to "Trabajo",
            "#trabalho" to "Trabajo",
            "#arbeit" to "Trabajo",
            "#lavoro" to "Trabajo",
            "#工作" to "Trabajo",
            "#仕事" to "Trabajo",
            "#업무" to "Trabajo",
            "#работа" to "Trabajo",
            "#عمل" to "Trabajo",
            "#काम" to "Trabajo",
            "#iş" to "Trabajo",
            "#werk" to "Trabajo",
            "#praca" to "Trabajo",
            "#arbete" to "Trabajo",
            "#εργασία" to "Trabajo",
            "#עבודה" to "Trabajo",
            "#công_việc" to "Trabajo",
            "#งาน" to "Trabajo",
            "#kerja" to "Trabajo",
            "#робота" to "Trabajo",
            "#feina" to "Trabajo",
            "#salud" to "Salud",
            "#health" to "Salud",
            "#santé" to "Salud",
            "#sante" to "Salud",
            "#saúde" to "Salud",
            "#gesundheit" to "Salud",
            "#salute" to "Salud",
            "#健康" to "Salud",
            "#건강" to "Salud",
            "#здоровье" to "Salud",
            "#صحة" to "Salud",
            "#urgente" to "Urgente",
            "#urgent" to "Urgente",
            "#hogar" to "Hogar",
            "#home" to "Hogar",
            "#maison" to "Hogar",
            "#casa" to "Hogar",
            "#zuhause" to "Hogar",
            "#familia" to "Familia",
            "#family" to "Familia",
            "#famille" to "Familia",
            "#família" to "Familia",
            "#familie" to "Familia",
            "#famiglia" to "Familia",
            "#finanzas" to "Finanzas",
            "#finance" to "Finanzas",
            "#finances" to "Finanzas",
            "#finanças" to "Finanzas",
            "#finanzen" to "Finanzas",
            "#finanza" to "Finanzas"
        )
        categoryMap.forEach { (token, catName) ->
            val regex = Regex("(?i)(?<!\\S)${Regex.escape(token)}(?![\\p{L}0-9_-])")
            if (regex.containsMatchIn(working)) {
                detectedCategory = catName
                working = working.replace(regex, " ")
            }
        }
        // Un hashtag que no sea una categoría integrada se conserva como categoría personalizada.
        val customCategoryRegex = Regex("(?<!\\S)#([\\p{L}][\\p{L}0-9_-]{0,31})")
        customCategoryRegex.find(working)?.let { match ->
            detectedCategory = match.groupValues[1].replace('_', ' ')
            working = working.removeRange(match.range)
        }

        // 2. Detectar prioridad en los 24 idiomas de la interfaz
        val priorityTokens = listOf(
            Regex("(?i)!(critica|crítica|urgente|critical|urgent|critique|kritisch|critico|crítico|緊急|危急|紧急|긴급|критическая|критично|срочно|عاجل|حرج|अत्यावश्यक|गंभीर|acil|kritik|kritiek|krytyczny|pilne|kritisk|kritiskt|κρίσιμη|επείγον|דחוף|קריטי|khẩn|khẩn_cấp|ด่วน|วิกฤต|kritis|darurat|критична|терміново)(?![\\p{L}])") to TaskPriority.CRITICAL.level,
            Regex("(?i)!(alta|high|élevée|elevee|hoch|高|높음|высокая|عالية|उच्च|yüksek|yuksek|hoog|wysoki|wysoka|hög|hog|υψηλή|גבוהה|cao|สูง|tinggi|висока)(?![\\p{L}])") to TaskPriority.HIGH.level,
            Regex("(?i)!(media|média|medium|moyenne|mittel|中|보통|средняя|متوسطة|मध्यम|orta|gemiddeld|średni|sredni|medel|μεσαία|בינונית|trung_bình|กลาง|sedang|середня|mitjana)(?![\\p{L}])") to TaskPriority.MEDIUM.level,
            Regex("(?i)!(baja|baixa|low|faible|niedrig|bassa|低|낮음|низкая|منخفضة|कम|düşük|dusuk|laag|niski|niska|låg|lag|χαμηλή|נמוכה|thấp|ต่ำ|rendah|низька)(?![\\p{L}])") to TaskPriority.LOW.level
        )
        val matchedPriorityLevels = mutableSetOf<Int>()
        priorityTokens.forEach { (regex, level) ->
            if (regex.containsMatchIn(working)) {
                matchedPriorityLevels += level
                detectedPriority = level
                working = working.replace(regex, " ")
            }
        }
        if (matchedPriorityLevels.size > 1) {
            isPriorityAmbiguous = true
            ambiguityReasons += "Se detectaron varias etiquetas de prioridad en el mismo texto."
        }

        // 3. Fechas explícitas YYYY-MM-DD y fechas relativas en los 24 idiomas
        val matchedDateOffsets = mutableListOf<LocalDate>()

        val isoDateRegex = Regex("\\b(20\\d{2})-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])\\b")
        isoDateRegex.find(working)?.let { match ->
            runCatching { LocalDate.parse(match.value) }.getOrNull()?.let { parsedIso ->
                detectedDate = parsedIso
                hasExplicitDate = true
                matchedDateOffsets += parsedIso
                working = working.removeRange(match.range)
            }
        }

        fun matchAndRemoveDatePhrase(phrases: List<String>): String? {
            for (candidate in phrases) {
                val pattern = if (candidate.any { it.code > 0x2FFF || it in '\u0590'..'\u06FF' || it in '\u0900'..'\u097F' || it in '\u0E00'..'\u0E7F' }) {
                    Regex(Regex.escape(candidate), RegexOption.IGNORE_CASE)
                } else {
                    Regex("(?<![\\p{L}])${Regex.escape(candidate)}(?![\\p{L}])", RegexOption.IGNORE_CASE)
                }
                if (pattern.containsMatchIn(working)) {
                    working = working.replaceFirst(pattern, " ")
                    return candidate
                }
            }
            return null
        }

        val nextWeekPhrases = listOf(
            "próxima semana", "proxima semana", "next week", "semaine prochaine",
            "nächste woche", "naechste woche", "settimana prossima", "下周", "下週", "来週",
            "다음 주", "следующая неделя", "الأسبوع القادم", "अगले सप्ताह", "gelecek hafta",
            "volgende week", "przyszły tydzień", "nästa vecka", "επόμενη εβδομάδα",
            "שבוע הבא", "tuần sau", "สัปดาห์หน้า", "minggu depan", "наступного тижня", "setmana vinent"
        )
        val dayAfterTomorrowPhrases = listOf(
            "pasado mañana", "pasado manana", "day after tomorrow", "après-demain", "apres-demain",
            "depois de amanhã", "depois de amanha", "übermorgen", "uebermorgen", "dopodomani",
            "后天", "後天", "あさって", "明後日", "모레", "послезавтра", "بعد غد",
            "परसों", "öbür gün", "overmorgen", "pojutrze", "i övermorgon", "μεθαύριο",
            "מחרתיים", "ngày kia", "มะรืนนี้", "มะรืน", "lusa", "післязавтра", "demà passat"
        )
        val tomorrowPhrases = listOf(
            "mañana", "manana", "tomorrow", "demain", "amanhã", "amanha", "morgen", "domani",
            "明天", "明日", "내일", "завтра", "غدا", "غدًا", "कल", "yarın", "jutro",
            "i morgen", "imorgon", "αύριο", "מחר", "ngày mai", "พรุ่งนี้", "besok", "demà"
        )
        val todayPhrases = listOf(
            "hoy", "today", "aujourd'hui", "aujourd’hui", "hoje", "heute", "oggi",
            "今天", "今日", "오늘", "сегодня", "اليوم", "आज", "bugün", "vandaag",
            "dzisiaj", "dziś", "idag", "σήμερα", "היום", "hôm nay", "วันนี้", "hari ini", "сьогодні", "avui"
        )

        matchAndRemoveDatePhrase(nextWeekPhrases)?.let {
            val target = referenceDate.plusWeeks(1)
            detectedDate = target
            hasExplicitDate = true
            matchedDateOffsets += target
        }
        matchAndRemoveDatePhrase(dayAfterTomorrowPhrases)?.let {
            val target = referenceDate.plusDays(2)
            detectedDate = target
            hasExplicitDate = true
            matchedDateOffsets += target
        }
        matchAndRemoveDatePhrase(tomorrowPhrases)?.let { matchedPhrase ->
            val target = referenceDate.plusDays(1)
            detectedDate = target
            hasExplicitDate = true
            matchedDateOffsets += target
            if (matchedPhrase == "कल") {
                isDateAmbiguous = true
                ambiguityReasons += "La palabra 'कल' puede referirse a mañana; confirma la fecha deseada."
            }
        }
        matchAndRemoveDatePhrase(todayPhrases)?.let {
            val target = referenceDate
            detectedDate = target
            hasExplicitDate = true
            matchedDateOffsets += target
        }

        if (matchedDateOffsets.distinct().size > 1) {
            isDateAmbiguous = true
            ambiguityReasons += "Se detectaron varias fechas distintas en el mismo texto."
        }

        // 4. Detectar hora (ej. "16:30", "4pm", "4:15pm", "08:00", "9am")
        val timeRegex = Regex("(?i)(?<!\\d)([01]?\\d|2[0-3])(?::([0-5]\\d))?\\s*(am|pm)?(?!\\d)")
        val match = timeRegex.findAll(working).firstOrNull { m ->
            val hasColon = m.groups[2] != null
            val hasAmPm = m.groups[3] != null
            hasColon || hasAmPm
        }
        if (match != null) {
            val rawHourToken = match.groupValues[1]
            val rawHour = rawHourToken.toIntOrNull() ?: 10
            val rawMin = match.groupValues[2].toIntOrNull() ?: 0
            val amPm = match.groupValues[3].lowercase()
            val hasLeadingZero = rawHourToken.length == 2 && rawHourToken.startsWith("0")
            val hour24 = when {
                amPm == "pm" && rawHour < 12 -> rawHour + 12
                amPm == "am" && rawHour == 12 -> 0
                else -> rawHour.coerceIn(0, 23)
            }
            if (amPm.isEmpty() && !hasLeadingZero && rawHour in 1..11) {
                isDateAmbiguous = true
                ambiguityReasons += "La hora '${match.value.trim()}' no especifica AM o PM."
            }
            detectedTime = formatTaskTime(hour24, rawMin.coerceIn(0, 59))
            hasExplicitTime = true
            working = working.removeRange(match.range)
        }

        val cleanTitle = working.replace(Regex("\\s+"), " ").trim()
        return ParsedSmartTask(
            cleanTitle = cleanTitle.ifEmpty { rawText.trim() },
            category = detectedCategory,
            priority = detectedPriority,
            dueDate = detectedDate.toString(),
            time = detectedTime,
            assignee = detectedAssignee,
            hasExplicitDate = hasExplicitDate,
            hasExplicitTime = hasExplicitTime,
            isDateAmbiguous = isDateAmbiguous,
            isPriorityAmbiguous = isPriorityAmbiguous,
            ambiguityReasons = ambiguityReasons
        )
    }

    fun triggerHapticFeedback(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib?.vibrate(VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vib?.vibrate(35L)
                }
            }
        }
    }

    fun shareTaskViaIntent(context: Context, task: TodoTask) {
        val prio = TaskPriority.fromLevel(task.priority)
        val subtasksText = if (task.subtasks.isEmpty()) {
            ""
        } else {
            "\n📋 *Subtareas / Pasos:*\n" + task.subtasks.joinToString("\n") { sub ->
                "${if (sub.isCompleted) "✅" else "⬜"} ${sub.title}"
            }
        }
        val statusText = if (task.isCompleted) "✅ Completada" else "⏳ Pendiente"
        val message = buildString {
            appendLine("📌 *Tarea:* ${task.title}")
            appendLine("👤 *Responsable:* ${task.assignee}")
            appendLine("🏷️ *Categoría:* ${task.category} (${prio.badgeSymbol} Prioridad ${prio.labelEs})")
            appendLine("📅 *Fecha y Hora:* ${task.dueDate.ifBlank { "Sin fecha" }} • ${task.time}")
            appendLine("📊 *Estado:* $statusText")
            if (task.focusMinutes > 0) {
                appendLine("⏱️ *Tiempo de Enfoque Pomodoro:* ${task.focusMinutes} min")
            }
            appendLine("📝 *Notas:* ${task.description}")
            if (subtasksText.isNotEmpty()) {
                append(subtasksText)
            }
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Tarea: ${task.title}")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "Compartir tarea vía...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    fun shareDayAgendaViaIntent(context: Context, dateFormatted: String, dayTasks: List<TodoTask>) {
        val message = buildString {
            appendLine("📅 *Agenda del día: $dateFormatted*")
            if (dayTasks.isEmpty()) {
                appendLine("Sin tareas programadas.")
            } else {
                dayTasks.forEach { t ->
                    val check = if (t.isCompleted) "✅" else "⏳"
                    appendLine("$check [${t.time}] *${t.title}* (${t.category})")
                }
            }
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Agenda $dateFormatted")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "Compartir agenda del día...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    /**
     * Envía todas las tareas activas a otro celular en un solo toque usando el menú nativo de Android
     * (Quick Share, WhatsApp, Bluetooth, Correo o Drive). Si el otro celular lo abre con ToDoList,
     * se importan automáticamente.
     */
    fun shareAllTasksBackupViaIntent(context: Context, userName: String, tasks: List<TodoTask>) {
        val backupPayload = exportTasksBackupString(tasks)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Mis tareas de ToDoList ($userName)")
            putExtra(Intent.EXTRA_TEXT, backupPayload)
        }
        val chooser = Intent.createChooser(sendIntent, "Enviar mis tareas a otro celular...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    fun hashSha256(input: String): String {
        return runCatching {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            bytes.joinToString("") { "%02x".format(Locale.US, it) }
        }.getOrDefault(input)
    }
}
