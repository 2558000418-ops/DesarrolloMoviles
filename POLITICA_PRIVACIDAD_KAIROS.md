# Política de Privacidad — Kairós: To-Do List y Agenda

**Identificador del paquete (`applicationId`):** `com.kairos.agenda`  
**Última actualización:** Noviembre 2026

## 1. Resumen General (Enfoque Offline-First y Privacidad por Diseño)
**Kairós: To-Do List y Agenda** está diseñada bajo un principio estricto de privacidad local (*Offline-First*). Todas tus tareas, notas, fotografías adjuntas, subtareas, estadísticas de enfoque Pomodoro y preferencias de apariencia se almacenan directamente en el almacenamiento interno privado de tu dispositivo Android (SQLite y Jetpack DataStore).

## 2. Datos que Procesa la Aplicación
1. **Perfiles, Tareas y Notas Locales:**
   - Nombre o alias del perfil, título de actividades, notas descriptivas, categorías, prioridades y fechas programadas.
   - Las contraseñas y códigos PIN locales se protegen mediante derivación criptográfica (`PBKDF2WithHmacSHA256` con sal aleatoria) y nunca se guardan en texto plano.
2. **Imágenes Adjuntas y Foto de Perfil (Opcional):**
   - Cuando eliges una foto de perfil o adjuntas imágenes dentro de las notas de una tarea usando el selector del sistema Android, la aplicación guarda una copia optimizada exclusivamente dentro del directorio privado de la app (`context.filesDir`). No accedemos a tu galería sin tu selección explícita.
3. **Vinculación con Cuenta de Google (Opcional):**
   - Si decides iniciar sesión o vincular tu perfil con Google mediante el selector nativo del sistema Android (`AccountManager`), la aplicación utiliza únicamente tu dirección de correo electrónico para identificar tu perfil y facilitar la sincronización o respaldo de tus tareas.
4. **Sincronización en la Nube y Transferencia entre Dispositivos (Opcional):**
   - La sincronización remota solo se activa si configuras e inicias sesión explícitamente en un servidor de sincronización HTTPS (`TLS`). El token de sesión se cifra con **Android Keystore (`AES/GCM/NoPadding`)**.
   - También puedes transferir o respaldar tus tareas directamente de celular a celular o en archivos `.json` bajo tu total control.
5. **Traducción en el Dispositivo (Google ML Kit):**
   - Cuando seleccionas uno de los 24 idiomas disponibles, la traducción de etiquetas de la interfaz se ejecuta localmente en el dispositivo mediante modelos descargables de Google ML Kit.

## 3. Permisos Utilizados
- `POST_NOTIFICATIONS` y `SCHEDULE_EXACT_ALARM`: Utilizados exclusivamente para enviarte recordatorios locales en la fecha y hora que programes para tus tareas.
- `INTERNET`: Utilizado únicamente cuando activas la sincronización opcional por HTTPS o cuando Google ML Kit descarga un modelo de idioma local.
- `VIBRATE`: Utilizado para la respuesta háptica opcional al completar tareas.

## 4. Compartición de Datos con Terceros y Publicidad
- **Sin venta de datos:** Kairós no vende, alquila ni comparte tus datos personales ni tus tareas con terceros ni redes publicitarias.
- **Sin rastreadores publicitarios:** La aplicación no contiene SDKs de anuncios ni rastreo de comportamiento.

## 5. Retención y Eliminación de Datos (Control Total del Usuario)
- Puedes eliminar cualquier tarea, vaciar la papelera de reciclaje o **eliminar tu perfil completo** en cualquier momento desde la pantalla de perfiles o desde **Configuración → Cuenta y Respaldo**.
- Si utilizas sincronización remota en la nube, dispones del botón **«Eliminar cuenta remota»**, el cual borra de forma permanente tu cuenta y todas tus tareas sincronizadas en el servidor (`DELETE /api/account`).
