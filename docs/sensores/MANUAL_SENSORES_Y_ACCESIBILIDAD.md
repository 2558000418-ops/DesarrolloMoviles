# Manual Técnico de Sensores Físicos y Accesibilidad — Kairós

Este documento detalla el funcionamiento, la arquitectura de ciclo de vida, la validación de disponibilidad de hardware y las opciones de accesibilidad integradas en la aplicación **Kairós**.

---

## 1. Gestión Segura del Ciclo de Vida de los Sensores

Todos los sensores están centralizados en `app/src/main/java/com/example/todolist/util/MotionSensorHelper.kt` y cumplen con buenas prácticas de Android:

- **Detección de hardware disponible:** Antes de registrar cada sensor se valida `SensorManager.getDefaultSensor(...) != null` (`hasAccelerometerSensor`, `hasLightSensor`, `hasProximitySensor`). Si un emulador o dispositivo no cuenta con el sensor físico, la app nunca falla y ofrece botones de prueba en **Configuración → Sensores**.
- **Sin fugas ni consumo en segundo plano:** Cada detector usa `DisposableEffect` + `LifecycleEventObserver` para registrarse únicamente en `Lifecycle.Event.ON_RESUME` y liberarse automáticamente en `Lifecycle.Event.ON_PAUSE` y `onDispose`.
- **Protección contra rebotes:** Incluye *cooldown* temporal (`1250 ms` para acelerómetro, `1000 ms` para proximidad, `2200 ms` para cambios de tema por luz) e histéresis matemática.

---

## 2. Los 3 Sensores Físicos Integrados

### 2.1 Acelerómetro (`Sensor.TYPE_ACCELEROMETER`) — Flujo de 3 Agitados
Calcula la fuerza G normalizada:
$$g = \sqrt{\left(\frac{x}{9.81}\right)^2 + \left(\frac{y}{9.81}\right)^2 + \left(\frac{z}{9.81}\right)^2}$$

El manejo en `MainDashboardContainer.kt` (`handlePhoneShake`) valida el estado actual de la interfaz mediante condicionales `if / else` para evitar ventanas duplicadas o errores:

1. **1er agitado (`if (!showAddSheet)`):** Cierra cualquier modal secundario abierto y despliega la ventana **Nueva Tarea** con confirmación háptica.
2. **2do agitado (`else`, ya dentro de la ventana de tarea):** Ejecuta la segunda acción configurada por el usuario en **Configuración → Sensores**:
   - **Poner tarea rápida en la ventana** *(predeterminada)*: rellena título, notas, categoría, prioridad y subtareas con la plantilla rápida o tarea personalizada elegida.
   - **Guardar tarea rápida al instante**: inserta la tarea en Room y cierra la ventana.
   - **Limpiar formulario de tarea**: reinicia todos los campos.
   - **Cerrar ventana de tarea**: cierra el modal sin guardar.
   - **No hacer nada**: ignora el segundo agitado.
3. **3er agitado (`if (shakeFilledTaskInWindow && newTitle.isNotBlank())`):** Guarda automáticamente la tarea lista en **Jetpack Room**, programa recordatorio si está activo y cierra la ventana.

Sensibilidades configurables: **Suave (`1.9 G`)**, **Normal (`2.4 G`)** y **Fuerte (`3.1 G`)**.

---

### 2.2 Sensor de Luz Ambiental (`Sensor.TYPE_LIGHT`) — Tema Automático
- Muestra la lectura actual en **lux (`lx`)** en tiempo real dentro de **Configuración → Sensores**.
- Utiliza `LightSensorMath.resolveTargetDarkMode(...)` con **histéresis de doble umbral** para evitar parpadeos:
  - **Muy oscuro:** activa Modo Oscuro `<= 15 lx`, vuelve a Claro `>= 45 lx`.
  - **Interior (Normal):** activa Modo Oscuro `<= 35 lx`, vuelve a Claro `>= 95 lx`.
  - **Sensible:** activa Modo Oscuro `<= 80 lx`, vuelve a Claro `>= 180 lx`.

---

### 2.3 Sensor de Proximidad (`Sensor.TYPE_PROXIMITY`) — Privacidad y Enfoque
- Detecta cuando el usuario acerca la mano o cubre la parte superior del teléfono (`ProximitySensorMath.isNear`).
- Muestra en vivo el estado (**Objeto cerca / Cubierto** vs **Despejado**) y permite elegir entre 3 acciones:
  1. **Alternar Modo Privacidad:** Oculta o muestra los títulos de las tareas en vista pública (`privacyBlurMode`).
  2. **Privacidad solo mientras está cubierto:** Oculta los títulos mientras el sensor permanece cubierto y los vuelve a mostrar al retirar la mano.
  3. **Alternar Modo Enfoque Zen:** Cambia entre vista completa y el Top 3 de tareas más urgentes (`zenFocusMode`).

---

## 3. Centro de Accesibilidad (11 Herramientas Persistidas en DataStore)

Accesible desde **Configuración → Accesibilidad** y persistido en `UserPreferencesRepository.kt`:

1. **Modos para Daltonismo (4 filtros):** Protanopía, Deuteranopía, Tritanopía y Acromatopsia (monocromo).
2. **Símbolos geométricos de prioridad:** Distinción por forma (`▽`, `◇`, `▲`, `⚡`) además del color.
3. **Escalado tipográfico:** 5 niveles de tamaño de fuente desde `90%` hasta `145%` (baja visión).
4. **Contraste máximo:** Fuerza nitidez al 100% en textos secundarios y marcos.
5. **Modo Lectura Fácil / Dislexia:** Aumenta espaciado, altura de línea y grosor tipográfico.
6. **Modo Zurdo / Una sola mano:** Traslada el botón flotante `+` al costado izquierdo.
7. **Reducción de movimiento:** Desactiva animaciones intensas para usuarios con fotosensibilidad.
8. **Objetivos táctiles ampliados (`52dp+`):** Botones y casillas más grandes para precisión motora.
9. **Modo Enfoque Zen / TDAH:** Reduce ruido visual mostrando solo las 3 prioridades urgentes.
10. **Respuesta háptica táctil:** Vibración breve de confirmación en acciones y sensores.
11. **Modo Privacidad en vista pública:** Enmascara títulos sensibles en la pantalla de Resumen.
