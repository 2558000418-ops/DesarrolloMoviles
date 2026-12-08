# Reporte de Proyecto Final — Aplicación Android TODO List ("Kairós")

**Institución:** Universidad Tecnológica del Norte de Aguascalientes (UTNA)  
**Asignatura:** Desarrollo de Aplicaciones Móviles  
**Docente:** Gerardo Martínez Martínez  
**Fecha de entrega:** Diciembre 2026  
**Repositorio GitHub:** `https://github.com/2558000418-ops/DesarrolloMoviles`

### Integrantes del Equipo y Distribución por Ramas

| Parte | Integrante | Matrícula | Rama(s) asignada(s) | Responsabilidad / Módulo |
| :--- | :--- | :--- | :--- | :--- |
| **1** | **Cyn** | *(Completar)* | `dev/cyn-*` | Base del proyecto, flujo CRUD/Kanban en Compose y documentación general |
| **2** | **Junior** | *(Completar)* | `dev/junior-room` | Persistencia local (Jetpack Room + DataStore), casos de prueba y documentación de datos |
| **3** | **Araceli** | *(Completar)* | `dev/araceli-retrofit` | Cliente HTTP Retrofit 2 + Gson + OkHttp, manejo de errores/seguridad y pruebas de red |
| **4** | **Erick Isaias** | `2558000418` | `feat/kairos-datos-red`, `feat/kairos-sensores-ui`, `feat/kairos-pruebas-evidencias` | 3 sensores físicos (acelerómetro, luz, proximidad), pruebas de sensores, evidencias e integración |

---

## 1. Resumen Ejecutivo

Se diseñó y desarrolló **Kairós**, una aplicación Android nativa para la gestión personal y de equipo de tareas construida con **Kotlin** y **Jetpack Compose (Material 3)**. La aplicación cumple integralmente con los requisitos funcionales y técnicos solicitados: ciclo completo CRUD de tareas con estados **Pendiente, En proceso y Terminada** (Tablero Kanban), recuperación de tareas desde papelera, persistencia local estructurada con **Jetpack Room**, conservación de preferencias de usuario con **Jetpack DataStore**, sincronización de usuarios y tareas mediante **Retrofit 2 + Gson + OkHttp** contra un servidor HTTP propio (`TodoListServer`) e integración funcional de **3 sensores físicos reales** del teléfono (Acelerómetro, Luz Ambiental y Proximidad).

---

## 2. Decisiones de Diseño y Arquitectura

### 2.1 Arquitectura Offline-First por Capas
Para garantizar una experiencia fluida sin bloqueos en la interfaz (0 ms de espera al abrir la app o crear tareas) incluso sin conexión a internet, se separó el proyecto en capas desacopladas:
- **Capa de Dominio (`model/`):** Define entidades de negocio (`TodoTask`, `UserAccount`, `UserPreferencesState`) y enums fuertemente tipados (`TaskPriority`, `TaskRecurrence`, `ShakeSecondAction`, `LightSensorThreshold`, `ProximitySensorAction`).
- **Capa de Persistencia Local (`data/local/` y `data/`):** Implementada con **Jetpack Room 2.8.0** + **KSP 2.3.2** mediante 3 entidades (`UserEntity`, `TaskEntity`, `SyncTombstoneEntity`), 3 DAOs (`UserDao`, `TaskDao`, `SyncTombstoneDao`) y la base singleton `KairosRoomDatabase`. Cada tarea se relaciona con su propietario mediante llave foránea `user_id` (`ON DELETE CASCADE`) y soporta borrado lógico (`is_deleted`) para recuperación en papelera.
- **Capa de Preferencias (`UserPreferencesRepository.kt`):** Utiliza **Android Jetpack DataStore** (`Preferences DataStore`) exponiendo un `Flow` reactivo que persiste tema, modo oscuro, idioma (24 idiomas), 11 ajustes de accesibilidad y la configuración de los 3 sensores.
- **Capa de Red (`data/remote/`):** Implementada con **Retrofit 2.11.0**, **Gson** y **OkHttp 4.12.0** (`TodoListApiService`, `RetrofitClient`, `TaskSyncClient`). Ejecuta peticiones `GET`, `POST` y `DELETE` sobre `Dispatchers.IO` con manejo explícito de errores (`401`, `4xx`, `5xx`, timeouts y ausencia de red) sin cerrar la app ni perder datos locales.
- **Capa de Presentación (`ui/screens/`, `ui/components/`, `ui/theme/`):** Pantallas y componentes reutilizables en Jetpack Compose (Material 3), 160 paletas de color adaptables, estados vacíos claros, confirmaciones para acciones destructivas y 3 widgets de pantalla de inicio.

### 2.2 Diseño del Cliente HTTP y Servidor (`TodoListServer`)
Se desarrolló un servidor HTTP REST autocontenido en Node.js (`TodoListServer`) con SQLite en modo WAL que administra usuarios, tokens Bearer (almacenados como hash SHA-256) y sincronización incremental de tareas por `syncId` con resolución determinista *last-write-wins*. Por seguridad, el panel de administración web solo es visible desde `localhost` y cada usuario en la app solo puede acceder a sus propios datos autenticados.

### 2.3 Diseño de la Integración de Sensores
Se integraron **3 sensores físicos** gestionados con `LifecycleEventObserver` en `MotionSensorHelper.kt` para activarse únicamente en primer plano (`ON_RESUME`) y liberarse en `ON_PAUSE`:
1. **Acelerómetro (`TYPE_ACCELEROMETER`):** Flujo inteligente de 3 agitados con verificación condicional (`if/else`) del estado de la ventana:
   - *1er agitado:* Abre la ventana de Nueva Tarea.
   - *2do agitado:* Al detectar que la ventana ya está abierta, ejecuta la segunda función configurable (por defecto rellena la tarea rápida predeterminada o personalizada).
   - *3er agitado:* Guarda automáticamente la tarea en Room y cierra la ventana.
2. **Sensor de Luz Ambiental (`TYPE_LIGHT`):** Alterna automáticamente entre Modo Oscuro y Modo Claro usando zonas de histéresis en lux (`LightSensorMath`) para evitar cambios continuos o parpadeos.
3. **Sensor de Proximidad (`TYPE_PROXIMITY`):** Al acercar la mano o cubrir la parte superior del dispositivo activa/desactiva el Modo Privacidad (oculta títulos de tareas en público) o el Modo Enfoque Zen.

---

## 3. Dificultades Encontradas y Soluciones Aplicadas

1. **Cambio dinámico de IP en redes Wi-Fi (DHCP):**
   - *Problema:* Al cambiar de día o de red Wi-Fi, el router asignaba una IP distinta a la computadora donde corre el servidor, provocando `ConnectException` desde el teléfono físico.
   - *Solución:* Se implementó descubrimiento automático en red local (**UDP Broadcast** en el puerto `41234`) en el servidor y en `TaskSyncClient.discoverLocalServer()`, añadiendo el botón **Buscar PC (Wi-Fi)** para detectar la IP vigente automáticamente, además de soporte para puente USB (`adb reverse`).
2. **Compatibilidad de Room y KSP con Android Gradle Plugin 9.4.1:**
   - *Problema:* AGP 9 utiliza soporte Kotlin integrado incompatible con `kapt` y con versiones antiguas de KSP.
   - *Solución:* Se configuró **KSP `2.3.2`** junto con **Room `2.8.0`** y migración automática de un solo paso desde datos SQLite previos hacia `kairos_room.db`.
3. **Disparos repetidos o parpadeos en sensores físicos:**
   - *Problema:* Un agitado real produce múltiples lecturas consecutivas encima del umbral de fuerza G, y la luz ambiental fluctuante puede alternar el tema repetidamente.
   - *Solución:* Se incorporó un tiempo de enfriamiento (*cooldown*) de `1250 ms` para el acelerómetro, `1000 ms` para proximidad e histéresis de doble umbral (`darkLux` / `lightLux`) para el sensor de luz, verificados mediante pruebas unitarias.
4. **Restricción de tráfico HTTP sin cifrado en Android 9+:**
   - *Problema:* Android bloquea conexiones a IPs locales `http://` por defecto.
   - *Solución:* Se configuró `network_security_config.xml` permitiendo conexiones locales HTTP e incorporando un aviso visual explícito de seguridad en la UI cuando el usuario ingresa una dirección sin `https://`.

---

## 4. Pruebas y Evidencia de Funcionamiento

Se verificaron escenarios felices y de error tanto con pruebas unitarias automatizadas (`.\gradlew.bat testDebugUnitTest`) como en dispositivo Android físico:
- **Flujo principal (CRUD + Room):** Creación con validación de título obligatorio, cambio de estado (*Por hacer → En proceso → Terminada*), edición completa, borrado a papelera, restauración y persistencia verificada tras cerrar y reabrir la app.
- **Preferencias (DataStore):** Cambio de paleta de color, modo oscuro, idioma y ajustes de sensores conservados tras reinicio.
- **Petición HTTP con Retrofit (caso feliz y caso de error):**
  - *Caso feliz:* Conexión al servidor local por IP (`GET /v1/health`), registro/login (`POST /v1/auth/register`) y subida/sincronización (`POST /v1/sync`).
  - *Caso de error / sin conexión:* Con el servidor apagado o sin Wi-Fi, la app muestra el mensaje descriptivo del fallo de red, conserva el estado consistente y mantiene las tareas guardadas localmente en Room como `PENDING`.
- **Sensores físicos:** Pruebas de los 3 agitados consecutivos, lectura en vivo de lux en el sensor de luz y alternancia de Modo Privacidad con proximidad.

*(Espacio reservado para insertar las capturas de pantalla del dispositivo físico antes de exportar este documento a PDF).*

---

## 5. Mejoras Futuras Posibles

1. **Sincronización automática con `WorkManager`:** Programar sincronizaciones periódicas en segundo plano con restricción de red disponible cuando el dispositivo recupere conexión.
2. **Despliegue en la nube con HTTPS (TLS):** Alojar `TodoListServer` detrás de un proxy inverso con certificado TLS (Let's Encrypt / Render / Railway) para sincronización desde cualquier red móvil sin depender del Wi-Fi local.
3. **Colaboración en tiempo real mediante WebSockets:** Permitir listas compartidas entre varios integrantes del equipo con notificaciones push instantáneas al asignar o completar una tarea.
4. **Pruebas instrumentadas de UI (`Compose UI Test`):** Ampliar la cobertura con pruebas automatizadas de extremo a extremo sobre el emulador.
