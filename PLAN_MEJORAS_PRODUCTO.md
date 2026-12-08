# Plan de mejoras de producto para ToDoList

## Propósito

Hacer que ToDoList sea más útil en el trabajo diario y más fácil de usar que una lista convencional, manteniendo estas características como base:

- Planificación enfocada en lo que se puede hacer hoy.
- Captura rápida desde texto, voz, otras aplicaciones, widget y accesos directos.
- Interfaz accesible y coherente con el idioma elegido.
- Funcionamiento local sin conexión y sincronización entre dispositivos cuando exista un servidor HTTPS publicado.

Este documento distingue el trabajo que ya está en el código de lo que aún depende de infraestructura externa o pruebas en hardware físico.

## Estado actual

### Ya integrado en el proyecto

1. **Sugerencias de enfoque diario ("Tu enfoque de hoy")**
   - La pantalla Inicio recomienda hasta tres tareas pendientes usando `ZoneId.systemDefault()`.
   - Ordena las tareas según vencimiento, prioridad, fijación, tareas sin fecha y dependencias (`calculateSmartScore`), penalizando tareas bloqueadas por otra tarea incompleta (`-120`) y premiando tareas que desbloquean a otras (`+40`).
   - Explica de forma combinada y legible por qué recomienda cada una (`explainDailySuggestionReason`).
   - Permite reprogramar una sugerencia para hoy, omitir una sugerencia por hoy sin alterar su fecha real y restaurar las sugerencias omitidas.

2. **Captura rápida y parser NLP en 24 idiomas**
   - La app recibe texto compartido (`ACTION_SEND`) desde otras aplicaciones Android y lo deja editable antes de crear la tarea.
   - El acceso por voz sigue usando el reconocimiento de voz del dispositivo.
   - El analizador (`VoiceAndShareHelper.parseSmartTaskInput`) entiende fechas relativas (`hoy`, `mañana`, `pasado mañana`, `próxima semana`) y prioridades en los 24 idiomas soportados, además de categorías con `#hashtags` (predefinidas o personalizadas), responsables con `@colaborador` y horas (`24h` o `AM/PM`), sin eliminar texto del usuario que no corresponda a un token reconocido.
   - Muestra una vista previa en vivo debajo del campo de captura rápida y abre un diálogo de confirmación editable cuando detecta ambigüedad en fecha, hora o prioridad (o cuando el usuario pulsa *Ajustar antes de crear*).

3. **Widget y accesos directos**
   - El widget (`TodayWidgetProvider`) muestra tareas pendientes del perfil activo ordenadas por relevancia diaria (`calculateSmartScore`), un conteo y botones de al menos `48dp` para abrir Inicio o redactar una tarea.
   - Soporta colores adaptativos para modo claro y modo oscuro (`res/values/colors.xml` y `res/values-night/colors.xml`), descripciones para lector de pantalla (`contentDescription`) y truncamiento seguro de textos largos.
   - El widget se actualiza al crear, completar, eliminar, restaurar, vaciar papelera, reprogramar tareas, cambiar de perfil/idioma o recibir eventos de cambio de fecha/zona horaria/idioma del sistema.
   - El acceso directo de nueva tarea abre Inicio, desplaza la lista al inicio y enfoca el campo de captura rápida.

4. **Accesibilidad y soporte RTL**
   - Las sugerencias y botones del widget tienen etiquetas para lectores de pantalla y áreas táctiles de al menos `48dp`.
   - Se migraron los iconos direccionales a sus variantes `Icons.AutoMirrored.Filled.*` para soporte RTL limpio.
   - Los controles de interfaz siguen el idioma seleccionado sin traducir ni alterar el contenido escrito por el usuario.

5. **Arquitectura de sincronización Offline-First (SQLite v7 + Cliente HTTPS + Eliminación remota)**
   - **SQLite versión 7 (`TodoDatabaseHelper.kt`):** migración idempotente con columnas `sync_id` (UUID estable), `updated_at` (epoch UTC ms), `sync_state` (`LOCAL_ONLY`, `PENDING`, `SYNCED`, `ERROR`), `deleted_at` y tabla `sync_tombstones`, con backfill automático para tareas existentes.
   - **Cliente HTTPS (`TaskSyncClient.kt`) y Keystore (`SecureSyncStore`):** exige `https://`, cifra el token Bearer con Android Keystore (`AES/GCM/NoPadding`), sincroniza lotes incrementales con cursor (`POST /v1/sync`), omite rutas locales de fotos (`attachmentImagePath`) por privacidad y soporta cierre de sesión remoto (`POST /v1/auth/logout`) y eliminación permanente de cuenta remota (`DELETE /v1/account`).
   - **Interfaz honesta en Ajustes (`SettingsAndPreferencesTab.kt`):** muestra por defecto el estado real *Solo en este dispositivo* cuando no hay servidor HTTPS configurado, y *Pendiente*, *Sincronizado*, *Error con opción de Reintentar* o *Sesión vencida* cuando el usuario vincula un servidor HTTPS.
   - **Backend PHP (`backend/php/src/Api.php`):** incluye `DELETE /v1/account`, `POST /v1/account/delete` y `POST /v1/auth/logout` con borrado transaccional de cuenta, tareas y tokens.

6. **Pruebas unitarias y compilación**
   - Se añadieron pruebas unitarias en `app/src/test/java/com/example/todolist/ExampleUnitTest.kt` para fechas relativas multilingües, prioridades, hashtags personalizados, detección de ambigüedad, ordenamiento de recomendaciones diarias con dependencias, validación HTTPS y hash PBKDF2 de credenciales.

### Pendiente (Dependencias externas y validación física)

- Publicar el backend PHP/MySQL en un dominio real con certificado TLS/HTTPS y probar la sincronización extremo a extremo entre dos teléfonos físicos.
- Validar visualmente el widget y los accesos directos en distintos lanzadores de fabricantes (Pixel Launcher, One UI, MIUI, etc.).
- Publicar la política de privacidad externa con los datos legales del responsable antes de distribuir en tiendas.

## Cómo está organizada la solución

| Área | Archivo o ubicación | Responsabilidad |
|---|---|---|
| Inicio y sugerencias | `app/src/main/java/com/example/todolist/ui/screens/HomeSummaryTab.kt` | Presentar las recomendaciones explicables, vista previa NLP, diálogo de confirmación ante ambigüedad y omisión de sugerencias. |
| Modelo y ranking inteligente | `app/src/main/java/com/example/todolist/model/AppModels.kt` | Definir `TodoTask`, `TaskSyncState`, `calculateSmartScore` y `explainDailySuggestionReason`. |
| Flujo de pantalla principal | `app/src/main/java/com/example/todolist/ui/screens/MainDashboardContainer.kt` | Pasar acciones y datos entre Inicio, Tareas, Calendario, Ajustes y la actividad principal. |
| Intents y navegación | `app/src/main/java/com/example/todolist/MainActivity.kt` | Recibir texto compartido, abrir una pestaña solicitada, refrescar el widget en cada mutación y publicar accesos directos traducidos. |
| Parser de captura | `app/src/main/java/com/example/todolist/util/VoiceAndShareHelper.kt` | Extraer fecha, hora, prioridad, `@responsable` y `#categoría` en 24 idiomas y detectar ambigüedades. |
| Widget | `app/src/main/java/com/example/todolist/widget/TodayWidgetProvider.kt` | Leer el perfil activo, ordenar tareas con `calculateSmartScore` y actualizar la vista de inicio de Android. |
| Diseño y colores del widget | `app/src/main/res/layout/widget_today.xml`, `app/src/main/res/values/colors.xml`, `app/src/main/res/values-night/colors.xml` | Diseño accesible con contraste día/noche y botones de 48dp+. |
| Persistencia local y cola sync | `app/src/main/java/com/example/todolist/data/TodoDatabaseHelper.kt` | SQLite v7 con `sync_id`, `updated_at`, `sync_state`, `deleted_at`, `sync_tombstones` y reconciliación por lotes. |
| Cliente HTTPS y Keystore | `app/src/main/java/com/example/todolist/data/remote/TaskSyncClient.kt` | Sincronización incremental HTTPS, cifrado de token en Android Keystore, logout y eliminación remota de cuenta. |
| Backend de sincronización | `backend/php/src/Api.php` | API PHP/MySQL con registro, login, logout, eliminación de cuenta (`DELETE /v1/account`) y sincronización incremental (`POST /v1/sync`). |
| Pruebas unitarias | `app/src/test/java/com/example/todolist/ExampleUnitTest.kt` | Verificación automatizada del parser NLP, detección de ambigüedad, ranking diario y utilidades de seguridad. |
