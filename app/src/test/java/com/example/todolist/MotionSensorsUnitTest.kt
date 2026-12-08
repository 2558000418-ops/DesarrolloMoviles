package com.example.todolist

import com.example.todolist.model.LightSensorThreshold
import com.example.todolist.model.ProximitySensorAction
import com.example.todolist.model.ShakeSecondAction
import com.example.todolist.model.ShakeSensitivity
import com.example.todolist.util.LightSensorMath
import com.example.todolist.util.ProximitySensorMath
import com.example.todolist.util.ShakeDetectorMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias dedicadas a los 3 sensores físicos integrados en Kairós:
 * - Acelerómetro (`Sensor.TYPE_ACCELEROMETER`): cálculo de fuerza G, sensibilidad y cooldown.
 * - Sensor de Luz Ambiental (`Sensor.TYPE_LIGHT`): histéresis Modo Oscuro / Modo Claro.
 * - Sensor de Proximidad (`Sensor.TYPE_PROXIMITY`): detección de cercanía y acciones configurables.
 */
class MotionSensorsUnitTest {

    @Test
    fun accelerometer_restGravityDoesNotTriggerShake() {
        val restG = ShakeDetectorMath.computeGForce(0f, 9.81f, 0f)
        assertEquals(1.0f, restG, 0.05f)

        ShakeSensitivity.entries.forEach { sensitivity ->
            assertFalse(
                "En reposo (1G) no debe dispararse el sensor en sensibilidad ${sensitivity.code}",
                ShakeDetectorMath.shouldTriggerShake(
                    gForce = restG,
                    sensitivity = sensitivity,
                    nowMillis = 5_000L,
                    lastTriggerMillis = 0L
                )
            )
        }
    }

    @Test
    fun accelerometer_respectsSensitivityThresholds() {
        // Fuerza moderada (~2.1 G): activa HIGH (1.9G), pero NO MEDIUM (2.4G) ni LOW (3.1G)
        val mediumShakeG = ShakeDetectorMath.computeGForce(18f, 10f, 0f)
        assertTrue(mediumShakeG in 2.0f..2.2f)

        assertTrue(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = mediumShakeG,
                sensitivity = ShakeSensitivity.HIGH,
                nowMillis = 5_000L,
                lastTriggerMillis = 0L
            )
        )
        assertFalse(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = mediumShakeG,
                sensitivity = ShakeSensitivity.MEDIUM,
                nowMillis = 5_000L,
                lastTriggerMillis = 0L
            )
        )
        assertFalse(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = mediumShakeG,
                sensitivity = ShakeSensitivity.LOW,
                nowMillis = 5_000L,
                lastTriggerMillis = 0L
            )
        )

        // Fuerza alta (~3.5 G): activa los 3 niveles
        val strongShakeG = ShakeDetectorMath.computeGForce(26f, 20f, 10f)
        ShakeSensitivity.entries.forEach { sensitivity ->
            assertTrue(
                ShakeDetectorMath.shouldTriggerShake(
                    gForce = strongShakeG,
                    sensitivity = sensitivity,
                    nowMillis = 5_000L,
                    lastTriggerMillis = 0L
                )
            )
        }
    }

    @Test
    fun accelerometer_cooldownPreventsAccidentalDoubleTrigger() {
        val strongShakeG = ShakeDetectorMath.computeGForce(25f, 18f, 10f)

        // Primer disparo válido en t = 10_000 ms
        assertTrue(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = strongShakeG,
                sensitivity = ShakeSensitivity.MEDIUM,
                nowMillis = 10_000L,
                lastTriggerMillis = 0L
            )
        )

        // Antes de 1250 ms (cooldown) debe bloquearse para evitar errores en 1er/2do/3er agitado
        assertFalse(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = strongShakeG,
                sensitivity = ShakeSensitivity.MEDIUM,
                nowMillis = 10_800L,
                lastTriggerMillis = 10_000L
            )
        )

        // Al cumplirse el cooldown (>= 1250 ms), vuelve a permitirse
        assertTrue(
            ShakeDetectorMath.shouldTriggerShake(
                gForce = strongShakeG,
                sensitivity = ShakeSensitivity.MEDIUM,
                nowMillis = 11_250L,
                lastTriggerMillis = 10_000L
            )
        )
    }

    @Test
    fun ambientLightSensor_hysteresisSwitchesDarkAndLightWithoutFlicker() {
        // Umbral NORMAL: darkLux = 35 lx, lightLux = 95 lx
        // 1. Poca luz estando en Modo Claro -> cambia a Modo Oscuro (true)
        assertEquals(
            true,
            LightSensorMath.resolveTargetDarkMode(
                lux = 12f,
                currentIsDark = false,
                threshold = LightSensorThreshold.NORMAL
            )
        )
        // 2. Ya estando en Modo Oscuro con poca luz -> no cambia (null)
        assertNull(
            LightSensorMath.resolveTargetDarkMode(
                lux = 12f,
                currentIsDark = true,
                threshold = LightSensorThreshold.NORMAL
            )
        )
        // 3. Zona de histéresis (entre 35 lx y 95 lx) -> no parpadea (null)
        assertNull(
            LightSensorMath.resolveTargetDarkMode(
                lux = 60f,
                currentIsDark = true,
                threshold = LightSensorThreshold.NORMAL
            )
        )
        assertNull(
            LightSensorMath.resolveTargetDarkMode(
                lux = 60f,
                currentIsDark = false,
                threshold = LightSensorThreshold.NORMAL
            )
        )
        // 4. Mucha luz estando en Modo Oscuro -> cambia a Modo Claro (false)
        assertEquals(
            false,
            LightSensorMath.resolveTargetDarkMode(
                lux = 150f,
                currentIsDark = true,
                threshold = LightSensorThreshold.NORMAL
            )
        )
        // 5. Lecturas inválidas (negativas o NaN) se ignoran con seguridad
        assertNull(LightSensorMath.resolveTargetDarkMode(-5f, false, LightSensorThreshold.NORMAL))
        assertNull(LightSensorMath.resolveTargetDarkMode(Float.NaN, true, LightSensorThreshold.NORMAL))
    }

    @Test
    fun proximitySensor_detectsNearAndFarSafely() {
        // Sensor típico con rango máximo 5 cm
        assertTrue(ProximitySensorMath.isNear(distanceCm = 0f, maxRangeCm = 5f))
        assertTrue(ProximitySensorMath.isNear(distanceCm = 2.5f, maxRangeCm = 5f))
        assertFalse(ProximitySensorMath.isNear(distanceCm = 5f, maxRangeCm = 5f))

        // Sensor binario (0 cm cerca, 1 cm lejos)
        assertTrue(ProximitySensorMath.isNear(distanceCm = 0f, maxRangeCm = 1f))
        assertFalse(ProximitySensorMath.isNear(distanceCm = 1f, maxRangeCm = 1f))

        // Valores inválidos no disparan falsos positivos
        assertFalse(ProximitySensorMath.isNear(distanceCm = -1f, maxRangeCm = 5f))
        assertFalse(ProximitySensorMath.isNear(distanceCm = Float.NaN, maxRangeCm = 5f))
    }

    @Test
    fun sensorPreferenceEnums_fallbackSafelyOnUnknownCodes() {
        assertEquals(ShakeSensitivity.MEDIUM, ShakeSensitivity.fromCode("desconocido"))
        assertEquals(ShakeSensitivity.LOW, ShakeSensitivity.fromCode("low"))

        assertEquals(ShakeSecondAction.FILL_QUICK_TASK, ShakeSecondAction.fromCode("desconocido"))
        assertEquals(ShakeSecondAction.CLOSE_WINDOW, ShakeSecondAction.fromCode("close_window"))

        assertEquals(LightSensorThreshold.NORMAL, LightSensorThreshold.fromCode("desconocido"))
        assertEquals(LightSensorThreshold.SENSITIVE, LightSensorThreshold.fromCode("sensitive"))

        assertEquals(ProximitySensorAction.TOGGLE_PRIVACY_BLUR, ProximitySensorAction.fromCode("desconocido"))
        assertEquals(ProximitySensorAction.TOGGLE_ZEN_FOCUS, ProximitySensorAction.fromCode("toggle_zen"))
    }
}
