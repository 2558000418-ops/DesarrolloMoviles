package com.example.todolist.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.todolist.model.LightSensorThreshold
import com.example.todolist.model.ShakeSensitivity
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Motor puro de detección de agitado basado en la fuerza G del acelerómetro.
 * Separado del ciclo de vida de Android para poder probarse con pruebas unitarias.
 */
object ShakeDetectorMath {
    const val DEFAULT_COOLDOWN_MS = 1250L

    /**
     * Calcula la magnitud de fuerza G a partir de los 3 ejes (x, y, z) en m/s².
     */
    fun computeGForce(x: Float, y: Float, z: Float): Float {
        val gX = x / SensorManager.GRAVITY_EARTH
        val gY = y / SensorManager.GRAVITY_EARTH
        val gZ = z / SensorManager.GRAVITY_EARTH
        return sqrt(gX * gX + gY * gY + gZ * gZ)
    }

    /**
     * Evalúa si el pico de fuerza G supera el umbral configurado y respeta el tiempo de enfriamiento (cooldown)
     * para evitar múltiples disparos accidentales en un mismo agitado.
     */
    fun shouldTriggerShake(
        gForce: Float,
        sensitivity: ShakeSensitivity,
        nowMillis: Long,
        lastTriggerMillis: Long,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS
    ): Boolean {
        if (gForce < sensitivity.gForceThreshold) return false
        return (nowMillis - lastTriggerMillis) >= cooldownMs
    }
}

/**
 * Lógica pura con histéresis para el Sensor de Luz Ambiental (`Sensor.TYPE_LIGHT`).
 * Evita parpadeos continuos entre Modo Oscuro y Modo Claro cuando la luz está cerca del umbral.
 */
object LightSensorMath {
    /**
     * Devuelve:
     * - `true` si debe cambiar a Modo Oscuro (`lux <= threshold.darkLux` y actualmente está en Claro)
     * - `false` si debe cambiar a Modo Claro (`lux >= threshold.lightLux` y actualmente está en Oscuro)
     * - `null` si la luz está dentro de la zona de histéresis o ya está en el modo adecuado.
     */
    fun resolveTargetDarkMode(
        lux: Float,
        currentIsDark: Boolean,
        threshold: LightSensorThreshold
    ): Boolean? {
        if (lux.isNaN() || lux < 0f) return null
        return when {
            !currentIsDark && lux <= threshold.darkLux -> true
            currentIsDark && lux >= threshold.lightLux -> false
            else -> null
        }
    }
}

/**
 * Lógica pura para el Sensor de Proximidad (`Sensor.TYPE_PROXIMITY`).
 */
object ProximitySensorMath {
    /**
     * Determina si hay una mano u objeto cerca del sensor superior del teléfono.
     */
    fun isNear(distanceCm: Float, maxRangeCm: Float): Boolean {
        if (distanceCm.isNaN() || distanceCm < 0f) return false
        val safeMax = if (maxRangeCm > 0f) maxRangeCm else 5f
        val nearCutoff = min(4f, safeMax * 0.85f)
        return distanceCm < nearCutoff
    }
}

/**
 * Verifica si el dispositivo cuenta con un acelerómetro físico disponible.
 */
fun hasAccelerometerSensor(context: Context): Boolean {
    val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
    return manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
}

/**
 * Verifica si el dispositivo cuenta con sensor de luz ambiental (`TYPE_LIGHT`).
 */
fun hasLightSensor(context: Context): Boolean {
    val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
    return manager.getDefaultSensor(Sensor.TYPE_LIGHT) != null
}

/**
 * Verifica si el dispositivo cuenta con sensor de proximidad (`TYPE_PROXIMITY`).
 */
fun hasProximitySensor(context: Context): Boolean {
    val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
    return manager.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null
}

/**
 * Emite una vibración corta de confirmación al detectar un agitado del teléfono.
 */
fun triggerShakeHapticFeedback(context: Context, enabled: Boolean) {
    if (!enabled) return
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(70L)
            }
        }
    }
}

/**
 * Observador Composable seguro del acelerómetro del teléfono (`Sensor.TYPE_ACCELEROMETER`).
 * - Solo escucha mientras la pantalla está activa (`ON_RESUME`) y se desconecta en `ON_PAUSE` y `onDispose`
 *   para no consumir batería ni disparar eventos con la app cerrada.
 * - Incluye protección contra errores (`runCatching`) y enfriamiento entre agitados.
 */
@Composable
fun RememberShakeMotionDetector(
    enabled: Boolean,
    sensitivity: ShakeSensitivity,
    onShakeDetected: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnShake by rememberUpdatedState(onShakeDetected)
    val currentSensitivity by rememberUpdatedState(sensitivity)

    DisposableEffect(context, lifecycleOwner, enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose { }
        }

        var lastShakeTimestamp = 0L
        var isRegistered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
                if (event.values.size < 3) return
                val gForce = ShakeDetectorMath.computeGForce(
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2]
                )
                val now = System.currentTimeMillis()
                if (ShakeDetectorMath.shouldTriggerShake(
                        gForce = gForce,
                        sensitivity = currentSensitivity,
                        nowMillis = now,
                        lastTriggerMillis = lastShakeTimestamp
                    )
                ) {
                    lastShakeTimestamp = now
                    runCatching { currentOnShake() }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // No se requiere acción adicional al cambiar la precisión del sensor
            }
        }

        fun register() {
            if (!isRegistered) {
                isRegistered = runCatching {
                    sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                }.getOrDefault(false)
            }
        }

        fun unregister() {
            if (isRegistered) {
                runCatching { sensorManager.unregisterListener(listener) }
                isRegistered = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
}

/**
 * Observador Composable del Sensor de Luz Ambiental (`Sensor.TYPE_LIGHT`).
 * Reporta la lectura en lux mientras la pantalla está activa (`ON_RESUME`) y libera el sensor en `ON_PAUSE`.
 */
@Composable
fun RememberAmbientLightSensor(
    enabled: Boolean,
    onLuxChanged: (Float) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentCallback by rememberUpdatedState(onLuxChanged)

    DisposableEffect(context, lifecycleOwner, enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (sensorManager == null || lightSensor == null) {
            return@DisposableEffect onDispose { }
        }

        var isRegistered = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || event.sensor.type != Sensor.TYPE_LIGHT) return
                if (event.values.isEmpty()) return
                val lux = event.values[0]
                if (!lux.isNaN() && lux >= 0f) {
                    runCatching { currentCallback(lux) }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            if (!isRegistered) {
                isRegistered = runCatching {
                    sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
                }.getOrDefault(false)
            }
        }

        fun unregister() {
            if (isRegistered) {
                runCatching { sensorManager.unregisterListener(listener) }
                isRegistered = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
}

/**
 * Observador Composable del Sensor de Proximidad (`Sensor.TYPE_PROXIMITY`).
 * Detecta cuando el usuario acerca la mano o cubre la parte superior del teléfono.
 */
@Composable
fun RememberProximitySensor(
    enabled: Boolean,
    onProximityChanged: (isNear: Boolean, distanceCm: Float) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentCallback by rememberUpdatedState(onProximityChanged)

    DisposableEffect(context, lifecycleOwner, enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (sensorManager == null || proximitySensor == null) {
            return@DisposableEffect onDispose { }
        }

        val maxRange = proximitySensor.maximumRange
        var isRegistered = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || event.sensor.type != Sensor.TYPE_PROXIMITY) return
                if (event.values.isEmpty()) return
                val dist = event.values[0]
                val near = ProximitySensorMath.isNear(dist, maxRange)
                runCatching { currentCallback(near, dist) }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            if (!isRegistered) {
                isRegistered = runCatching {
                    sensorManager.registerListener(listener, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL)
                }.getOrDefault(false)
            }
        }

        fun unregister() {
            if (isRegistered) {
                runCatching { sensorManager.unregisterListener(listener) }
                isRegistered = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
}
