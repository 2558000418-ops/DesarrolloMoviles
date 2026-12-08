# Historial de cambios y decisiones de ToDoList

## Alcance de este documento

Este historial resume el trabajo realizado en el proyecto durante las conversaciones de mejora. Distingue cambios implementados en el código, análisis y decisiones de producto, y elementos que siguen dependiendo de despliegue externo o validación en dispositivos físicos.

## 1. Revisión inicial y correcciones de experiencia

### Papelera y actualización inmediata

Se analizó el caso en que una tarea se enviaba a la papelera pero seguía apareciendo hasta volver a cargar la pantalla. Se actualizó el estado visible en memoria junto con la persistencia en SQLite y se cancelan los recordatorios de tareas que se eliminan o vacían de la papelera, además de notificar inmediatamente al widget de inicio.

### Idiomas y traducción de interfaz

Se revisaron pantallas con cadenas fijas en español, textos dinámicos y cadenas que mezclaban texto de interfaz con valores de usuario. Se integraron utilidades de traducción de interfaz y plantillas, manteniendo siempre separados dos tipos de texto:

- **Interfaz:** títulos, botones, estados, errores y descripciones, que sí siguen el idioma elegido.
- **Contenido del usuario:** títulos de tareas, nombres de etiquetas personalizadas, notas y nombres propios, que conservan intacto el texto que escribió el usuario.

## 2. Etiquetas, categorías y plantillas

### Personalización de filtros

Se organizó la interfaz para personalizar etiquetas (agregar, renombrar, ordenar y quitar etiquetas) de modo que los filtros predefinidos y los personalizados sean fáciles de encontrar y gestionar.

### Categorías y plantillas rápidas

Se amplió el catálogo con plantillas genéricas para distintos contextos personales, familiares, domésticos, de estudio y trabajo, evitando referencias atadas a una sola institución o proyecto.

## 3. Temas visuales y accesibilidad

Se ampliaron las paletas de colores organizadas por familias de temas claros y oscuros. Se trabajaron modos de visión cromática, contraste, tipografía, movimiento reducido, objetivos táctiles grandes (`48dp+`), enfoque Zen, privacidad visual y soporte RTL con iconos `AutoMirrored`.

## 4. Protección de datos locales y transparencia

Se integraron y mantuvieron medidas técnicas para perfiles que se guardan en el dispositivo:

- Contraseñas y PIN con derivación lenta PBKDF2 y sal (`CredentialHasher`); migración transparente desde formatos locales antiguos al iniciar sesión.
- Retirada de credenciales de demostración predecibles y creación de un perfil local genérico.
- Confirmación antes de eliminar un perfil; borrado de sus tareas y de imágenes locales que ya no se utilizan.
- Desactivación de respaldos automáticos del sistema para los datos locales de la app (`android:allowBackup="false"`).
- Información transparente en Ajustes sobre almacenamiento local, sincronización HTTPS opcional, notificaciones, traducción en el dispositivo, exportaciones y límites del PIN.
- Retirada de flujos de compra y anuncios simulados mientras no haya un proveedor real integrado (`ProStatus.hasProAccess = true` y hoja informativa sin cobros ni temporizadores simulados).

## 5. Sincronización Offline-First entre dispositivos y backend HTTPS

Se completó la arquitectura técnica de sincronización incremental sin conexión primero (Offline-First) entre la app Android y el backend PHP/MySQL de referencia:

- **Migración idempotente a SQLite versión 7 (`TodoDatabaseHelper.kt`):** se añadieron las columnas `sync_id` (UUID), `updated_at` (epoch UTC en milisegundos), `sync_state` (`LOCAL_ONLY`, `PENDING`, `SYNCED`, `ERROR`), `deleted_at` y la tabla `sync_tombstones`, con backfill automático para tareas existentes.
- **Cliente HTTPS y protección con Android Keystore (`TaskSyncClient.kt`):** el token Bearer se cifra con `AES/GCM/NoPadding` en Android Keystore (`SecureSyncStore`), se exige `https://` estrictamente, las peticiones corren en `Dispatchers.IO` con límites de tiempo y tamaño, y las rutas locales de imágenes (`attachmentImagePath`) nunca se envían al servidor.
- **Reconciliación transaccional y cursores:** el cursor remoto solo avanza cuando la transacción SQLite local confirma los cambios recibidos (`applyRemoteSyncBatch`), aplicando la regla determinista de última modificación (`updated_at`).
- **Eliminación remota de cuenta y cierre de sesión (`backend/php/src/Api.php`):** se añadieron `DELETE /v1/account`, `POST /v1/account/delete` y `POST /v1/auth/logout` para revocar tokens y eliminar en una transacción la cuenta remota y todas sus tareas.
- **Estados reales en Ajustes (`SettingsAndPreferencesTab.kt`):** mientras el usuario no configure un servidor HTTPS, la app muestra honestamente el estado *Solo en este dispositivo*. Cuando se vincula un servidor HTTPS, informa *Pendiente*, *Sincronizado*, *Error con opción de Reintentar* o *Sesión vencida*.

## 6. Mejoras de productividad, captura NLP en 24 idiomas y widget

- **Enfoque de hoy explicable (`HomeSummaryTab.kt` y `AppModels.kt`):** recomienda hasta tres tareas usando la zona horaria local (`ZoneId.systemDefault()`), penaliza tareas bloqueadas por dependencias incompletas (`-120`), premia tareas que desbloquean a otras (`+40`), considera tareas sin fecha, explica los motivos combinados (`explainDailySuggestionReason`) y permite reprogramar para hoy u omitir/restaurar sugerencias sin modificar sus fechas límite.
- **Parser NLP en 24 idiomas con detección de ambigüedad (`VoiceAndShareHelper.kt`):** reconoce fechas relativas, prioridades, `#categorías` (incluyendo personalizadas), `@responsables` y horas en los 24 idiomas de la app, conserva intacto el texto del usuario no reconocido y muestra chips de vista previa en vivo junto con un diálogo de confirmación editable cuando detecta fechas, horas o prioridades ambiguas.
- **Compartir texto y atajos del lanzador (`MainActivity.kt` y `HomeSummaryTab.kt`):** el texto recibido por `ACTION_SEND` queda editable antes de guardar, y el atajo de *Nueva tarea* desplaza la lista al inicio y enfoca el campo de captura rápida.
- **Widget de Hoy adaptable (`TodayWidgetProvider.kt` y `widget_today.xml`):** usa colores adaptativos día/noche (`values/colors.xml` y `values-night/colors.xml`), áreas táctiles mínimas de `48dp`, `contentDescription` para lectores de pantalla y refresco automático en cada mutación de tareas, perfil o idioma.

## 7. Documentación del proyecto

- [PLAN_MEJORAS_PRODUCTO.md](PLAN_MEJORAS_PRODUCTO.md): estado actual, arquitectura y criterios de aceptación de las mejoras implementadas.
- [INTEGRACION_BACKEND_HTTP.md](INTEGRACION_BACKEND_HTTP.md): arquitectura HTTP, despliegue PHP/MySQL, autenticación, sincronización offline-first, seguridad y pruebas.

## 8. Verificación realizada

- Se ejecutaron las pruebas unitarias (`:app:testDebugUnitTest`) validando el parser NLP multilingüe, hashtags personalizados, detección de ambigüedades, ordenamiento de sugerencias diarias con dependencias, validación HTTPS y hash de credenciales.
- Se verificó la compilación completa en configuraciones Debug (`:app:assembleDebug`) y Release (`:app:assembleRelease`).

## 9. Pendientes externos antes de publicación en tienda

1. Publicar el backend PHP/MySQL en un dominio con certificado HTTPS válido y probar la sincronización en dos teléfonos físicos conectados a ese servidor.
2. Validar el widget y los accesos directos en distintos lanzadores de dispositivos físicos.
3. Publicar la política de privacidad legal y los datos de contacto del responsable para los mercados de distribución.
