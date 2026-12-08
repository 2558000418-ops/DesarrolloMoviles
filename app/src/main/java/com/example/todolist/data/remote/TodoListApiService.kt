package com.example.todolist.data.remote

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

// ==================== MODELOS DTO DE RETROFIT (USUARIOS Y SINCRONIZACIÓN) ====================

data class HealthResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("status") val status: String? = null,
    @SerializedName("api") val api: String? = null,
    @SerializedName("serverTime") val serverTime: Long? = null
)

data class UserRegisterRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("auto_create") val autoCreate: Boolean = true,
    @SerializedName("device_name") val deviceName: String
)

data class UserLoginRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("auto_create") val autoCreate: Boolean = true,
    @SerializedName("device_name") val deviceName: String
)

data class GoogleAuthRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("google_secret") val googleSecret: String,
    @SerializedName("device_name") val deviceName: String
)

data class RemoteUserDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("themeId") val themeId: Int? = null,
    @SerializedName("languageCode") val languageCode: String? = null
)

data class AuthResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("token") val token: String? = null,
    @SerializedName("accessToken") val accessToken: String? = null,
    @SerializedName("tokenType") val tokenType: String? = null,
    @SerializedName("expiresAt") val expiresAt: String? = null,
    @SerializedName("user") val user: RemoteUserDto? = null,
    @SerializedName("error") val error: String? = null
) {
    fun resolveToken(): String =
        token?.trim()?.takeIf { it.isNotEmpty() }
            ?: accessToken?.trim().orEmpty()
}

data class UserProfileSyncDto(
    @SerializedName("localUserId") val localUserId: Int,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("themeId") val themeId: Int,
    @SerializedName("deviceName") val deviceName: String
)

data class SyncChangeDto(
    @SerializedName("syncId") val syncId: String,
    @SerializedName("updatedAt") val updatedAt: Long,
    @SerializedName("deleted") val deleted: Boolean,
    @SerializedName("payload") val payload: JsonObject
)

data class SyncRequest(
    @SerializedName("cursor") val cursor: Long,
    @SerializedName("changes") val changes: List<SyncChangeDto>,
    @SerializedName("userProfile") val userProfile: UserProfileSyncDto? = null
)

data class SyncResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("cursor") val cursor: Long? = null,
    @SerializedName("pushedCount") val pushedCount: Int? = null,
    @SerializedName("tasks") val tasks: JsonArray? = null,
    @SerializedName("changes") val changes: JsonArray? = null,
    @SerializedName("error") val error: String? = null
)

data class BasicStatusResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("status") val status: String? = null,
    @SerializedName("error") val error: String? = null
)

// ==================== INTERFAZ RETROFIT DE USUARIOS Y TAREAS ====================

/**
 * Interfaz Retrofit 2 para la comunicación REST (HTTP/HTTPS) con TodoListServer:
 * registro, inicio de sesión, vinculación Google, perfil de usuario, sincronización y borrado de cuenta.
 */
interface TodoListApiService {

    @GET("v1/health")
    suspend fun checkHealth(): Response<HealthResponse>

    @POST("v1/auth/register")
    suspend fun registerUser(
        @Body request: UserRegisterRequest
    ): Response<AuthResponse>

    @POST("v1/auth/login")
    suspend fun loginUser(
        @Body request: UserLoginRequest
    ): Response<AuthResponse>

    @POST("v1/auth/google")
    suspend fun authenticateGoogle(
        @Body request: GoogleAuthRequest
    ): Response<AuthResponse>

    @POST("v1/profile")
    suspend fun updateUserProfile(
        @Header("Authorization") authorization: String,
        @Body request: UserProfileSyncDto
    ): Response<JsonObject>

    @POST("v1/sync")
    suspend fun syncTasks(
        @Header("Authorization") authorization: String,
        @Body request: SyncRequest
    ): Response<SyncResponse>

    @POST("v1/auth/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String,
        @Body body: Map<String, String> = emptyMap()
    ): Response<BasicStatusResponse>

    @DELETE("v1/account")
    suspend fun deleteAccount(
        @Header("Authorization") authorization: String
    ): Response<BasicStatusResponse>

    @POST("v1/account/delete")
    suspend fun deleteAccountPost(
        @Header("Authorization") authorization: String,
        @Body body: Map<String, String> = emptyMap()
    ): Response<BasicStatusResponse>
}

// ==================== CONSTRUCTOR / INSTANCIA SINGLETON DE RETROFIT ====================

/**
 * Proveedor singleton de instancias Retrofit + OkHttp + Gson cacheadas por URL base.
 * Soporta direcciones IP locales (`http://10.140.250.218:8080`, `http://10.0.2.2:8080`)
 * y servidores remotos (`https://...`).
 */
object RetrofitClient {
    private const val CONNECT_TIMEOUT_SECONDS = 8L
    private const val READ_TIMEOUT_SECONDS = 10L
    private const val WRITE_TIMEOUT_SECONDS = 10L

    private val gson: Gson = GsonBuilder()
        .setLenient()
        .create()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        .build()

    private val serviceCache = ConcurrentHashMap<String, TodoListApiService>()

    /**
     * Normaliza la URL base agregando la barra final `/` obligatoria para Retrofit.
     */
    fun toRetrofitBaseUrl(rawServerUrl: String): String {
        val normalized = SecureSyncStore.normalizeServerUrl(rawServerUrl)
        return if (normalized.endsWith("/")) normalized else "$normalized/"
    }

    /**
     * Devuelve (o construye) una instancia de [TodoListApiService] configurada con Retrofit
     * para la IP o dominio indicado.
     */
    fun createService(rawServerUrl: String): TodoListApiService {
        val baseUrl = toRetrofitBaseUrl(rawServerUrl)
        return serviceCache.getOrPut(baseUrl) {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(TodoListApiService::class.java)
        }
    }

    /**
     * Extrae el mensaje de error devuelto por el servidor (`{"error": "..."}`) desde un `Response` de Retrofit.
     */
    fun extractErrorMessage(response: Response<*>, fallbackMessage: String? = null): String {
        val rawError = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
        if (rawError.isNotBlank()) {
            val parsed = runCatching { JSONObject(rawError).optString("error", "") }.getOrNull()
            if (!parsed.isNullOrBlank()) {
                return parsed
            }
        }
        return fallbackMessage ?: "HTTP ${response.code()}"
    }
}
