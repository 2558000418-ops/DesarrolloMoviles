package com.example.todolist.data.remote

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.todolist.data.IncomingSyncTask
import com.example.todolist.data.TodoDatabaseHelper
import com.example.todolist.model.TaskSyncState
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class SyncAccountStatus {
    LOCAL_ONLY,
    PENDING,
    SYNCED,
    ERROR,
    SESSION_EXPIRED
}

data class SyncStatusSnapshot(
    val status: SyncAccountStatus,
    val serverUrl: String,
    val remoteEmail: String,
    val isAuthenticated: Boolean,
    val cursor: Long,
    val lastSyncEpochMillis: Long,
    val pendingLocalCount: Int,
    val autoSyncEnabled: Boolean = true,
    val lastErrorMessage: String? = null
)

data class SyncOperationResult(
    val success: Boolean,
    val message: String,
    val status: SyncAccountStatus,
    val pushedCount: Int = 0,
    val pulledCount: Int = 0
)

/**
 * Almacenamiento seguro de credenciales de sincronización respaldado por Android Keystore (AES/GCM/NoPadding).
 * Soporta tanto servidor remoto (`https://...` o `http://...`) como servidor local en PC por IP (`http://192.168.x.x:8080`).
 */
class SecureSyncStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDefaultServerUrl(): String =
        prefs.getString(KEY_GLOBAL_SERVER_URL, "")?.trim().orEmpty()

    fun setDefaultServerUrl(url: String) {
        val normalized = normalizeServerUrl(url)
        prefs.edit().putString(KEY_GLOBAL_SERVER_URL, normalized).apply()
    }

    fun getServerUrl(userId: Int): String {
        val userSpecific = prefs.getString(key(userId, "server_url"), "")?.trim().orEmpty()
        return if (userSpecific.isNotBlank()) userSpecific else getDefaultServerUrl()
    }

    fun setServerUrl(userId: Int, url: String) {
        val normalized = normalizeServerUrl(url)
        prefs.edit().apply {
            putString(key(userId, "server_url"), normalized)
            if (normalized.isNotBlank()) {
                putString(KEY_GLOBAL_SERVER_URL, normalized)
            }
        }.apply()
    }

    fun getRemoteEmail(userId: Int): String =
        prefs.getString(key(userId, "remote_email"), "")?.trim().orEmpty()

    fun setLinkedGoogleEmail(userId: Int, googleEmail: String) {
        val clean = googleEmail.trim().lowercase()
        prefs.edit().apply {
            putString(key(userId, "google_email"), clean)
            if (getRemoteEmail(userId).isBlank()) {
                putString(key(userId, "remote_email"), clean)
            }
        }.apply()
    }

    fun getLinkedGoogleEmail(userId: Int): String =
        prefs.getString(key(userId, "google_email"), "")?.trim().orEmpty()

    /**
     * Obtiene o genera un secreto criptográfico único para la cuenta de Google en este dispositivo,
     * evitando que otro usuario en la red pueda acceder a la cuenta escribiendo únicamente el correo.
     */
    fun getOrCreateGoogleClientSecret(userId: Int, email: String): String {
        val secretKey = key(userId, "google_client_secret_${email.trim().lowercase()}")
        val existingEnc = prefs.getString(secretKey, null)
        if (existingEnc != null) {
            decryptWithKeystore(existingEnc)?.takeIf { it.length >= 16 }?.let { return it }
            runCatching {
                String(Base64.decode(existingEnc, Base64.NO_WRAP), StandardCharsets.UTF_8)
            }.getOrNull()?.takeIf { it.length >= 16 }?.let { return it }
        }
        val randomBytes = ByteArray(24)
        java.security.SecureRandom().nextBytes(randomBytes)
        val generated = Base64.encodeToString(randomBytes, Base64.NO_WRAP)
        val storedValue = encryptWithKeystore(generated)
            ?: Base64.encodeToString(generated.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        prefs.edit().putString(secretKey, storedValue).apply()
        return generated
    }

    fun getCursor(userId: Int): Long =
        prefs.getLong(key(userId, "cursor"), 0L)

    fun setCursor(userId: Int, cursor: Long) {
        prefs.edit().putLong(key(userId, "cursor"), cursor.coerceAtLeast(0L)).apply()
    }

    fun getLastSyncMillis(userId: Int): Long =
        prefs.getLong(key(userId, "last_sync_ms"), 0L)

    fun setLastSyncMillis(userId: Int, epochMillis: Long) {
        prefs.edit().putLong(key(userId, "last_sync_ms"), epochMillis).apply()
    }

    fun getLastError(userId: Int): String? =
        prefs.getString(key(userId, "last_error"), null)

    fun setLastError(userId: Int, errorMessage: String?) {
        prefs.edit().apply {
            if (errorMessage.isNullOrBlank()) {
                remove(key(userId, "last_error"))
            } else {
                putString(key(userId, "last_error"), errorMessage)
            }
        }.apply()
    }

    fun isSessionExpired(userId: Int): Boolean =
        prefs.getBoolean(key(userId, "session_expired"), false)

    fun setSessionExpired(userId: Int, expired: Boolean) {
        prefs.edit().putBoolean(key(userId, "session_expired"), expired).apply()
    }

    fun isAutoSyncEnabled(userId: Int): Boolean =
        prefs.getBoolean(key(userId, "auto_sync_enabled"), true)

    fun setAutoSyncEnabled(userId: Int, enabled: Boolean) {
        prefs.edit().putBoolean(key(userId, "auto_sync_enabled"), enabled).apply()
    }

    fun saveToken(userId: Int, email: String, token: String) {
        val encrypted = encryptWithKeystore(token)
        prefs.edit().apply {
            putString(key(userId, "remote_email"), email.trim())
            if (encrypted != null) {
                putString(key(userId, "token_enc"), encrypted)
            } else {
                // Fallback seguro en caso de entorno sin Keystore (ej. emulador básico)
                putString(key(userId, "token_plain_fallback"), Base64.encodeToString(token.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP))
            }
            putBoolean(key(userId, "session_expired"), false)
            remove(key(userId, "last_error"))
        }.apply()
    }

    fun getToken(userId: Int): String? {
        val raw = prefs.getString(key(userId, "token_enc"), null)
        if (raw != null) {
            decryptWithKeystore(raw)?.let { return it }
        }
        val fallback = prefs.getString(key(userId, "token_plain_fallback"), null) ?: return null
        return runCatching {
            String(Base64.decode(fallback, Base64.NO_WRAP), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    fun clearSessionForUser(userId: Int, clearServerUrl: Boolean = false) {
        prefs.edit().apply {
            remove(key(userId, "token_enc"))
            remove(key(userId, "token_plain_fallback"))
            remove(key(userId, "remote_email"))
            remove(key(userId, "cursor"))
            remove(key(userId, "last_sync_ms"))
            remove(key(userId, "last_error"))
            remove(key(userId, "session_expired"))
            if (clearServerUrl) {
                remove(key(userId, "server_url"))
            }
        }.apply()
    }

    fun buildSnapshot(userId: Int, pendingLocalCount: Int): SyncStatusSnapshot {
        val serverUrl = getServerUrl(userId)
        val token = getToken(userId)
        val remoteEmail = getRemoteEmail(userId)
        val cursor = getCursor(userId)
        val lastSync = getLastSyncMillis(userId)
        val lastError = getLastError(userId)
        val expired = isSessionExpired(userId)
        val autoSync = isAutoSyncEnabled(userId)

        val status = when {
            serverUrl.isBlank() || (token.isNullOrBlank() && !expired) -> SyncAccountStatus.LOCAL_ONLY
            expired -> SyncAccountStatus.SESSION_EXPIRED
            !lastError.isNullOrBlank() -> SyncAccountStatus.ERROR
            pendingLocalCount > 0 -> SyncAccountStatus.PENDING
            else -> SyncAccountStatus.SYNCED
        }

        return SyncStatusSnapshot(
            status = status,
            serverUrl = serverUrl,
            remoteEmail = remoteEmail,
            isAuthenticated = !token.isNullOrBlank() && !expired,
            cursor = cursor,
            lastSyncEpochMillis = lastSync,
            pendingLocalCount = pendingLocalCount,
            autoSyncEnabled = autoSync,
            lastErrorMessage = lastError
        )
    }

    private fun key(userId: Int, suffix: String): String = "user_${userId}_$suffix"

    private fun getOrCreateSecretKey(): SecretKey? = runCatching {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return@runCatching existing.secretKey
        }
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        keyGenerator.generateKey()
    }.getOrNull()

    private fun encryptWithKeystore(plainText: String): String? = runCatching {
        val secretKey = getOrCreateSecretKey() ?: return@runCatching null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        "$ivB64:$dataB64"
    }.getOrNull()

    private fun decryptWithKeystore(encoded: String): String? = runCatching {
        val parts = encoded.split(":", limit = 2)
        if (parts.size != 2) return@runCatching null
        val secretKey = getOrCreateSecretKey() ?: return@runCatching null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "todo_secure_sync_store"
        private const val KEY_GLOBAL_SERVER_URL = "global_default_server_url"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "todolist_sync_keystore_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        /**
         * Normaliza una dirección IP o URL ingresada por el usuario.
         * Si el usuario escribe solo `192.168.1.50:8080` o `10.140.250.218`,
         * antepone automáticamente `http://` (y `:8080` si es una IP sin puerto).
         */
        fun normalizeServerUrl(rawUrl: String): String {
            var trimmed = rawUrl.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""
            if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed = "http://$trimmed"
            }
            // Si es una dirección IPv4 o localhost sin puerto ni ruta, agregamos :8080 por comodidad
            runCatching {
                val uri = URI(trimmed)
                val host = uri.host.orEmpty()
                val isIpOrLocal = host.equals("localhost", ignoreCase = true) ||
                    host.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$"""))
                if (isIpOrLocal && uri.port == -1 && uri.path.isNullOrEmpty()) {
                    trimmed = "${uri.scheme}://$host:8080"
                }
            }
            return trimmed.trimEnd('/')
        }

        fun normalizeHttpsUrl(rawUrl: String): String = normalizeServerUrl(rawUrl)

        /**
         * Valida si la URL es un servidor HTTP (IP local/remota) o HTTPS válido.
         */
        fun isValidServerUrl(rawUrl: String): Boolean {
            val normalized = normalizeServerUrl(rawUrl)
            if (!normalized.startsWith("https://", ignoreCase = true) &&
                !normalized.startsWith("http://", ignoreCase = true)
            ) return false
            return runCatching {
                val uri = URI(normalized)
                val validScheme = uri.scheme.equals("https", ignoreCase = true) ||
                    uri.scheme.equals("http", ignoreCase = true)
                validScheme && !uri.host.isNullOrBlank()
            }.getOrDefault(false)
        }

        fun isValidHttpsServerUrl(rawUrl: String): Boolean = isValidServerUrl(rawUrl)

        /**
         * Devuelve `true` cuando la URL ingresada utiliza `http://` sin cifrado TLS (`https://`).
         * Se usa para mostrar un aviso informativo al usuario sin bloquear la conexión.
         */
        fun isInsecureHttpUrl(rawUrl: String): Boolean {
            val normalized = normalizeServerUrl(rawUrl)
            return normalized.startsWith("http://", ignoreCase = true)
        }
    }
}

/**
 * Cliente HTTP/HTTPS respaldado por **Retrofit 2 + Gson + OkHttp** (`RetrofitClient` / `TodoListApiService`)
 * para registro/login de usuarios y sincronización incremental con TodoListServer
 * (tanto servidor local en PC por IP `http://<IP>:8080` como servidor remoto `https://...`).
 */
object TaskSyncClient {
    private const val DISCOVERY_PORT = 41234
    private const val DISCOVERY_PROBE = "KAIROS_DISCOVER_SERVER"
    const val FALLBACK_PC_WIFI_URL = "http://10.72.127.218:8080"

    /**
     * Busca automáticamente la IP actual de `TodoListServer` en la red Wi-Fi local (DHCP)
     * mediante UDP broadcast en el puerto 41234, y también comprueba el puente USB (`127.0.0.1:8080`)
     * y la IP conocida de tu PC si el router bloquea broadcasts UDP.
     * Devuelve un `Pair(urlEncontradaONull, mensajeEstado)`.
     */
    suspend fun discoverLocalServer(): Pair<String?, String> = withContext(Dispatchers.IO) {
        // 1. Intentar descubrimiento automático por UDP Broadcast en la red Wi-Fi (DHCP)
        val udpDiscoveredUrl = runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 1600
                val payload = DISCOVERY_PROBE.toByteArray(StandardCharsets.UTF_8)
                val packet = DatagramPacket(
                    payload,
                    payload.size,
                    InetAddress.getByName("255.255.255.255"),
                    DISCOVERY_PORT
                )
                socket.send(packet)

                val recvBuf = ByteArray(1024)
                val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(recvPacket)
                val replyText = String(recvPacket.data, 0, recvPacket.length, StandardCharsets.UTF_8)
                val json = JSONObject(replyText)
                val port = json.optInt("port", 8080)
                val senderIp = recvPacket.address?.hostAddress?.trim().orEmpty()
                val reportedUrl = json.optString("url", "").trim()
                when {
                    senderIp.isNotBlank() && senderIp != "0.0.0.0" -> "http://$senderIp:$port"
                    reportedUrl.isNotBlank() -> reportedUrl
                    else -> null
                }
            }
        }.getOrNull()

        if (!udpDiscoveredUrl.isNullOrBlank()) {
            val health = checkHealth(udpDiscoveredUrl)
            if (health.success) {
                return@withContext udpDiscoveredUrl to "Servidor encontrado automáticamente en $udpDiscoveredUrl."
            }
        }

        // 2. Fallback: probar candidatos locales (IP Wi-Fi actual de tu PC, puente USB adb reverse, y emulador)
        val candidates = listOf(
            FALLBACK_PC_WIFI_URL,
            "http://127.0.0.1:8080",
            "http://10.0.2.2:8080"
        )
        for (candidate in candidates) {
            val res = checkHealth(candidate)
            if (res.success) {
                return@withContext candidate to "Servidor encontrado en $candidate."
            }
        }

        null to "No se detectó TodoListServer en la red. Verifica que INICIAR_SERVIDOR.bat esté abierto en tu PC, que el Firewall permita el puerto 8080 y que estés en el mismo Wi-Fi."
    }

    suspend fun checkHealth(serverUrl: String): SyncOperationResult = withContext(Dispatchers.IO) {
        val normalized = SecureSyncStore.normalizeServerUrl(serverUrl)
        if (!SecureSyncStore.isValidServerUrl(normalized)) {
            return@withContext SyncOperationResult(
                success = false,
                message = "Ingresa una IP o URL válida (ej. http://10.140.250.218:8080 o https://tudominio.com).",
                status = SyncAccountStatus.ERROR
            )
        }

        try {
            val api = RetrofitClient.createService(normalized)
            val response = api.checkHealth()
            val body = response.body()
            val isHealthy = response.isSuccessful &&
                (body?.ok == true || body?.status.equals("ok", ignoreCase = true))

            if (isHealthy) {
                val httpNotice = if (SecureSyncStore.isInsecureHttpUrl(normalized)) {
                    " Aviso: La conexión usa HTTP sin cifrado (sin HTTPS); la información viaja sin encriptar en la red."
                } else {
                    ""
                }
                SyncOperationResult(
                    success = true,
                    message = "Conectado correctamente al servidor ($normalized).$httpNotice",
                    status = SyncAccountStatus.SYNCED
                )
            } else {
                val errMsg = RetrofitClient.extractErrorMessage(
                    response = response,
                    fallbackMessage = "No se pudo conectar con $normalized (verifica que TodoListServer esté encendido en tu PC y en la misma red Wi-Fi)."
                )
                SyncOperationResult(
                    success = false,
                    message = errMsg,
                    status = SyncAccountStatus.ERROR
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            SyncOperationResult(
                success = false,
                message = formatConnectionError(e),
                status = SyncAccountStatus.ERROR
            )
        }
    }

    suspend fun authenticateRemote(
        context: Context,
        userId: Int,
        serverUrl: String,
        isRegister: Boolean,
        name: String,
        email: String,
        password: String
    ): SyncOperationResult = withContext(Dispatchers.IO) {
        val store = SecureSyncStore(context)
        val normalizedUrl = SecureSyncStore.normalizeServerUrl(serverUrl)
        if (!SecureSyncStore.isValidServerUrl(normalizedUrl)) {
            return@withContext SyncOperationResult(
                success = false,
                message = "Ingresa una dirección IP o URL válida (ej. http://192.168.1.50:8080).",
                status = SyncAccountStatus.ERROR
            )
        }
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.length < 4) {
            return@withContext SyncOperationResult(
                success = false,
                message = "Ingresa un correo válido y una contraseña de al menos 4 caracteres.",
                status = SyncAccountStatus.ERROR
            )
        }

        store.setServerUrl(userId, normalizedUrl)
        val cleanName = name.trim().ifBlank { cleanEmail.substringBefore("@") }
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(120)

        try {
            val api = RetrofitClient.createService(normalizedUrl)
            val response = if (isRegister) {
                api.registerUser(
                    UserRegisterRequest(
                        name = cleanName,
                        email = cleanEmail,
                        password = password,
                        autoCreate = true,
                        deviceName = deviceName
                    )
                )
            } else {
                api.loginUser(
                    UserLoginRequest(
                        name = cleanName,
                        email = cleanEmail,
                        password = password,
                        autoCreate = true,
                        deviceName = deviceName
                    )
                )
            }

            val token = response.body()?.resolveToken().orEmpty()
            if (response.isSuccessful && token.isNotEmpty()) {
                store.saveToken(userId, cleanEmail, token)
                store.setLastError(userId, null)
                SyncOperationResult(
                    success = true,
                    message = if (isRegister) "Usuario guardado y conectado al servidor." else "Sesión conectada con el servidor.",
                    status = SyncAccountStatus.PENDING
                )
            } else {
                val errMsg = RetrofitClient.extractErrorMessage(
                    response = response,
                    fallbackMessage = "No fue posible autenticar con el servidor (HTTP ${response.code()})."
                )
                store.setLastError(userId, errMsg)
                SyncOperationResult(
                    success = false,
                    message = errMsg,
                    status = SyncAccountStatus.ERROR
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            val errMsg = formatConnectionError(e)
            store.setLastError(userId, errMsg)
            SyncOperationResult(
                success = false,
                message = errMsg,
                status = SyncAccountStatus.ERROR
            )
        }
    }

    /**
     * Registra o vincula automáticamente una cuenta de Google en el servidor TodoListServer
     * usando Retrofit (`POST /v1/auth/google`) y guarda el token de sesión del usuario.
     */
    suspend fun authenticateGoogleRemote(
        context: Context,
        userId: Int,
        serverUrl: String,
        name: String,
        googleEmail: String
    ): SyncOperationResult = withContext(Dispatchers.IO) {
        val store = SecureSyncStore(context)
        val normalizedUrl = SecureSyncStore.normalizeServerUrl(serverUrl)
        if (!SecureSyncStore.isValidServerUrl(normalizedUrl)) {
            return@withContext SyncOperationResult(
                success = false,
                message = "URL del servidor no configurada.",
                status = SyncAccountStatus.LOCAL_ONLY
            )
        }
        val cleanEmail = googleEmail.trim().lowercase()
        val googleSecret = store.getOrCreateGoogleClientSecret(userId, cleanEmail)
        store.setServerUrl(userId, normalizedUrl)

        val request = GoogleAuthRequest(
            name = name.trim().ifBlank { cleanEmail.substringBefore("@") },
            email = cleanEmail,
            googleSecret = googleSecret,
            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(120)
        )

        try {
            val api = RetrofitClient.createService(normalizedUrl)
            val response = api.authenticateGoogle(request)
            val token = response.body()?.resolveToken().orEmpty()
            if (response.isSuccessful && token.isNotEmpty()) {
                store.saveToken(userId, cleanEmail, token)
                store.setLastError(userId, null)
                SyncOperationResult(
                    success = true,
                    message = "Cuenta de Google guardada en el servidor.",
                    status = SyncAccountStatus.PENDING
                )
            } else {
                val errMsg = RetrofitClient.extractErrorMessage(
                    response = response,
                    fallbackMessage = "No se pudo registrar la cuenta Google en el servidor."
                )
                store.setLastError(userId, errMsg)
                SyncOperationResult(
                    success = false,
                    message = errMsg,
                    status = SyncAccountStatus.ERROR
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            val errMsg = formatConnectionError(e)
            store.setLastError(userId, errMsg)
            SyncOperationResult(
                success = false,
                message = errMsg,
                status = SyncAccountStatus.ERROR
            )
        }
    }

    /**
     * Sube los datos del perfil del usuario y todas sus tareas pendientes al servidor vía Retrofit (`POST /v1/sync`),
     * y descarga cualquier tarea nueva o actualizada.
     */
    suspend fun syncUserTasks(
        context: Context,
        dbHelper: TodoDatabaseHelper,
        userId: Int
    ): SyncOperationResult = withContext(Dispatchers.IO) {
        val store = SecureSyncStore(context)
        val serverUrl = store.getServerUrl(userId)
        val token = store.getToken(userId)

        if (serverUrl.isBlank() || !SecureSyncStore.isValidServerUrl(serverUrl)) {
            return@withContext SyncOperationResult(
                success = false,
                message = "Modo local activo: ingresa la IP de tu PC (ej. http://10.140.250.218:8080) o URL del servidor para subir tus datos.",
                status = SyncAccountStatus.LOCAL_ONLY
            )
        }

        if (token.isNullOrBlank()) {
            return@withContext SyncOperationResult(
                success = false,
                message = "Inicia sesión en el servidor para guardar y subir tus tareas.",
                status = SyncAccountStatus.LOCAL_ONLY
            )
        }

        val localUser = dbHelper.getUserById(userId)
        val pendingChanges = dbHelper.getPendingSyncChanges(userId)
        val changeDtos = pendingChanges.map { change ->
            val gsonPayload = runCatching {
                JsonParser.parseString(change.payload.toString()).asJsonObject
            }.getOrElse { JsonObject() }
            SyncChangeDto(
                syncId = change.syncId,
                updatedAt = change.updatedAt,
                deleted = change.deleted,
                payload = gsonPayload
            )
        }

        val currentCursor = store.getCursor(userId)
        val userProfileDto = localUser?.let { u ->
            UserProfileSyncDto(
                localUserId = u.id,
                name = u.name,
                email = u.email,
                themeId = u.themeId,
                deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            )
        }

        val request = SyncRequest(
            cursor = currentCursor,
            changes = changeDtos,
            userProfile = userProfileDto
        )

        val response = try {
            val api = RetrofitClient.createService(serverUrl)
            api.syncTasks(
                authorization = "Bearer $token",
                request = request
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            val errMsg = formatConnectionError(e)
            val sentIds = pendingChanges.map { it.syncId }
            dbHelper.markTasksSyncState(userId, sentIds, TaskSyncState.ERROR.code)
            store.setLastError(userId, errMsg)
            return@withContext SyncOperationResult(
                success = false,
                message = errMsg,
                status = SyncAccountStatus.ERROR
            )
        }

        if (response.code() == 401) {
            store.setSessionExpired(userId, true)
            val msg = "La sesión en el servidor expiró. Vuelve a conectar tu cuenta."
            store.setLastError(userId, msg)
            return@withContext SyncOperationResult(
                success = false,
                message = msg,
                status = SyncAccountStatus.SESSION_EXPIRED
            )
        }

        val body = response.body()
        if (!response.isSuccessful || body == null) {
            val errMsg = RetrofitClient.extractErrorMessage(
                response = response,
                fallbackMessage = "Error de red al sincronizar con $serverUrl (HTTP ${response.code()})."
            )
            val sentIds = pendingChanges.map { it.syncId }
            dbHelper.markTasksSyncState(userId, sentIds, TaskSyncState.ERROR.code)
            store.setLastError(userId, errMsg)
            return@withContext SyncOperationResult(
                success = false,
                message = errMsg,
                status = SyncAccountStatus.ERROR
            )
        }

        val newCursor = body.cursor ?: currentCursor
        val remoteArray = body.tasks ?: body.changes
        val remotePayloads = mutableListOf<IncomingSyncTask>()
        if (remoteArray != null) {
            for (element in remoteArray) {
                if (!element.isJsonObject) continue
                val obj = runCatching { JSONObject(element.toString()) }.getOrNull() ?: continue
                val syncId = obj.optString("syncId", obj.optString("sync_id", "")).trim()
                if (syncId.isEmpty()) continue
                val updatedAt = obj.optLong("updatedAt", obj.optLong("updated_at", System.currentTimeMillis()))
                val deleted = obj.optBoolean("deleted", obj.optInt("is_deleted", 0) == 1)
                val payload = obj.optJSONObject("payload") ?: obj

                remotePayloads.add(
                    IncomingSyncTask(
                        syncId = syncId,
                        updatedAt = updatedAt,
                        deleted = deleted,
                        payload = payload
                    )
                )
            }
        }

        val confirmedIds = pendingChanges.map { it.syncId }
        dbHelper.applyRemoteSyncBatch(
            userId = userId,
            remoteTasks = remotePayloads,
            confirmedSentSyncIds = confirmedIds
        )

        store.setCursor(userId, newCursor)
        store.setLastSyncMillis(userId, System.currentTimeMillis())
        store.setLastError(userId, null)
        store.setSessionExpired(userId, false)

        SyncOperationResult(
            success = true,
            message = "Datos subidos y sincronizados (${confirmedIds.size} enviados, ${remotePayloads.size} recibidos).",
            status = SyncAccountStatus.SYNCED,
            pushedCount = confirmedIds.size,
            pulledCount = remotePayloads.size
        )
    }

    /**
     * Sincronización automática y silenciosa en segundo plano cuando el usuario ya tiene una cuenta conectada.
     * Devuelve `true` si se recibieron cambios remotos nuevos que requieren refrescar la lista en memoria.
     */
    suspend fun tryAutoSyncInBackground(
        context: Context,
        dbHelper: TodoDatabaseHelper,
        userId: Int
    ): Boolean = withContext(Dispatchers.IO) {
        if (userId <= 0) return@withContext false
        val store = SecureSyncStore(context)
        if (!store.isAutoSyncEnabled(userId)) return@withContext false
        val serverUrl = store.getServerUrl(userId)
        val token = store.getToken(userId)
        if (serverUrl.isBlank() || token.isNullOrBlank() || !SecureSyncStore.isValidServerUrl(serverUrl)) {
            return@withContext false
        }
        val result = runCatching { syncUserTasks(context, dbHelper, userId) }.getOrNull()
        result?.success == true && result.pulledCount > 0
    }

    suspend fun logoutRemote(context: Context, userId: Int): SyncOperationResult = withContext(Dispatchers.IO) {
        val store = SecureSyncStore(context)
        val serverUrl = store.getServerUrl(userId)
        val token = store.getToken(userId)

        if (serverUrl.isNotBlank() && !token.isNullOrBlank() && SecureSyncStore.isValidServerUrl(serverUrl)) {
            runCatching {
                RetrofitClient.createService(serverUrl).logout("Bearer $token")
            }
        }
        store.clearSessionForUser(userId, clearServerUrl = false)
        SyncOperationResult(
            success = true,
            message = "Sesión del servidor cerrada en este dispositivo.",
            status = SyncAccountStatus.LOCAL_ONLY
        )
    }

    suspend fun deleteRemoteAccount(
        context: Context,
        dbHelper: TodoDatabaseHelper,
        userId: Int
    ): SyncOperationResult = withContext(Dispatchers.IO) {
        val store = SecureSyncStore(context)
        val serverUrl = store.getServerUrl(userId)
        val token = store.getToken(userId)

        if (serverUrl.isBlank() || token.isNullOrBlank() || !SecureSyncStore.isValidServerUrl(serverUrl)) {
            store.clearSessionForUser(userId, clearServerUrl = true)
            return@withContext SyncOperationResult(
                success = false,
                message = "No hay una sesión remota activa para eliminar.",
                status = SyncAccountStatus.LOCAL_ONLY
            )
        }

        try {
            val api = RetrofitClient.createService(serverUrl)
            val authHeader = "Bearer $token"
            val deleteResponse = api.deleteAccount(authHeader)
            val effectiveResponse = if (deleteResponse.isSuccessful) {
                deleteResponse
            } else {
                api.deleteAccountPost(authHeader)
            }

            if (effectiveResponse.isSuccessful) {
                store.clearSessionForUser(userId, clearServerUrl = false)
                val allTaskSyncIds = dbHelper.getTasksForUser(userId).map { it.syncId }
                dbHelper.markTasksSyncState(userId, allTaskSyncIds, TaskSyncState.LOCAL_ONLY.code)
                SyncOperationResult(
                    success = true,
                    message = "Cuenta y tareas en el servidor eliminadas permanentemente.",
                    status = SyncAccountStatus.LOCAL_ONLY
                )
            } else {
                val errMsg = RetrofitClient.extractErrorMessage(
                    response = effectiveResponse,
                    fallbackMessage = "No se pudo eliminar la cuenta del servidor (HTTP ${effectiveResponse.code()})."
                )
                store.setLastError(userId, errMsg)
                SyncOperationResult(
                    success = false,
                    message = errMsg,
                    status = SyncAccountStatus.ERROR
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            val errMsg = formatConnectionError(e)
            store.setLastError(userId, errMsg)
            SyncOperationResult(
                success = false,
                message = errMsg,
                status = SyncAccountStatus.ERROR
            )
        }
    }

    private fun formatConnectionError(e: Exception): String =
        "No se pudo conectar al servidor (${e.javaClass.simpleName}: ${e.localizedMessage ?: "verifica la IP y que TodoListServer esté activo"})."
}
