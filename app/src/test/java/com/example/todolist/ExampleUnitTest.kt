package com.example.todolist

import com.example.todolist.data.local.SyncTombstoneEntity
import com.example.todolist.data.local.TaskEntity
import com.example.todolist.data.local.UserEntity
import com.example.todolist.data.remote.AuthResponse
import com.example.todolist.data.remote.RetrofitClient
import com.example.todolist.data.remote.SecureSyncStore
import com.example.todolist.model.AppLanguage
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.LightSensorThreshold
import com.example.todolist.model.ProximitySensorAction
import com.example.todolist.model.ShakeSecondAction
import com.example.todolist.model.ShakeSensitivity
import com.example.todolist.model.TaskPriority
import com.example.todolist.model.TodoTask
import com.example.todolist.model.calculateSmartScore
import com.example.todolist.model.explainDailySuggestionReason
import com.example.todolist.model.parseAttachmentPaths
import com.example.todolist.model.serializeAttachmentPaths
import com.example.todolist.ui.components.BuiltInUiTranslations
import com.example.todolist.ui.screens.weekdayHeadersForLanguage
import com.example.todolist.ui.theme.AvailableThemes
import com.example.todolist.util.CredentialHasher
import com.example.todolist.util.LightSensorMath
import com.example.todolist.util.ProximitySensorMath
import com.example.todolist.util.ShakeDetectorMath
import com.example.todolist.util.VoiceAndShareHelper
import com.example.todolist.widget.WidgetColorStyle
import com.example.todolist.widget.WidgetThemeAndRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ExampleUnitTest {

    @Test
    fun parseSmartTaskInput_parsesSpanishRelativeDatePriorityCategoryAssigneeAndTime() {
        val today = LocalDate.now(ZoneId.systemDefault())
        val parsed = VoiceAndShareHelper.parseSmartTaskInput(
            "Entregar reporte financiero mañana 4pm #trabajo !alta @Laura"
        )

        assertEquals("Entregar reporte financiero", parsed.cleanTitle)
        assertEquals(today.plusDays(1).toString(), parsed.dueDate)
        assertEquals("04:00 PM", parsed.time)
        assertEquals("Trabajo", parsed.category)
        assertEquals(TaskPriority.HIGH.level, parsed.priority)
        assertEquals("Laura", parsed.assignee)
        assertFalse(parsed.hasAmbiguity)
    }

    @Test
    fun parseSmartTaskInput_supportsMultilingualRelativeDatesAndPreservesUserText() {
        val today = LocalDate.now(ZoneId.systemDefault())
        val tomorrowIso = today.plusDays(1).toString()

        val en = VoiceAndShareHelper.parseSmartTaskInput("Review architecture tomorrow #work !urgent")
        assertEquals("Review architecture", en.cleanTitle)
        assertEquals(tomorrowIso, en.dueDate)
        assertEquals("Trabajo", en.category)
        assertEquals(TaskPriority.CRITICAL.level, en.priority)

        val fr = VoiceAndShareHelper.parseSmartTaskInput("Préparer présentation demain #étude")
        assertEquals("Préparer présentation", fr.cleanTitle)
        assertEquals(tomorrowIso, fr.dueDate)
        assertEquals("Estudio", fr.category)

        val ja = VoiceAndShareHelper.parseSmartTaskInput("クライアント会議 明日 15:30")
        assertEquals("クライアント会議", ja.cleanTitle)
        assertEquals(tomorrowIso, ja.dueDate)
        assertEquals("03:30 PM", ja.time)

        val ar = VoiceAndShareHelper.parseSmartTaskInput("مراجعة الخطة غدا")
        assertEquals("مراجعة الخطة", ar.cleanTitle)
        assertEquals(tomorrowIso, ar.dueDate)
    }

    @Test
    fun parseSmartTaskInput_supportsCustomHashtagCategoriesWithoutLosingTitle() {
        val parsed = VoiceAndShareHelper.parseSmartTaskInput(
            "Estudiar cálculo vectorial hoy #universidad_utna"
        )

        assertEquals("Estudiar cálculo vectorial", parsed.cleanTitle)
        assertEquals("universidad utna", parsed.category)
        assertTrue(parsed.hasExplicitDate)
    }

    @Test
    fun parseSmartTaskInput_flagsAmbiguousDatesTimesAndPriorities() {
        // Dos fechas relativas distintas en la misma entrada -> ambigua
        val conflictingDates = VoiceAndShareHelper.parseSmartTaskInput(
            "Llamar al proveedor hoy mañana #trabajo"
        )
        assertTrue(conflictingDates.isDateAmbiguous)
        assertTrue(conflictingDates.hasAmbiguity)

        // Dos prioridades distintas -> ambigua
        val conflictingPriorities = VoiceAndShareHelper.parseSmartTaskInput(
            "Actualizar servidor !alta !baja"
        )
        assertTrue(conflictingPriorities.isPriorityAmbiguous)
        assertTrue(conflictingPriorities.hasAmbiguity)

        // Hora 1..11 con dos puntos sin AM/PM -> ambigua
        val ambiguousTime = VoiceAndShareHelper.parseSmartTaskInput(
            "Reunión de seguimiento 9:30"
        )
        assertTrue(ambiguousTime.isDateAmbiguous)
        assertTrue(ambiguousTime.hasAmbiguity)

        // En hindi "कल" puede significar ayer o mañana -> ambigua
        val hindiKal = VoiceAndShareHelper.parseSmartTaskInput("डॉक्टर से मिलना कल")
        assertTrue(hindiKal.isDateAmbiguous)
        assertTrue(hindiKal.hasAmbiguity)
    }

    @Test
    fun dailyFocusRanking_prioritizesOverdueAndUnblockingTasksOverBlockedTasks() {
        val todayIso = "2026-11-22"

        val prerequisiteTask = TodoTask(
            id = 10,
            userId = 1,
            title = "Configurar base de datos",
            description = "",
            category = "Trabajo",
            dueDate = todayIso,
            time = "10:00 AM",
            dayIndex = 1,
            colorHex = "#3F51B5",
            isCompleted = false,
            priority = TaskPriority.MEDIUM.level
        )

        val blockedHighPriorityTask = TodoTask(
            id = 11,
            userId = 1,
            title = "Desplegar API en producción",
            description = "",
            category = "Trabajo",
            dueDate = todayIso,
            time = "02:00 PM",
            dayIndex = 1,
            colorHex = "#3F51B5",
            isCompleted = false,
            priority = TaskPriority.CRITICAL.level,
            blockedByTaskId = 10
        )

        val unscheduledTask = TodoTask(
            id = 12,
            userId = 1,
            title = "Organizar notas técnicas",
            description = "",
            category = "Personal",
            dueDate = "",
            time = "12:00 PM",
            dayIndex = 1,
            colorHex = "#3F51B5",
            isCompleted = false,
            priority = TaskPriority.HIGH.level
        )

        val allTasks = listOf(prerequisiteTask, blockedHighPriorityTask, unscheduledTask)

        val prereqScore = calculateSmartScore(prerequisiteTask, allTasks, todayIso)
        val blockedScore = calculateSmartScore(blockedHighPriorityTask, allTasks, todayIso)
        val unscheduledScore = calculateSmartScore(unscheduledTask, allTasks, todayIso)

        assertTrue(
            "La tarea que desbloquea a otra debe puntuar por encima de la tarea bloqueada",
            prereqScore > blockedScore
        )
        assertTrue(
            "Las tareas sin fecha pero de alta prioridad deben tener puntaje positivo",
            unscheduledScore > 0
        )

        val reasonPrereq = explainDailySuggestionReason(prerequisiteTask, allTasks, todayIso)
        assertTrue(reasonPrereq.contains("Desbloquea"))
        val reasonBlocked = explainDailySuggestionReason(blockedHighPriorityTask, allTasks, todayIso)
        assertTrue(reasonBlocked.contains("dependencia"))
    }

    @Test
    fun securityHelpers_validateHttpsOnlyAndCredentialHashing() {
        assertTrue(SecureSyncStore.isValidServerUrl("https://sync.example.com/api"))
        assertTrue(SecureSyncStore.isValidServerUrl("http://10.140.250.218:8080"))
        assertTrue(SecureSyncStore.isValidServerUrl("192.168.1.50:8080"))
        assertTrue(SecureSyncStore.isInsecureHttpUrl("http://10.140.250.218:8080"))
        assertTrue(SecureSyncStore.isInsecureHttpUrl("192.168.1.50:8080"))
        assertFalse(SecureSyncStore.isInsecureHttpUrl("https://sync.example.com/api"))
        assertEquals("http://10.140.250.218:8080", SecureSyncStore.normalizeServerUrl("10.140.250.218"))
        assertFalse(SecureSyncStore.isValidServerUrl(""))

        val hash = CredentialHasher.hash("ClaveSegura#2026")
        assertTrue(CredentialHasher.isEncoded(hash))
        assertTrue(CredentialHasher.verify("ClaveSegura#2026", hash))
        assertFalse(CredentialHasher.verify("ClaveIncorrecta", hash))

        assertEquals("http://10.140.250.218:8080/", RetrofitClient.toRetrofitBaseUrl("10.140.250.218"))
        assertEquals("https://sync.example.com/api/", RetrofitClient.toRetrofitBaseUrl("https://sync.example.com/api"))
        val service1 = RetrofitClient.createService("http://10.140.250.218:8080")
        val service2 = RetrofitClient.createService("10.140.250.218")
        assertTrue(service1 === service2)
        assertEquals("tok123", AuthResponse(token = "tok123").resolveToken())
        assertEquals("acc456", AuthResponse(accessToken = "acc456").resolveToken())

        // Verificar matemática del sensor de movimiento (acelerómetro) y cooldown
        val restG = ShakeDetectorMath.computeGForce(0f, 9.81f, 0f)
        assertFalse(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = restG,
                sensitivity = ShakeSensitivity.MEDIUM,
                nowMillis = 5000L,
                lastTriggerMillis = 0L
            )
        )
        val strongShakeG = ShakeDetectorMath.computeGForce(22f, 18f, 10f)
        assertTrue(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = strongShakeG,
                sensitivity = ShakeSensitivity.MEDIUM,
                nowMillis = 5000L,
                lastTriggerMillis = 0L
            )
        )
        // Cooldown evita disparos duplicados antes de 1250ms
        assertFalse(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = strongShakeG,
                sensitivity = ShakeSensitivity.MEDIUM,
                nowMillis = 5500L,
                lastTriggerMillis = 5000L
            )
        )
        assertEquals(ShakeSecondAction.FILL_QUICK_TASK, ShakeSecondAction.fromCode("fill_quick_task"))
        assertEquals(ShakeSecondAction.AUTO_CREATE_QUICK_TASK, ShakeSecondAction.fromCode("auto_create_quick_task"))
        assertEquals(ShakeSensitivity.HIGH, ShakeSensitivity.fromCode("high"))

        // Verificar histéresis del sensor de luz ambiental (TYPE_LIGHT)
        assertEquals(
            true,
            LightSensorMath.resolveTargetDarkMode(lux = 10f, currentIsDark = false, threshold = LightSensorThreshold.NORMAL)
        )
        assertEquals(
            null,
            LightSensorMath.resolveTargetDarkMode(lux = 60f, currentIsDark = true, threshold = LightSensorThreshold.NORMAL)
        )
        assertEquals(
            false,
            LightSensorMath.resolveTargetDarkMode(lux = 140f, currentIsDark = true, threshold = LightSensorThreshold.NORMAL)
        )

        // Verificar detección del sensor de proximidad (TYPE_PROXIMITY)
        assertTrue(ProximitySensorMath.isNear(distanceCm = 0f, maxRangeCm = 5f))
        assertFalse(ProximitySensorMath.isNear(distanceCm = 5f, maxRangeCm = 5f))
        assertEquals(ProximitySensorAction.TOGGLE_PRIVACY_BLUR, ProximitySensorAction.fromCode("toggle_privacy"))

        // Verificar entidades de Jetpack Room y mapeo a modelos de dominio
        val roomUser = UserEntity(id = 7, name = "Ana", email = "ana@utna.edu.mx", password = hash, themeId = 3)
        assertEquals("ana@utna.edu.mx", roomUser.toUserAccount().email)
        val roomTask = TaskEntity(
            id = 42,
            userId = 7,
            title = "Entrega final Room",
            description = "Verificar DAO y persistencia",
            category = "Universidad",
            dueDate = "2026-12-11",
            time = "11:00 AM",
            dayIndex = 1,
            kanbanStatus = 1
        )
        val domainTask = roomTask.toTodoTask()
        assertEquals(42, domainTask.id)
        assertEquals(1, domainTask.kanbanStatus)
        assertEquals("2026-12-11", domainTask.dueDate)
        val tomb = SyncTombstoneEntity(userId = 7, syncId = "sync-1", deletedAt = 123456L)
        assertEquals("sync-1", tomb.syncId)
    }

    @Test
    fun calendarWeekdayHeaders_supportAll24Languages() {
        assertEquals(24, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val headers = weekdayHeadersForLanguage(lang)
            assertEquals("El idioma ${lang.code} debe tener 7 encabezados de día", 7, headers.size)
            assertTrue(headers.all { it.isNotBlank() })
        }
    }

    @Test
    fun widgetThemeResolver_adaptsToActivePaletteAndStyles() {
        val samplePalette = AvailableThemes.first()
        WidgetColorStyle.entries.forEach { style ->
            val resolved = WidgetThemeAndRenderer.resolveWidgetColors(
                palette = samplePalette,
                style = style,
                colorblindMode = ColorblindMode.NONE
            )
            assertEquals(style, resolved.style)
            assertEquals(samplePalette.id, resolved.activePalette.id)
        }

        val crystallinePalettes = AvailableThemes.filter { it.isCrystalline }
        assertEquals(60, crystallinePalettes.size)
        assertTrue(crystallinePalettes.any { it.familyId == "crystal_ice" && !it.isDark })
        assertTrue(crystallinePalettes.any { it.familyId == "crystal_ice" && it.isDark })
        assertTrue(crystallinePalettes.any { it.familyId == "crystal_aurora" })
        assertTrue(crystallinePalettes.any { it.familyId == "crystal_jade" })

        val serialized = serializeAttachmentPaths(listOf("/data/img1.jpg", "/data/img2.jpg"))
        assertEquals(listOf("/data/img1.jpg", "/data/img2.jpg"), parseAttachmentPaths(serialized))

        // Verificar que las 160 paletas de colores y etiquetas clave con emojis tengan traducción instantánea en los 24 idiomas
        AppLanguage.entries.forEach { lang ->
            AvailableThemes.forEach { palette ->
                val trPalette = BuiltInUiTranslations.translateInstant(palette.name, lang.code)
                assertTrue(
                    "La paleta '${palette.name}' debe traducirse en ${lang.code}",
                    !trPalette.isNullOrBlank()
                )
            }
            listOf(
                "✨ Todo",
                "☁️ Cuenta y Respaldo",
                "🎨 Apariencia y Temas",
                "📱 Widgets e Idioma",
                "♿ Accesibilidad",
                "💎 Cristal oscuro",
                "📋 Por Hacer",
                "🎉 ¡Día Completado en Kairós!",
                "🗑️ Enviada a la papelera",
                "↩ Deshacer"
            ).forEach { phrase ->
                val tr = BuiltInUiTranslations.translateInstant(phrase, lang.code)
                assertTrue(
                    "La frase '$phrase' debe traducirse instantáneamente en ${lang.code}",
                    !tr.isNullOrBlank()
                )
            }
        }
    }
}
