package com.sportakus.auth.data.api

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient

/** Exact payload for POST /api/auth/register. */
data class RegisterRequest(
    val login: String,
    val email: String,
    val password: String,
    val emailCode: String,
    val phone: String? = null
)

sealed class RegisterApiResult {
    data class Success(
        /** JWT obtained by the follow-up POST /api/auth/refresh. */
        val jwt: String,
        /** Rotated refresh token returned by /api/auth/refresh. */
        val refreshToken: String,
        val httpStatus: Int
    ) : RegisterApiResult()

    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap(),
        /** True means /register returned 2xx and the account may already exist. */
        val accountCreated: Boolean = false
    ) : RegisterApiResult()
}

sealed class EmailConfirmationApiResult {
    data class Success(val httpStatus: Int) : EmailConfirmationApiResult()
    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap()
    ) : EmailConfirmationApiResult()
}

data class UserProfile(
    val login: String = "",
    val email: String = "",
    val phone: String = "",
    val nickname: String = "",
    val birthDate: String = "",
    val goal: String = "",
    val height: String = "",
    val weight: String = "",
    val gender: String = "",
    val totalWorkouts: Int = 0,
    val sportCoins: Int = 0,
    val totalMinutes: Int = 0,
    val favoriteCount: Int = 0,
    val activityValues: List<Int> = emptyList(),
    /** Optional daily coin-balance history if the backend starts returning it. */
    val coinBalanceHistory: List<Int> = emptyList()
) {
    val displayName: String
        get() = nickname.ifBlank { login.ifBlank { email.substringBefore('@') } }.ifBlank { "Спортсмен" }
}

sealed class CurrentUserApiResult {
    data class Success(
        val profile: UserProfile,
        val httpStatus: Int,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : CurrentUserApiResult() {
        val displayName: String get() = profile.displayName
    }

    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : CurrentUserApiResult()
}



/** Partial update contract for PUT /api/users/me (specification 18.11). */
data class ProfileUpdateRequest(
    val newLogin: String? = null,
    val newNickname: String? = null,
    val newEmail: String? = null,
    val emailCode: String? = null,
    val newPhone: String? = null,
    val newPassword: String? = null,
    val weight: Int? = null,
    val height: Int? = null,
    /** Goal is updated separately through PUT /api/users/me/goal. Empty string clears it. */
    val goal: String? = null
) {
    val hasChanges: Boolean
        get() = listOf(newLogin, newNickname, newEmail, newPhone, newPassword).any { !it.isNullOrBlank() } || weight != null || height != null || goal != null
}

data class Partner(
    val id: Int,
    val name: String,
    val logo: String,
    val contactName: String = "",
    val contactEmail: String,
    val contactPhone: String
)

data class PartnerUpsertRequest(
    val name: String,
    val logo: String,
    val contactName: String = "",
    val contactEmail: String,
    val contactPhone: String
)

sealed class PartnerListApiResult {
    data class Success(
        val partners: List<Partner>,
        val httpStatus: Int,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : PartnerListApiResult()
    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : PartnerListApiResult()
}

sealed class PartnerDetailsApiResult {
    data class Success(
        val partner: Partner,
        val httpStatus: Int,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : PartnerDetailsApiResult()
    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : PartnerDetailsApiResult()
}

sealed class PartnerMutationApiResult {
    data class Success(
        val httpStatus: Int,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : PartnerMutationApiResult()
    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap(),
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : PartnerMutationApiResult()
}

data class WorkoutTag(val id: Int, val name: String)

data class TagUpsertRequest(val code: String, val name: String)

data class UserSurveyRequest(
    val weight: Int,
    val height: Int,
    val goal: String? = null,
    val recommendedTagsId: List<Int> = emptyList(),
    val excludedTagsId: List<Int> = emptyList()
)

sealed class TagListApiResult {
    data class Success(
        val tags: List<WorkoutTag>, val httpStatus: Int,
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : TagListApiResult()
    data class Failure(
        val httpStatus: Int?, val message: String,
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : TagListApiResult()
}

sealed class TagMutationApiResult {
    data class Success(
        val httpStatus: Int, val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : TagMutationApiResult()
    data class Failure(
        val httpStatus: Int?, val message: String, val fieldErrors: Map<String, List<String>> = emptyMap(),
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : TagMutationApiResult()
}

sealed class SurveyApiResult {
    data class Success(
        val httpStatus: Int, val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : SurveyApiResult()
    data class Failure(
        val httpStatus: Int?, val message: String,
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null,
        val fieldErrors: Map<String, List<String>> = emptyMap()
    ) : SurveyApiResult()
}

sealed class GoalApiResult {
    data class Success(
        val goal: String?, val httpStatus: Int,
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : GoalApiResult()
    data class Failure(
        val httpStatus: Int?, val message: String,
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : GoalApiResult()
}

sealed class UserTagIdsApiResult {
    data class Success(
        val tagIds: List<Int>, val httpStatus: Int,
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : UserTagIdsApiResult()
    data class Failure(
        val httpStatus: Int?, val message: String,
        val renewedAccessToken: String? = null, val renewedRefreshToken: String? = null
    ) : UserTagIdsApiResult()
}

/** Exercise records from GET /api/exercises. */
data class ServerExercise(
    val id: Int,
    val name: String,
    val description: String,
    val animation: String,
    val defaultCalories: Double,
    val reward: Int
)

data class TaskExerciseLink(val exerciseId: Int, val repeats: Int)

data class TaskExerciseDetails(
    val exerciseId: Int,
    val name: String,
    val description: String,
    val animation: String,
    val defaultCalories: Double,
    val reward: Int,
    val repeats: Int
)

data class ExerciseUpsertRequest(
    val name: String,
    val description: String,
    val animation: String,
    val defaultCalories: Double,
    val reward: Int
)

data class TaskUpsertRequest(
    val name: String,
    val description: String,
    val estimatedDurationMinutes: Int,
    val coverImage: String
)

data class ServerWorkoutTask(
    val id: String,
    val name: String,
    val description: String,
    val estimatedDurationMinutes: Int,
    val coverImage: String,
    val tags: List<String>,
    val tagIds: List<Int>,
    val exerciseSteps: String,
    val exerciseTips: String,
    val estimatedCalories: Int,
    val reward: Int,
    val exerciseLinks: List<TaskExerciseLink> = emptyList(),
    val exerciseDetails: List<TaskExerciseDetails> = emptyList()
)

sealed class CatalogMutationApiResult {
    data class Success(
        val httpStatus: Int,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : CatalogMutationApiResult()
    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap(),
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : CatalogMutationApiResult()
}

sealed class WorkoutCatalogApiResult {
    data class Success(
        val tasks: List<ServerWorkoutTask>,
        val tags: List<WorkoutTag>,
        val httpStatus: Int,
        val exercises: List<ServerExercise> = emptyList(),
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : WorkoutCatalogApiResult()

    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : WorkoutCatalogApiResult()
}

data class LoginApiRequest(val identifier: String, val password: String)

sealed class LoginApiResult {
    data class Success(
        /** JWT obtained by the follow-up POST /api/auth/refresh. */
        val jwt: String,
        val refreshToken: String,
        val httpStatus: Int
    ) : LoginApiResult()

    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap()
    ) : LoginApiResult()
}

sealed class PasswordRecoveryApiResult {
    data class Success(
        val httpStatus: Int,
        val codeToken: String? = null,
        val resetToken: String? = null
    ) : PasswordRecoveryApiResult()

    data class Failure(val httpStatus: Int?, val message: String) : PasswordRecoveryApiResult()
}

sealed class AuthActionApiResult {
    data class Success(
        val httpStatus: Int,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null
    ) : AuthActionApiResult()

    data class Failure(
        val httpStatus: Int?,
        val message: String,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null,
        val fieldErrors: Map<String, List<String>> = emptyMap()
    ) : AuthActionApiResult()
}

sealed class RefreshTokenApiResult {
    data class Success(val accessToken: String, val refreshToken: String, val httpStatus: Int) : RefreshTokenApiResult()
    data class Failure(val httpStatus: Int?, val message: String) : RefreshTokenApiResult()
}

/** API routes explicitly named in backend specifications dated 02.11 and 18.11. */
object AuthEndpoints {
    const val EMAIL_CONFIRM = "/api/auth/email-confirm"
    const val REGISTER = "/api/auth/register"
    const val LOGIN = "/api/auth/login"
    const val REQUEST_PASSWORD_RESET = "/api/auth/forgot-password/request"
    const val VERIFY_PASSWORD_RESET_CODE = "/api/auth/forgot-password/code"
    const val RESET_PASSWORD = "/api/auth/forgot-password/reset"
    const val REFRESH = "/api/auth/refresh"
    const val LOGOUT = "/api/auth/logout"
    const val CURRENT_USER = "/api/users/me"
    const val UPDATE_CURRENT_USER = "/api/users/me"
    const val CONFIRM_CURRENT_USER_EMAIL = "/api/users/me/email-confirm"
    const val PARTNERS = "/api/partners"
    const val TAGS = "/api/tags"
    const val EXERCISES = "/api/exercises"
    const val TASKS = "/api/tasks"
    const val USER_SURVEY = "/api/users/me/survey"
    const val USER_GOAL = "/api/users/me/goal"
    // The backend specification spells this route with one "m": recomended.
    const val USER_RECOMMENDED_TAGS = "/api/users/me/recomended-tags"
    const val USER_EXCLUDED_TAGS = "/api/users/me/excluded-tags"
}

/** Public response wrapper for feature APIs that reuse AuthApi's JWT refresh flow. */
data class AuthorizedApiResponse(
    val httpStatus: Int?,
    val body: String,
    val message: String,
    val fieldErrors: Map<String, List<String>> = emptyMap(),
    val renewedAccessToken: String? = null,
    val renewedRefreshToken: String? = null
)

/**
 * HTTP client and DTO mapping for the C# backend. Authentication contract:
 * register/login -> refreshToken -> POST /refresh -> jwt + rotated refreshToken.
 */
object AuthApi {
    private data class HttpResult(
        val status: Int,
        val body: String,
        val authorizationHeader: String? = null
    ) {
        fun json(): JSONObject? = body.takeIf { it.isNotBlank() }
            ?.let { runCatching { JSONObject(it) }.getOrNull() }
        fun jsonArray(): JSONArray? = body.takeIf { it.isNotBlank() }
            ?.let { runCatching { JSONArray(it) }.getOrNull() }
    }

    private data class AuthorizedHttpResult(
        val response: HttpResult,
        val renewedAccessToken: String? = null,
        val renewedRefreshToken: String? = null,
        val refreshError: String? = null
    )

    private val refreshLock = Any()
    private val patchHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
    @Volatile private var lastRefreshSourceToken: String? = null
    @Volatile private var lastRefreshResult: RefreshTokenApiResult.Success? = null
    @Volatile private var lastRefreshAtMillis: Long = 0L

    private fun requestRaw(
        baseUrl: String, path: String, method: String, rawPayload: String, accessTokenValue: String
    ): HttpResult {
        val base = baseUrl.trim().trimEnd('/')
        require(base.startsWith("http://") || base.startsWith("https://")) { "Укажи корректный адрес сервера." }
        val connection = (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            useCaches = false
            setRequestProperty("Accept", "application/json, application/problem+json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $accessTokenValue")
            doOutput = true
        }
        try {
            connection.outputStream.use { it.write(rawPayload.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = when {
                status == HttpURLConnection.HTTP_NO_CONTENT || status == HttpURLConnection.HTTP_NOT_MODIFIED -> null
                status >= 400 -> connection.errorStream
                else -> connection.inputStream
            }
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return HttpResult(status, body, connection.getHeaderField("Authorization"))
        } finally {
            connection.disconnect()
        }
    }

    private fun request(
        baseUrl: String,
        path: String,
        method: String = "POST",
        payload: JSONObject? = null,
        bearerToken: String? = null
    ): HttpResult {
        val normalized = baseUrl.trim().trimEnd('/')
        require(
            normalized.startsWith("http://", ignoreCase = true) ||
                normalized.startsWith("https://", ignoreCase = true)
        ) { "Адрес сервера должен начинаться с http:// или https://." }

        if (method.equals("PATCH", ignoreCase = true)) {
            val requestBody = payload?.toString()
                ?.toRequestBody("application/json; charset=utf-8".toMediaType())
                ?: ByteArray(0).toRequestBody(null)
            val requestBuilder = Request.Builder()
                .url("$normalized$path")
                .header("Accept", "application/json, application/problem+json")
                .method(method.uppercase(), requestBody)
            if (!bearerToken.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $bearerToken")
            }
            patchHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                return HttpResult(
                    response.code,
                    response.body?.string().orEmpty(),
                    response.header("Authorization")
                )
            }
        }

        val connection = URL("$normalized$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 12_000
            connection.readTimeout = 15_000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json, application/problem+json")
            if (payload != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            if (!bearerToken.isNullOrBlank()) {
                connection.setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            if (payload != null) {
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val responseStream = when {
                status >= 400 -> connection.errorStream
                status == 204 || status == 304 -> null
                else -> connection.inputStream
            }
            val body = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return HttpResult(status, body, connection.getHeaderField("Authorization"))
        } finally {
            connection.disconnect()
        }
    }

    /** Searches root and common API envelopes (data/result/tokens/auth/user) case-insensitively. */
    private fun findString(root: JSONObject?, acceptedNames: Set<String>): String? {
        if (root == null) return null
        fun visit(obj: JSONObject, depth: Int): String? {
            if (depth > 5) return null
            val keys = obj.keys().asSequence().toList()
            for (accepted in acceptedNames) {
                val key = keys.firstOrNull { it.equals(accepted, ignoreCase = true) } ?: continue
                val value = obj.opt(key)
                if (value is String && value.isNotBlank() && !value.equals("null", true)) return value.trim()
            }
            for (key in keys) {
                when (val value = obj.opt(key)) {
                    is JSONObject -> visit(value, depth + 1)?.let { return it }
                    is JSONArray -> for (index in 0 until value.length()) {
                        val child = value.opt(index)
                        if (child is JSONObject) visit(child, depth + 1)?.let { return it }
                    }
                }
            }
            return null
        }
        return visit(root, 0)
    }

    private fun accessToken(result: HttpResult): String? {
        val bodyToken = findString(
            result.json(),
            linkedSetOf("jwt", "accessToken", "access_token", "token")
        )
        val header = result.authorizationHeader?.trim().orEmpty()
        val headerToken = if (header.startsWith("Bearer ", ignoreCase = true)) {
            header.substringAfter(' ').trim().takeIf { it.isNotEmpty() }
        } else null
        return bodyToken ?: headerToken
    }

    private fun refreshToken(result: HttpResult): String? = findString(
        result.json(),
        setOf("refreshToken", "refresh_token")
    )

    private fun errorFromJson(result: HttpResult): String? {
        val json = result.json()
        if (json == null) {
            // Backward compatibility with older API builds that returned a plain-text 409 body.
            return result.body.trim().takeIf { result.status == 409 && it.isNotBlank() }
        }
        return findString(json, setOf("error", "detail", "message", "title", "error_status"))
            ?.takeIf { it.isNotBlank() }
    }

    private fun serverMessage(result: HttpResult, fallback: String): String {
        val validationMessages = fieldErrors(result).values.flatten().distinct()
        if (result.status == 400 && validationMessages.isNotEmpty()) {
            return validationMessages.joinToString("\n")
        }
        return errorFromJson(result) ?: when (result.status) {
            400 -> "$fallback. Проверь переданные данные (HTTP 400)."
            401 -> "Сессия недействительна. Необходимо войти в приложение снова."
            403 -> "Недостаточно прав для выполнения операции (HTTP 403). Требуется роль ADMIN."
            404 -> "Запрашиваемая запись или endpoint не найдены (HTTP 404)."
            409 -> "$fallback. Операция конфликтует с текущим состоянием записи (HTTP 409)."
            422 -> "$fallback. Недостаточно средств для покупки (HTTP 422)."
            429 -> "Слишком много запросов. Подожди и попробуй ещё раз."
            in 500..599 -> "Ошибка сервера (${result.status}). Проверь журнал C# API."
            else -> "$fallback (HTTP ${result.status})."
        }
    }

    private fun parseFieldErrors(errors: JSONObject?): Map<String, List<String>> {
        if (errors == null) return emptyMap()
        val parsed = linkedMapOf<String, List<String>>()
        val iterator = errors.keys()
        while (iterator.hasNext()) {
            val key = iterator.next()
            val value = errors.opt(key)
            val messages = when (value) {
                is JSONArray -> buildList {
                    for (index in 0 until value.length()) {
                        value.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                is String -> listOf(value).filter { it.isNotBlank() }
                else -> emptyList()
            }
            if (messages.isNotEmpty()) parsed[key] = messages
        }
        return parsed
    }

    private fun fieldErrors(result: HttpResult): Map<String, List<String>> {
        val json = result.json() ?: return emptyMap()
        return parseFieldErrors(json.optJSONObject("errors") ?: json.optJSONObject("fieldErrors")
            ?: json.optJSONObject("field_errors") ?: json.optJSONObject("data")?.optJSONObject("errors"))
    }

    private fun networkErrorMessage(error: Exception): String = when (error) {
        is UnknownHostException -> "Не удалось найти сервер. Проверь адрес API и подключение к сети."
        is SocketTimeoutException -> "Сервер не ответил вовремя. Попробуй ещё раз."
        is java.net.ConnectException -> "Не удалось подключиться к серверу. Проверь порт, адрес и настройки брандмауэра."
        is IllegalArgumentException -> error.message ?: "Проверь адрес сервера."
        else -> "Ошибка запроса: ${error.localizedMessage ?: error.javaClass.simpleName}"
    }

    private fun recoveryIdentityKey(value: String): String = when (value.lowercase()) {
        "login", "nickname", "username" -> "login"
        "email", "почта" -> "email"
        "phone", "телефон" -> "phone"
        else -> throw IllegalArgumentException("Для восстановления укажи login, email или phone.")
    }

    /** POST /api/auth/email-confirm. */
    fun requestEmailConfirmation(baseUrl: String, login: String, email: String): EmailConfirmationApiResult = try {
        require(login.isNotBlank()) { "Введите имя пользователя." }
        require(email.isNotBlank()) { "Введите адрес электронной почты." }
        val result = request(
            baseUrl,
            AuthEndpoints.EMAIL_CONFIRM,
            payload = JSONObject().put("login", login.trim()).put("email", email.trim())
        )
        if (result.status in 200..299) EmailConfirmationApiResult.Success(result.status)
        else EmailConfirmationApiResult.Failure(result.status, serverMessage(result, "Сервер не смог отправить код подтверждения"), fieldErrors(result))
    } catch (error: Exception) {
        EmailConfirmationApiResult.Failure(null, networkErrorMessage(error))
    }

    /**
     * POST /register returns refreshToken only. The client immediately exchanges it at
     * POST /refresh and only reports success after a JWT is received.
     */
    fun register(baseUrl: String, registration: RegisterRequest): RegisterApiResult = try {
        require(registration.login.isNotBlank()) { "Введите логин." }
        require(registration.email.isNotBlank()) { "Введите почту." }
        require(registration.password.length >= 8) { "Пароль должен содержать не менее 8 символов." }
        require(registration.emailCode.isNotBlank()) { "Введите код подтверждения почты." }
        val payload = JSONObject().apply {
            put("login", registration.login.trim())
            put("email", registration.email.trim())
            put("emailCode", registration.emailCode.trim())
            put("password", registration.password)
            registration.phone?.trim()?.takeIf { it.isNotEmpty() }?.let { put("phone", it) }
        }
        val result = request(baseUrl, AuthEndpoints.REGISTER, payload = payload)
        if (result.status !in 200..299) {
            RegisterApiResult.Failure(result.status, serverMessage(result, "Сервер отклонил регистрацию"), fieldErrors(result))
        } else {
            val receivedRefresh = refreshToken(result)
            if (receivedRefresh.isNullOrBlank()) {
                RegisterApiResult.Failure(
                    result.status,
                    "Сервер создал аккаунт, но ответ /api/auth/register не содержит refreshToken. Нужен refreshToken в успешном ответе backend.",
                    accountCreated = true
                )
            } else {
                when (val refreshed = refreshAccessToken(baseUrl, receivedRefresh)) {
                    is RefreshTokenApiResult.Success -> RegisterApiResult.Success(
                        refreshed.accessToken,
                        refreshed.refreshToken,
                        result.status
                    )
                    is RefreshTokenApiResult.Failure -> RegisterApiResult.Failure(
                        refreshed.httpStatus,
                        "Аккаунт создан, но получить JWT через /api/auth/refresh не удалось. ${refreshed.message} Попробуй войти позже; повторно регистрироваться не нужно.",
                        accountCreated = true
                    )
                }
            }
        }
    } catch (error: Exception) {
        RegisterApiResult.Failure(null, networkErrorMessage(error))
    }

    /**
     * POST /login accepts exactly one identifier property and returns refreshToken.
     * The following refresh exchange returns the JWT needed by protected endpoints.
     */
    fun login(baseUrl: String, credentials: LoginApiRequest): LoginApiResult = try {
        val identifier = credentials.identifier.trim()
        require(identifier.isNotBlank()) { "Введите логин, почту или телефон." }
        require(credentials.password.length >= 8) { "Пароль должен содержать не менее 8 символов." }
        val key = when {
            identifier.contains('@') -> "email"
            identifier.startsWith("+") ||
                (identifier.all { it.isDigit() || it in " ()-" } && identifier.count(Char::isDigit) >= 10) -> "phone"
            else -> "login"
        }
        val result = request(
            baseUrl,
            AuthEndpoints.LOGIN,
            payload = JSONObject().put(key, identifier).put("password", credentials.password)
        )
        if (result.status !in 200..299) {
            LoginApiResult.Failure(result.status, serverMessage(result, "Не удалось войти"), fieldErrors(result))
        } else {
            val receivedRefresh = refreshToken(result)
            if (receivedRefresh.isNullOrBlank()) {
                LoginApiResult.Failure(
                    result.status,
                    "Сервер подтвердил вход, но ответ /api/auth/login не содержит refreshToken. Проверь контракт backend."
                )
            } else {
                when (val refreshed = refreshAccessToken(baseUrl, receivedRefresh)) {
                    is RefreshTokenApiResult.Success -> LoginApiResult.Success(
                        refreshed.accessToken,
                        refreshed.refreshToken,
                        result.status
                    )
                    is RefreshTokenApiResult.Failure -> LoginApiResult.Failure(
                        refreshed.httpStatus,
                        "Вход принят, но получить JWT через /api/auth/refresh не удалось. ${refreshed.message}"
                    )
                }
            }
        }
    } catch (error: Exception) {
        LoginApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /forgot-password/request: exactly one of login/email/phone; response: codeToken. */
    fun requestPasswordReset(baseUrl: String, contactKind: String, identifier: String): PasswordRecoveryApiResult = try {
        require(identifier.isNotBlank()) { "Введите данные аккаунта." }
        val key = recoveryIdentityKey(contactKind)
        val result = request(
            baseUrl,
            AuthEndpoints.REQUEST_PASSWORD_RESET,
            payload = JSONObject().put(key, identifier.trim())
        )
        if (result.status in 200..299) {
            val codeToken = findString(result.json(), setOf("codeToken"))
            if (codeToken.isNullOrBlank()) {
                PasswordRecoveryApiResult.Failure(result.status, "Сервер отправил ответ без codeToken.")
            } else PasswordRecoveryApiResult.Success(result.status, codeToken = codeToken)
        } else PasswordRecoveryApiResult.Failure(result.status, serverMessage(result, "Не удалось отправить код восстановления"))
    } catch (error: Exception) {
        PasswordRecoveryApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /forgot-password/code with identity + codeToken + emailCode. */
    fun verifyPasswordResetCode(
        baseUrl: String,
        contactKind: String,
        identifier: String,
        codeToken: String,
        emailCode: String
    ): PasswordRecoveryApiResult = try {
        require(identifier.isNotBlank()) { "Не найден логин, почта или телефон для восстановления." }
        require(codeToken.isNotBlank()) { "Сервер не вернул codeToken. Запроси код повторно." }
        require(emailCode.isNotBlank()) { "Введите код подтверждения." }
        val key = recoveryIdentityKey(contactKind)
        val result = request(
            baseUrl,
            AuthEndpoints.VERIFY_PASSWORD_RESET_CODE,
            payload = JSONObject()
                .put(key, identifier.trim())
                .put("codeToken", codeToken)
                .put("emailCode", emailCode.trim())
        )
        if (result.status in 200..299) {
            val resetToken = findString(result.json(), setOf("resetPasswordToken"))
            if (resetToken.isNullOrBlank()) {
                PasswordRecoveryApiResult.Failure(result.status, "Сервер не вернул resetPasswordToken после проверки кода.")
            } else PasswordRecoveryApiResult.Success(result.status, codeToken = codeToken, resetToken = resetToken)
        } else PasswordRecoveryApiResult.Failure(result.status, serverMessage(result, "Код подтверждения не принят"))
    } catch (error: Exception) {
        PasswordRecoveryApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /forgot-password/reset with identity + resetPasswordToken + newPassword. */
    fun resetPassword(
        baseUrl: String,
        contactKind: String,
        identifier: String,
        resetPasswordToken: String,
        newPassword: String
    ): AuthActionApiResult = try {
        require(identifier.isNotBlank()) { "Не найден логин, почта или телефон для восстановления." }
        require(resetPasswordToken.isNotBlank()) { "Токен сброса пароля не найден. Проверь код ещё раз." }
        require(newPassword.length >= 8) { "Пароль должен содержать не менее 8 символов." }
        val key = recoveryIdentityKey(contactKind)
        val payload = JSONObject()
            .put(key, identifier.trim())
            .put("resetPasswordToken", resetPasswordToken)
            .put("newPassword", newPassword)
        val result = request(baseUrl, AuthEndpoints.RESET_PASSWORD, payload = payload)
        if (result.status in 200..299) AuthActionApiResult.Success(result.status)
        else AuthActionApiResult.Failure(result.status, serverMessage(result, "Не удалось изменить пароль"))
    } catch (error: Exception) {
        AuthActionApiResult.Failure(null, networkErrorMessage(error))
    }

    /**
     * POST /api/auth/refresh. Request: { refreshToken }. The documented response is
     * { jwt, refreshToken }; the old refresh token is retained only if the server omits rotation.
     */
    fun refreshAccessToken(baseUrl: String, refreshTokenValue: String): RefreshTokenApiResult = try {
        require(refreshTokenValue.isNotBlank()) { "Refresh-токен не найден." }
        val result = request(
            baseUrl,
            AuthEndpoints.REFRESH,
            payload = JSONObject().put("refreshToken", refreshTokenValue)
        )
        if (result.status in 200..299) {
            val jwt = accessToken(result)
            val rotatedRefresh = refreshToken(result)
            if (jwt.isNullOrBlank() || rotatedRefresh.isNullOrBlank()) {
                val missing = buildList {
                    if (jwt.isNullOrBlank()) add("jwt")
                    if (rotatedRefresh.isNullOrBlank()) add("refreshToken")
                }.joinToString(" и ")
                RefreshTokenApiResult.Failure(
                    result.status,
                    "POST /api/auth/refresh вернул успешный статус, но в JSON отсутствует поле $missing. По контракту backend должен возвращать jwt и новый refreshToken."
                )
            } else {
                RefreshTokenApiResult.Success(jwt, rotatedRefresh, result.status)
            }
        } else RefreshTokenApiResult.Failure(result.status, serverMessage(result, "Не удалось обновить сессию"))
    } catch (error: Exception) {
        RefreshTokenApiResult.Failure(null, networkErrorMessage(error))
    }


    /** Reuses a just-rotated token if several requests receive 401 concurrently. */
    private fun refreshTokenSafely(baseUrl: String, oldRefreshToken: String): RefreshTokenApiResult = synchronized(refreshLock) {
        val cached = lastRefreshResult
        val cacheIsFresh = System.currentTimeMillis() - lastRefreshAtMillis < 30_000L
        if (lastRefreshSourceToken == oldRefreshToken && cached != null && cacheIsFresh) {
            return@synchronized cached
        }
        when (val refreshed = refreshAccessToken(baseUrl, oldRefreshToken)) {
            is RefreshTokenApiResult.Success -> {
                lastRefreshSourceToken = oldRefreshToken
                lastRefreshResult = refreshed
                lastRefreshAtMillis = System.currentTimeMillis()
                refreshed
            }
            is RefreshTokenApiResult.Failure -> {
                lastRefreshSourceToken = null
                lastRefreshResult = null
                lastRefreshAtMillis = 0L
                refreshed
            }
        }
    }

    /** Sends an authenticated request; on 401 refreshes once and retries the original request. */
    private fun requestAuthorized(
        baseUrl: String,
        path: String,
        method: String,
        payload: JSONObject?,
        accessTokenValue: String,
        storedRefreshToken: String?
    ): AuthorizedHttpResult {
        var response = request(baseUrl, path, method, payload, accessTokenValue)
        if (response.status != 401 || storedRefreshToken.isNullOrBlank()) {
            return AuthorizedHttpResult(response)
        }

        when (val refreshed = refreshTokenSafely(baseUrl, storedRefreshToken)) {
            is RefreshTokenApiResult.Success -> {
                // Logout must send the rotated refresh token on its retried request.
                val retryPayload = if (path == AuthEndpoints.LOGOUT) {
                    JSONObject().put("refreshToken", refreshed.refreshToken)
                } else payload
                response = request(baseUrl, path, method, retryPayload, refreshed.accessToken)
                return AuthorizedHttpResult(
                    response,
                    renewedAccessToken = refreshed.accessToken,
                    renewedRefreshToken = refreshed.refreshToken
                )
            }
            is RefreshTokenApiResult.Failure -> return AuthorizedHttpResult(
                response.copy(status = refreshed.httpStatus ?: 503),
                refreshError = "Не удалось обновить сессию после HTTP 401. ${refreshed.message}"
            )
        }
    }


    /** Authenticated request variant for endpoints whose body is a top-level JSON array. */
    private fun requestAuthorizedRaw(
        baseUrl: String, path: String, method: String, rawPayload: String,
        accessTokenValue: String, storedRefreshToken: String?
    ): AuthorizedHttpResult {
        var response = requestRaw(baseUrl, path, method, rawPayload, accessTokenValue)
        if (response.status != 401 || storedRefreshToken.isNullOrBlank()) return AuthorizedHttpResult(response)
        return when (val refreshed = refreshTokenSafely(baseUrl, storedRefreshToken)) {
            is RefreshTokenApiResult.Success -> {
                response = requestRaw(baseUrl, path, method, rawPayload, refreshed.accessToken)
                AuthorizedHttpResult(response, refreshed.accessToken, refreshed.refreshToken)
            }
            is RefreshTokenApiResult.Failure -> AuthorizedHttpResult(
                response.copy(status = refreshed.httpStatus ?: 503), refreshError = "Не удалось обновить сессию после HTTP 401. ${refreshed.message}"
            )
        }
    }

    /**
     * Executes a feature API request with Bearer authentication and the same one-time
     * refresh-and-retry behavior used by the account endpoints.
     */
    fun executeAuthorizedJsonRequest(
        baseUrl: String,
        path: String,
        method: String,
        payload: JSONObject? = null,
        accessTokenValue: String,
        storedRefreshToken: String?
    ): AuthorizedApiResponse = try {
        val result = requestAuthorized(
            baseUrl = baseUrl,
            path = path,
            method = method,
            payload = payload,
            accessTokenValue = accessTokenValue,
            storedRefreshToken = storedRefreshToken
        )
        val response = result.response
        val success = response.status in 200..299
        AuthorizedApiResponse(
            httpStatus = response.status,
            body = response.body,
            message = if (success) "" else result.refreshError
                ?: serverMessage(response, "Не удалось выполнить запрос к серверу"),
            fieldErrors = fieldErrors(response),
            renewedAccessToken = result.renewedAccessToken,
            renewedRefreshToken = result.renewedRefreshToken
        )
    } catch (error: Exception) {
        AuthorizedApiResponse(
            httpStatus = null,
            body = "",
            message = networkErrorMessage(error)
        )
    }

    /** POST /api/auth/logout with JWT in Authorization and refreshToken in JSON. */
    fun logout(baseUrl: String, accessToken: String, refreshToken: String?): AuthActionApiResult = try {
        require(!refreshToken.isNullOrBlank()) { "Refresh-токен не найден. Выполни вход заново." }
        val payload = JSONObject().put("refreshToken", refreshToken)
        val result = requestAuthorized(
            baseUrl,
            AuthEndpoints.LOGOUT,
            method = "POST",
            payload = payload,
            accessTokenValue = accessToken,
            storedRefreshToken = refreshToken
        )
        if (result.response.status in 200..299) {
            AuthActionApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        } else {
            AuthActionApiResult.Failure(
                result.response.status,
                result.refreshError ?: serverMessage(result.response, "Не удалось завершить сессию на сервере"),
                result.renewedAccessToken,
                result.renewedRefreshToken
            )
        }
    } catch (error: Exception) {
        AuthActionApiResult.Failure(null, networkErrorMessage(error))
    }

    /** GET /api/users/me with automatic refresh + one retry after HTTP 401. */
    fun getCurrentUserName(
        baseUrl: String,
        jwt: String,
        storedRefreshToken: String? = null
    ): CurrentUserApiResult = try {
        val result = requestAuthorized(
            baseUrl,
            AuthEndpoints.CURRENT_USER,
            method = "GET",
            payload = null,
            accessTokenValue = jwt,
            storedRefreshToken = storedRefreshToken
        )
        if (result.response.status !in 200..299) {
            CurrentUserApiResult.Failure(
                result.response.status,
                result.refreshError ?: serverMessage(result.response, "Не удалось получить профиль"),
                result.renewedAccessToken,
                result.renewedRefreshToken
            )
        } else {
            val json = result.response.json()
            if (json == null) CurrentUserApiResult.Failure(result.response.status, "Сервер вернул пустой или некорректный JSON профиля.", result.renewedAccessToken, result.renewedRefreshToken)
            else CurrentUserApiResult.Success(parseUserProfile(json), result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        }
    } catch (error: Exception) {
        CurrentUserApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /api/users/me/email-confirm. A JWT is required by the 18.11 backend contract. */
    fun requestCurrentUserEmailConfirmation(
        baseUrl: String,
        accessTokenValue: String,
        storedRefreshToken: String?,
        newEmail: String
    ): AuthActionApiResult = try {
        require(accessTokenValue.isNotBlank()) { "Сначала войдите в приложение." }
        require(newEmail.isNotBlank()) { "Введите новый адрес электронной почты." }
        val result = requestAuthorized(
            baseUrl,
            AuthEndpoints.CONFIRM_CURRENT_USER_EMAIL,
            method = "POST",
            payload = JSONObject().put("newEmail", newEmail.trim()),
            accessTokenValue = accessTokenValue,
            storedRefreshToken = storedRefreshToken
        )
        if (result.response.status in 200..299) {
            AuthActionApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        } else {
            AuthActionApiResult.Failure(
                result.response.status,
                result.refreshError ?: serverMessage(result.response, "Не удалось отправить код на новую почту"),
                result.renewedAccessToken,
                result.renewedRefreshToken,
                fieldErrors(result.response)
            )
        }
    } catch (error: Exception) {
        AuthActionApiResult.Failure(null, networkErrorMessage(error))
    }

    /**
     * PUT /api/users/me. Only non-blank changed values are included; the backend ignores
     * null/empty values. Email changes must include a code previously requested from
     * POST /api/users/me/email-confirm.
     */
    fun updateCurrentUserProfile(
        baseUrl: String,
        accessTokenValue: String,
        update: ProfileUpdateRequest,
        storedRefreshToken: String? = null
    ): AuthActionApiResult = try {
        require(accessTokenValue.isNotBlank()) { "Сначала войдите в приложение." }
        require(update.hasChanges) { "Нет изменений для сохранения." }
        if (!update.newEmail.isNullOrBlank()) {
            require(!update.emailCode.isNullOrBlank()) { "Для изменения почты сначала запроси и введи код подтверждения." }
        }
        val payload = JSONObject().apply {
            update.newLogin?.trim()?.takeIf { it.isNotEmpty() }?.let { put("newLogin", it) }
            update.newNickname?.trim()?.takeIf { it.isNotEmpty() }?.let { put("newNickname", it) }
            update.newEmail?.trim()?.takeIf { it.isNotEmpty() }?.let { put("newEmail", it) }
            update.emailCode?.trim()?.takeIf { it.isNotEmpty() && !update.newEmail.isNullOrBlank() }?.let { put("emailCode", it) }
            update.newPhone?.trim()?.takeIf { it.isNotEmpty() }?.let { put("newPhone", it) }
            update.newPassword?.takeIf { it.isNotEmpty() }?.let { put("newPassword", it) }
            update.weight?.let { put("weight", it) }
            update.height?.let { put("height", it) }
        }
        val result = requestAuthorized(
            baseUrl,
            AuthEndpoints.UPDATE_CURRENT_USER,
            method = "PUT",
            payload = payload,
            accessTokenValue = accessTokenValue,
            storedRefreshToken = storedRefreshToken
        )
        if (result.response.status in 200..299) {
            AuthActionApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        } else {
            AuthActionApiResult.Failure(
                result.response.status,
                result.refreshError ?: serverMessage(result.response, "Не удалось сохранить профиль"),
                result.renewedAccessToken,
                result.renewedRefreshToken,
                fieldErrors(result.response)
            )
        }
    } catch (error: Exception) {
        AuthActionApiResult.Failure(null, networkErrorMessage(error))
    }

    /** GET /api/tags. The backend returns a plain JSON array of {id, name}. */
    fun getTags(baseUrl: String, jwt: String, storedRefreshToken: String?): TagListApiResult = try {
        val result = requestAuthorized(
            baseUrl, AuthEndpoints.TAGS, method = "GET", payload = null,
            accessTokenValue = jwt, storedRefreshToken = storedRefreshToken
        )
        if (result.response.status !in 200..299) {
            TagListApiResult.Failure(
                result.response.status,
                result.refreshError ?: serverMessage(result.response, "Не удалось загрузить теги"),
                result.renewedAccessToken, result.renewedRefreshToken
            )
        } else {
            val array = result.response.jsonArray() ?: result.response.json()?.let { root ->
                root.optJSONArray("data") ?: root.optJSONArray("items") ?: root.optJSONArray("tags")
            }
            if (array == null) TagListApiResult.Failure(
                result.response.status, "Сервер вернул некорректный список тегов.",
                result.renewedAccessToken, result.renewedRefreshToken
            ) else {
                val tags = buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val id = item.optInt("id", 0)
                        val name = item.optString("name", "").trim()
                        if (id > 0 && name.isNotBlank()) add(WorkoutTag(id, name))
                    }
                }
                TagListApiResult.Success(tags, result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
            }
        }
    } catch (error: Exception) {
        TagListApiResult.Failure(null, networkErrorMessage(error))
    }

    /** GET /api/tags/{id}. */
    fun getTagById(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int): TagListApiResult = try {
        require(id > 0) { "Некорректный ID тега." }
        val result = requestAuthorized(
            baseUrl, "${AuthEndpoints.TAGS}/$id", method = "GET", payload = null,
            accessTokenValue = jwt, storedRefreshToken = storedRefreshToken
        )
        if (result.response.status !in 200..299) TagListApiResult.Failure(
            result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось загрузить тег"),
            result.renewedAccessToken, result.renewedRefreshToken
        ) else {
            val root = result.response.json()
            val item = root?.optJSONObject("data") ?: root?.optJSONObject("tag") ?: root
            val tag = item?.let { WorkoutTag(it.optInt("id", 0), it.optString("name", "").trim()) }
            if (tag == null || tag.id <= 0 || tag.name.isBlank()) TagListApiResult.Failure(
                result.response.status, "Сервер вернул некорректный тег.",
                result.renewedAccessToken, result.renewedRefreshToken
            ) else TagListApiResult.Success(listOf(tag), result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        }
    } catch (error: Exception) {
        TagListApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /api/tags. The server enforces the ADMIN role. */
    fun createTag(baseUrl: String, jwt: String, storedRefreshToken: String?, tag: TagUpsertRequest): TagMutationApiResult =
        mutateTag(baseUrl, jwt, storedRefreshToken, AuthEndpoints.TAGS, "POST", tag)

    /** PUT /api/tags/{id}; the backend replaces code/name but preserves the internal ID. */
    fun updateTag(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int, tag: TagUpsertRequest): TagMutationApiResult = try {
        require(id > 0) { "Некорректный ID тега." }
        mutateTag(baseUrl, jwt, storedRefreshToken, "${AuthEndpoints.TAGS}/$id", "PUT", tag)
    } catch (error: Exception) {
        TagMutationApiResult.Failure(null, networkErrorMessage(error))
    }

    private fun mutateTag(
        baseUrl: String, jwt: String, storedRefreshToken: String?, path: String, method: String,
        tag: TagUpsertRequest
    ): TagMutationApiResult = try {
        require(jwt.isNotBlank()) { "Сначала войдите в приложение." }
        require(tag.code.isNotBlank() && tag.code.length <= 50) { "Код тега обязателен и не должен превышать 50 символов." }
        require(tag.name.isNotBlank() && tag.name.length <= 100) { "Название тега обязательно и не должно превышать 100 символов." }
        val payload = JSONObject().put("code", tag.code.trim()).put("name", tag.name.trim())
        val result = requestAuthorized(baseUrl, path, method, payload, jwt, storedRefreshToken)
        if (result.response.status in 200..299) TagMutationApiResult.Success(
            result.response.status, result.renewedAccessToken, result.renewedRefreshToken
        ) else TagMutationApiResult.Failure(
            result.response.status,
            result.refreshError ?: serverMessage(result.response, "Не удалось сохранить тег"),
            fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken
        )
    } catch (error: Exception) {
        TagMutationApiResult.Failure(null, networkErrorMessage(error))
    }

    /** DELETE /api/tags/{id}. The server enforces the ADMIN role. */
    fun deleteTag(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int): TagMutationApiResult = try {
        require(id > 0) { "Некорректный ID тега." }
        val result = requestAuthorized(
            baseUrl, "${AuthEndpoints.TAGS}/$id", method = "DELETE", payload = null,
            accessTokenValue = jwt, storedRefreshToken = storedRefreshToken
        )
        if (result.response.status in 200..299) TagMutationApiResult.Success(
            result.response.status, result.renewedAccessToken, result.renewedRefreshToken
        ) else TagMutationApiResult.Failure(
            result.response.status,
            result.refreshError ?: serverMessage(result.response, "Не удалось удалить тег"),
            fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken
        )
    } catch (error: Exception) {
        TagMutationApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /api/users/me/survey. Survey is created once; weight and height are required. */
    fun createUserSurvey(
        baseUrl: String, jwt: String, storedRefreshToken: String?, survey: UserSurveyRequest
    ): SurveyApiResult = try {
        require(survey.weight in 0..700) { "Вес должен быть в диапазоне от 0 до 700 кг." }
        require(survey.height in 0..300) { "Рост должен быть в диапазоне от 0 до 300 см." }
        val payload = JSONObject().apply {
            put("weight", survey.weight)
            put("height", survey.height)
            survey.goal?.trim()?.takeIf { it.isNotEmpty() }?.let { put("goal", it) }
            if (survey.recommendedTagsId.isNotEmpty()) {
                put("recommendedTagsId", JSONArray().apply { survey.recommendedTagsId.distinct().forEach { put(it) } })
            }
            if (survey.excludedTagsId.isNotEmpty()) {
                put("excludedTagsId", JSONArray().apply { survey.excludedTagsId.distinct().forEach { put(it) } })
            }
        }
        val result = requestAuthorized(
            baseUrl, AuthEndpoints.USER_SURVEY, method = "POST", payload = payload,
            accessTokenValue = jwt, storedRefreshToken = storedRefreshToken
        )
        if (result.response.status in 200..299) SurveyApiResult.Success(
            result.response.status, result.renewedAccessToken, result.renewedRefreshToken
        ) else SurveyApiResult.Failure(
            result.response.status,
            result.refreshError ?: serverMessage(result.response, "Не удалось сохранить анкету"),
            result.renewedAccessToken, result.renewedRefreshToken, fieldErrors(result.response)
        )
    } catch (error: Exception) {
        SurveyApiResult.Failure(null, networkErrorMessage(error))
    }

    /** GET /api/users/me/goal. */
    fun getUserGoal(baseUrl: String, jwt: String, storedRefreshToken: String?): GoalApiResult = try {
        val result = requestAuthorized(baseUrl, AuthEndpoints.USER_GOAL, "GET", null, jwt, storedRefreshToken)
        if (result.response.status !in 200..299) GoalApiResult.Failure(
            result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось загрузить цель"),
            result.renewedAccessToken, result.renewedRefreshToken
        ) else {
            val json = result.response.json()
            GoalApiResult.Success(json?.optString("goal")?.takeUnless { it.equals("null", true) }, result.response.status,
                result.renewedAccessToken, result.renewedRefreshToken)
        }
    } catch (error: Exception) { GoalApiResult.Failure(null, networkErrorMessage(error)) }

    /** PUT /api/users/me/goal. An empty goal is sent as null per the contract. */
    fun updateUserGoal(baseUrl: String, jwt: String, storedRefreshToken: String?, goal: String?): SurveyApiResult = try {
        val payload = JSONObject().put("goal", goal?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
        val result = requestAuthorized(baseUrl, AuthEndpoints.USER_GOAL, "PUT", payload, jwt, storedRefreshToken)
        if (result.response.status in 200..299) SurveyApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        else SurveyApiResult.Failure(result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось изменить цель"), result.renewedAccessToken, result.renewedRefreshToken, fieldErrors(result.response))
    } catch (error: Exception) { SurveyApiResult.Failure(null, networkErrorMessage(error)) }

    fun getRecommendedTags(baseUrl: String, jwt: String, storedRefreshToken: String?): UserTagIdsApiResult =
        getUserTagIds(baseUrl, jwt, storedRefreshToken, AuthEndpoints.USER_RECOMMENDED_TAGS)

    fun getExcludedTags(baseUrl: String, jwt: String, storedRefreshToken: String?): UserTagIdsApiResult =
        getUserTagIds(baseUrl, jwt, storedRefreshToken, AuthEndpoints.USER_EXCLUDED_TAGS)

    private fun getUserTagIds(baseUrl: String, jwt: String, storedRefreshToken: String?, path: String): UserTagIdsApiResult = try {
        val result = requestAuthorized(baseUrl, path, "GET", null, jwt, storedRefreshToken)
        if (result.response.status !in 200..299) UserTagIdsApiResult.Failure(
            result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось загрузить выбранные теги"),
            result.renewedAccessToken, result.renewedRefreshToken
        ) else {
            val ids = result.response.json()?.optJSONArray("tagsId")
            val parsed = buildList { if (ids != null) for (index in 0 until ids.length()) ids.optInt(index).takeIf { it > 0 }?.let(::add) }
            UserTagIdsApiResult.Success(parsed, result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        }
    } catch (error: Exception) { UserTagIdsApiResult.Failure(null, networkErrorMessage(error)) }

    fun updateRecommendedTags(baseUrl: String, jwt: String, storedRefreshToken: String?, tagIds: List<Int>): SurveyApiResult =
        updateUserTagIds(baseUrl, jwt, storedRefreshToken, AuthEndpoints.USER_RECOMMENDED_TAGS, tagIds)

    fun updateExcludedTags(baseUrl: String, jwt: String, storedRefreshToken: String?, tagIds: List<Int>): SurveyApiResult =
        updateUserTagIds(baseUrl, jwt, storedRefreshToken, AuthEndpoints.USER_EXCLUDED_TAGS, tagIds)

    private fun updateUserTagIds(baseUrl: String, jwt: String, storedRefreshToken: String?, path: String, tagIds: List<Int>): SurveyApiResult = try {
        val payload = JSONObject().put("tagsId", JSONArray().apply { tagIds.distinct().filter { it > 0 }.forEach { put(it) } })
        val result = requestAuthorized(baseUrl, path, "PUT", payload, jwt, storedRefreshToken)
        if (result.response.status in 200..299) SurveyApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        else SurveyApiResult.Failure(result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось сохранить выбранные теги"), result.renewedAccessToken, result.renewedRefreshToken, fieldErrors(result.response))
    } catch (error: Exception) { SurveyApiResult.Failure(null, networkErrorMessage(error)) }

    /** GET /api/partners. The response is a JSON array of partner objects. */
    fun getPartners(baseUrl: String, jwt: String, storedRefreshToken: String?): PartnerListApiResult = try {
        val result = requestAuthorized(
            baseUrl, AuthEndpoints.PARTNERS, method = "GET", payload = null,
            accessTokenValue = jwt, storedRefreshToken = storedRefreshToken
        )
        if (result.response.status !in 200..299) {
            PartnerListApiResult.Failure(
                result.response.status,
                result.refreshError ?: serverMessage(result.response, "Не удалось загрузить партнёров"),
                result.renewedAccessToken, result.renewedRefreshToken
            )
        } else {
            val array = result.response.jsonArray()
                ?: result.response.json()?.let { obj ->
                    obj.optJSONArray("data") ?: obj.optJSONArray("items") ?: obj.optJSONArray("partners")
                }
            if (array == null) PartnerListApiResult.Failure(
                result.response.status, "Сервер вернул некорректный список партнёров.",
                result.renewedAccessToken, result.renewedRefreshToken
            ) else {
                val parsed = buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        add(parsePartner(item))
                    }
                }
                PartnerListApiResult.Success(parsed, result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
            }
        }
    } catch (error: Exception) {
        PartnerListApiResult.Failure(null, networkErrorMessage(error))
    }

    /** GET /api/partners/{id}. */
    fun getPartnerById(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int): PartnerDetailsApiResult = try {
        require(id > 0) { "Некорректный ID партнёра." }
        val result = requestAuthorized(
            baseUrl, "${AuthEndpoints.PARTNERS}/$id", method = "GET", payload = null,
            accessTokenValue = jwt, storedRefreshToken = storedRefreshToken
        )
        if (result.response.status !in 200..299) {
            PartnerDetailsApiResult.Failure(
                result.response.status,
                result.refreshError ?: serverMessage(result.response, "Не удалось загрузить партнёра"),
                result.renewedAccessToken, result.renewedRefreshToken
            )
        } else {
            val json = result.response.json()
            val partnerJson = json?.optJSONObject("data") ?: json?.optJSONObject("partner") ?: json
            if (partnerJson == null) PartnerDetailsApiResult.Failure(
                result.response.status, "Сервер вернул некорректные данные партнёра.",
                result.renewedAccessToken, result.renewedRefreshToken
            ) else PartnerDetailsApiResult.Success(
                parsePartner(partnerJson), result.response.status,
                result.renewedAccessToken, result.renewedRefreshToken
            )
        }
    } catch (error: Exception) {
        PartnerDetailsApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /api/partners. Backend enforces role ADMIN; HTTP 403 is surfaced to the UI. */
    fun createPartner(baseUrl: String, jwt: String, storedRefreshToken: String?, partner: PartnerUpsertRequest): PartnerMutationApiResult =
        mutatePartner(baseUrl, jwt, storedRefreshToken, AuthEndpoints.PARTNERS, "POST", partner)

    /** PUT /api/partners/{id}; full replacement per backend contract. */
    fun updatePartner(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int, partner: PartnerUpsertRequest): PartnerMutationApiResult =
        mutatePartner(baseUrl, jwt, storedRefreshToken, "${AuthEndpoints.PARTNERS}/$id", "PUT", partner)

    private fun mutatePartner(
        baseUrl: String, jwt: String, storedRefreshToken: String?, path: String, method: String,
        partner: PartnerUpsertRequest
    ): PartnerMutationApiResult = try {
        require(jwt.isNotBlank()) { "Сначала войдите в приложение." }
        require(partner.name.isNotBlank()) { "Введите название партнёра." }
        require(partner.logo.isNotBlank()) { "Укажите логотип партнёра." }
        require(partner.contactEmail.isNotBlank()) { "Введите контактную почту." }
        require(partner.contactPhone.isNotBlank()) { "Введите контактный телефон." }
        val payload = JSONObject().apply {
            put("name", partner.name.trim())
            put("logo", partner.logo.trim())
            put("contactName", partner.contactName.trim())
            put("contactEmail", partner.contactEmail.trim())
            put("contactPhone", partner.contactPhone.trim())
        }
        val result = requestAuthorized(
            baseUrl, path, method, payload, jwt, storedRefreshToken
        )
        if (result.response.status in 200..299) PartnerMutationApiResult.Success(
            result.response.status, result.renewedAccessToken, result.renewedRefreshToken
        ) else PartnerMutationApiResult.Failure(
            result.response.status,
            result.refreshError ?: serverMessage(result.response, "Не удалось сохранить партнёра"),
            fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken
        )
    } catch (error: Exception) {
        PartnerMutationApiResult.Failure(null, networkErrorMessage(error))
    }

    /** DELETE /api/partners/{id}. */
    fun deletePartner(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int): PartnerMutationApiResult = try {
        require(id > 0) { "Некорректный ID партнёра." }
        val result = requestAuthorized(
            baseUrl, "${AuthEndpoints.PARTNERS}/$id", method = "DELETE", payload = null,
            accessTokenValue = jwt, storedRefreshToken = storedRefreshToken
        )
        if (result.response.status in 200..299) PartnerMutationApiResult.Success(
            result.response.status, result.renewedAccessToken, result.renewedRefreshToken
        ) else PartnerMutationApiResult.Failure(
            result.response.status,
            result.refreshError ?: serverMessage(result.response, "Не удалось удалить партнёра"),
            fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken
        )
    } catch (error: Exception) {
        PartnerMutationApiResult.Failure(null, networkErrorMessage(error))
    }

    /** POST /api/exercises and PUT /api/exercises/{id}. */
    fun createExercise(baseUrl: String, jwt: String, storedRefreshToken: String?, exercise: ExerciseUpsertRequest): CatalogMutationApiResult =
        mutateExercise(baseUrl, jwt, storedRefreshToken, AuthEndpoints.EXERCISES, "POST", exercise)

    fun updateExercise(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int, exercise: ExerciseUpsertRequest): CatalogMutationApiResult =
        mutateExercise(baseUrl, jwt, storedRefreshToken, "${AuthEndpoints.EXERCISES}/$id", "PUT", exercise)

    fun deleteExercise(baseUrl: String, jwt: String, storedRefreshToken: String?, id: Int): CatalogMutationApiResult =
        deleteCatalogItem(baseUrl, jwt, storedRefreshToken, "${AuthEndpoints.EXERCISES}/$id", "упражнение")

    private fun mutateExercise(
        baseUrl: String, jwt: String, storedRefreshToken: String?, path: String, method: String,
        exercise: ExerciseUpsertRequest
    ): CatalogMutationApiResult = try {
        require(exercise.name.isNotBlank() && exercise.name.length <= 255) { "Название обязательно и не длиннее 255 символов." }
        require(exercise.animation.isNotBlank() && exercise.animation.length <= 255 && isHttpUrl(exercise.animation)) { "Укажите корректную ссылку на анимацию длиной до 255 символов." }
        require(exercise.defaultCalories > 0.0 && exercise.defaultCalories.isFinite()) { "Калории должны быть числом больше нуля." }
        require(exercise.reward > 0) { "Награда должна быть целым числом больше нуля." }
        val payload = JSONObject().apply {
            put("name", exercise.name.trim())
            put("description", exercise.description.trim())
            put("Animation", exercise.animation.trim())
            put("DefaultCalories", exercise.defaultCalories)
            put("Reward", exercise.reward)
        }
        val result = requestAuthorized(baseUrl, path, method, payload, jwt, storedRefreshToken)
        if (result.response.status in 200..299) CatalogMutationApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        else CatalogMutationApiResult.Failure(result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось сохранить упражнение"), fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken)
    } catch (error: Exception) { CatalogMutationApiResult.Failure(null, networkErrorMessage(error)) }

    /** POST /api/tasks and PUT /api/tasks/{id}. */
    fun createTask(baseUrl: String, jwt: String, storedRefreshToken: String?, task: TaskUpsertRequest): CatalogMutationApiResult =
        mutateTask(baseUrl, jwt, storedRefreshToken, AuthEndpoints.TASKS, "POST", task)

    fun updateTask(baseUrl: String, jwt: String, storedRefreshToken: String?, id: String, task: TaskUpsertRequest): CatalogMutationApiResult =
        mutateTask(baseUrl, jwt, storedRefreshToken, "${AuthEndpoints.TASKS}/$id", "PUT", task)

    fun deleteTask(baseUrl: String, jwt: String, storedRefreshToken: String?, id: String): CatalogMutationApiResult =
        deleteCatalogItem(baseUrl, jwt, storedRefreshToken, "${AuthEndpoints.TASKS}/$id", "задание")

    private fun mutateTask(
        baseUrl: String, jwt: String, storedRefreshToken: String?, path: String, method: String,
        task: TaskUpsertRequest
    ): CatalogMutationApiResult = try {
        require(task.name.isNotBlank() && task.name.length <= 255) { "Название задания обязательно и не длиннее 255 символов." }
        require(task.estimatedDurationMinutes > 0) { "Длительность должна быть больше нуля." }
        require(task.coverImage.isNotBlank() && task.coverImage.length <= 255 && isHttpUrl(task.coverImage)) { "Укажите корректную ссылку на обложку длиной до 255 символов." }
        val payload = JSONObject().apply {
            put("name", task.name.trim())
            put("description", task.description.trim())
            put("estimatedDurationMinutes", task.estimatedDurationMinutes)
            put("coverImage", task.coverImage.trim())
        }
        val result = requestAuthorized(baseUrl, path, method, payload, jwt, storedRefreshToken)
        if (result.response.status in 200..299) CatalogMutationApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        else CatalogMutationApiResult.Failure(result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось сохранить задание"), fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken)
    } catch (error: Exception) { CatalogMutationApiResult.Failure(null, networkErrorMessage(error)) }

    /** PUT /api/tasks/{id}/exercises. The order of the array is the exercise order. */
    fun updateTaskExercises(baseUrl: String, jwt: String, storedRefreshToken: String?, taskId: String, links: List<TaskExerciseLink>): CatalogMutationApiResult = try {
        require(links.all { it.exerciseId > 0 && it.repeats > 0 }) { "У каждого упражнения должно быть задано положительное число повторений." }
        require(links.map { it.exerciseId }.distinct().size == links.size) { "Одно упражнение нельзя добавить в задание дважды." }
        val payload = JSONArray().apply { links.forEach { link -> put(JSONObject().put("exerciseId", link.exerciseId).put("repeats", link.repeats)) } }
        // The endpoint contract requires a raw JSON array rather than an object.
        val response = requestAuthorizedRaw(baseUrl, "${AuthEndpoints.TASKS}/$taskId/exercises", "PUT", payload.toString(), jwt, storedRefreshToken)
        if (response.response.status in 200..299) CatalogMutationApiResult.Success(response.response.status, response.renewedAccessToken, response.renewedRefreshToken)
        else CatalogMutationApiResult.Failure(response.response.status, response.refreshError ?: serverMessage(response.response, "Не удалось обновить состав задания"), fieldErrors(response.response), response.renewedAccessToken, response.renewedRefreshToken)
    } catch (error: Exception) { CatalogMutationApiResult.Failure(null, networkErrorMessage(error)) }

    /** PUT /api/tasks/{id}/tags. */
    fun updateTaskTags(baseUrl: String, jwt: String, storedRefreshToken: String?, taskId: String, tagIds: List<Int>): CatalogMutationApiResult = try {
        val payload = JSONObject().put("tagIds", JSONArray().apply { tagIds.distinct().filter { it > 0 }.forEach { put(it) } })
        val result = requestAuthorized(baseUrl, "${AuthEndpoints.TASKS}/$taskId/tags", "PUT", payload, jwt, storedRefreshToken)
        if (result.response.status in 200..299) CatalogMutationApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        else CatalogMutationApiResult.Failure(result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось обновить теги задания"), fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken)
    } catch (error: Exception) { CatalogMutationApiResult.Failure(null, networkErrorMessage(error)) }

    private fun deleteCatalogItem(baseUrl: String, jwt: String, storedRefreshToken: String?, path: String, itemName: String): CatalogMutationApiResult = try {
        val result = requestAuthorized(baseUrl, path, "DELETE", null, jwt, storedRefreshToken)
        if (result.response.status in 200..299) CatalogMutationApiResult.Success(result.response.status, result.renewedAccessToken, result.renewedRefreshToken)
        else CatalogMutationApiResult.Failure(result.response.status, result.refreshError ?: serverMessage(result.response, "Не удалось удалить $itemName"), fieldErrors(result.response), result.renewedAccessToken, result.renewedRefreshToken)
    } catch (error: Exception) { CatalogMutationApiResult.Failure(null, networkErrorMessage(error)) }

    private fun isHttpUrl(value: String): Boolean = runCatching {
        val url = URL(value.trim())
        (url.protocol == "http" || url.protocol == "https") && !url.host.isNullOrBlank()
    }.getOrDefault(false)

    /**
     * Loads the actual workout catalog from the 02.12 backend contract:
     * GET /api/tasks, GET /api/exercises, GET /api/tags and the per-task
     * /exercises + /tags relations. No local demo records are used here.
     */
    fun getWorkoutCatalog(
        baseUrl: String,
        jwt: String,
        storedRefreshToken: String?
    ): WorkoutCatalogApiResult {
        return try {
        require(jwt.isNotBlank()) { "Для загрузки тренировок необходимо войти в аккаунт." }

        var activeJwt = jwt
        var activeRefresh = storedRefreshToken
        var lastStatus: Int? = null

        fun authorizedGet(path: String): AuthorizedHttpResult {
            val result = requestAuthorized(
                baseUrl = baseUrl,
                path = path,
                method = "GET",
                payload = null,
                accessTokenValue = activeJwt,
                storedRefreshToken = activeRefresh
            )
            lastStatus = result.response.status
            if (!result.renewedAccessToken.isNullOrBlank()) activeJwt = result.renewedAccessToken
            if (!result.renewedRefreshToken.isNullOrBlank()) activeRefresh = result.renewedRefreshToken
            return result
        }

        fun arrayOrWrapped(response: HttpResult, vararg keys: String): JSONArray? {
            response.jsonArray()?.let { return it }
            val root = response.json() ?: return null
            return root.optJSONArray("data")
                ?: keys.firstNotNullOfOrNull { key -> root.optJSONArray(key) }
                ?: root.optJSONObject("data")?.let { data -> keys.firstNotNullOfOrNull { key -> data.optJSONArray(key) } }
        }

        // Tags supply human-readable labels for each task's tagIds.
        val tagResponse = authorizedGet(AuthEndpoints.TAGS)
        if (tagResponse.response.status !in 200..299) return WorkoutCatalogApiResult.Failure(
            tagResponse.response.status,
            tagResponse.refreshError ?: serverMessage(tagResponse.response, "Не удалось загрузить теги тренировок"),
            activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken }
        )
        val tagArray = arrayOrWrapped(tagResponse.response, "tags", "items")
            ?: return WorkoutCatalogApiResult.Failure(tagResponse.response.status, "Сервер вернул некорректный список тегов.", activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken })
        val tags = buildList {
            for (index in 0 until tagArray.length()) {
                val item = tagArray.optJSONObject(index) ?: continue
                val id = item.optInt("id", 0)
                val name = item.optString("name", "").trim()
                if (id > 0 && name.isNotBlank()) add(WorkoutTag(id, name))
            }
        }
        val tagById = tags.associateBy { it.id }

        // Exercise details are separate from tasks; a task only stores exercise IDs + repeats.
        val exerciseResponse = authorizedGet(AuthEndpoints.EXERCISES)
        if (exerciseResponse.response.status !in 200..299) return WorkoutCatalogApiResult.Failure(
            exerciseResponse.response.status,
            exerciseResponse.refreshError ?: serverMessage(exerciseResponse.response, "Не удалось загрузить упражнения"),
            activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken }
        )
        val exerciseArray = arrayOrWrapped(exerciseResponse.response, "exercises", "items")
            ?: return WorkoutCatalogApiResult.Failure(exerciseResponse.response.status, "Сервер вернул некорректный список упражнений.", activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken })
        val exercises = buildList {
            for (index in 0 until exerciseArray.length()) {
                val item = exerciseArray.optJSONObject(index) ?: continue
                val id = item.optInt("id", 0)
                val name = item.optString("name", "").trim()
                if (id <= 0 || name.isBlank()) continue
                add(
                    ServerExercise(
                        id = id,
                        name = name,
                        description = item.optString("descriprion", item.optString("description", "")),
                        animation = item.optString("Animation", item.optString("animation", "")),
                        defaultCalories = item.optDouble("DefaultCalories", item.optDouble("defaultCalories", 0.0)).coerceAtLeast(0.0),
                        reward = item.optInt("Reward", item.optInt("reward", 0)).coerceAtLeast(0)
                    )
                )
            }
        }.associateBy { it.id }

        val taskResponse = authorizedGet(AuthEndpoints.TASKS)
        if (taskResponse.response.status !in 200..299) return WorkoutCatalogApiResult.Failure(
            taskResponse.response.status,
            taskResponse.refreshError ?: serverMessage(taskResponse.response, "Не удалось загрузить список тренировок"),
            activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken }
        )
        val taskArray = arrayOrWrapped(taskResponse.response, "tasks", "items")
            ?: return WorkoutCatalogApiResult.Failure(taskResponse.response.status, "Сервер вернул некорректный список тренировок.", activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken })

        val tasks = mutableListOf<ServerWorkoutTask>()
        for (index in 0 until taskArray.length()) {
            val taskJson = taskArray.optJSONObject(index) ?: continue
            val taskId = taskJson.optString("id", "").trim()
            val taskName = taskJson.optString("name", "").trim()
            if (taskId.isBlank() || taskName.isBlank()) continue

            val linkResponse = authorizedGet("${AuthEndpoints.TASKS}/$taskId/exercises")
            if (linkResponse.response.status !in 200..299) return WorkoutCatalogApiResult.Failure(
                linkResponse.response.status,
                linkResponse.refreshError ?: serverMessage(linkResponse.response, "Не удалось загрузить состав тренировки «$taskName»"),
                activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken }
            )
            val linkArray = arrayOrWrapped(linkResponse.response, "exercises", "items")
                ?: return WorkoutCatalogApiResult.Failure(linkResponse.response.status, "Сервер вернул некорректный состав тренировки «$taskName».", activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken })
            val links = buildList {
                for (linkIndex in 0 until linkArray.length()) {
                    val link = linkArray.optJSONObject(linkIndex) ?: continue
                    val exerciseId = link.optInt("exerciseId", 0)
                    val repeats = link.optInt("repeats", 0)
                    if (exerciseId > 0 && repeats > 0) add(TaskExerciseLink(exerciseId, repeats))
                }
            }

            val tagLinkResponse = authorizedGet("${AuthEndpoints.TASKS}/$taskId/tags")
            if (tagLinkResponse.response.status !in 200..299) return WorkoutCatalogApiResult.Failure(
                tagLinkResponse.response.status,
                tagLinkResponse.refreshError ?: serverMessage(tagLinkResponse.response, "Не удалось загрузить теги тренировки «$taskName»"),
                activeJwt.takeIf { it != jwt }, activeRefresh.takeIf { it != storedRefreshToken }
            )
            val tagIdsArray = tagLinkResponse.response.json()?.optJSONArray("tagIds")
                ?: tagLinkResponse.response.json()?.optJSONObject("data")?.optJSONArray("tagIds")
            val taskTagIds = buildList {
                if (tagIdsArray != null) for (tagIndex in 0 until tagIdsArray.length()) {
                    tagIdsArray.optInt(tagIndex).takeIf { it > 0 }?.let(::add)
                }
            }.distinct()
            val exerciseDetails = links.mapNotNull { link -> exercises[link.exerciseId]?.let { it to link.repeats } }
            val steps = exerciseDetails.joinToString("\n") { (exercise, repeats) ->
                "${exercise.name}|Повторений: $repeats"
            }
            val tips = exerciseDetails.map { it.first.description }.filter { it.isNotBlank() }.distinct().joinToString("\n")
            val calories = exerciseDetails.sumOf { (exercise, repeats) -> exercise.defaultCalories * repeats }.toInt().coerceAtLeast(0)
            val reward = exerciseDetails.sumOf { (exercise, _) -> exercise.reward }.coerceAtLeast(0)
            val tagNames = taskTagIds.mapNotNull { id -> tagById[id]?.name ?: "Тег #$id" }

            tasks += ServerWorkoutTask(
                id = taskId,
                name = taskName,
                description = taskJson.optString("description", "").trim(),
                estimatedDurationMinutes = taskJson.optInt("estimatedDurationMinutes", 0).coerceAtLeast(0),
                coverImage = taskJson.optString("coverImage", "").trim(),
                tags = tagNames,
                tagIds = taskTagIds,
                exerciseSteps = steps,
                exerciseTips = tips,
                estimatedCalories = calories,
                reward = reward,
                exerciseLinks = links,
                exerciseDetails = exerciseDetails.map { (exercise, repeats) ->
                    TaskExerciseDetails(
                        exerciseId = exercise.id,
                        name = exercise.name,
                        description = exercise.description,
                        animation = exercise.animation,
                        defaultCalories = exercise.defaultCalories,
                        reward = exercise.reward,
                        repeats = repeats
                    )
                }
            )
        }

        WorkoutCatalogApiResult.Success(
            tasks = tasks,
            tags = tags,
            exercises = exercises.values.sortedBy { it.id },
            httpStatus = lastStatus ?: 200,
            renewedAccessToken = activeJwt.takeIf { it != jwt },
            renewedRefreshToken = activeRefresh.takeIf { it != storedRefreshToken }
        )
        } catch (error: Exception) {
            WorkoutCatalogApiResult.Failure(null, networkErrorMessage(error))
        }
    }

    private fun parsePartner(json: JSONObject): Partner = Partner(
        id = json.optInt("id", 0),
        name = json.optString("name", ""),
        logo = json.optString("logo", ""),
        contactName = json.optString("contactName", ""),
        contactEmail = json.optString("contactEmail", ""),
        contactPhone = json.optString("contactPhone", "")
    )

    private fun parseUserProfile(root: JSONObject): UserProfile {
        val data = root.optJSONObject("data") ?: root
        val user = data.optJSONObject("user") ?: root.optJSONObject("user") ?: data
        val profile = user.optJSONObject("profile") ?: data.optJSONObject("profile")
        val stats = user.optJSONObject("stats") ?: profile?.optJSONObject("stats") ?: data.optJSONObject("stats") ?: root.optJSONObject("stats")
            ?: user.optJSONObject("statistics") ?: profile?.optJSONObject("statistics") ?: data.optJSONObject("statistics") ?: root.optJSONObject("statistics")
        val sources = listOfNotNull(user, profile, data, root, stats).distinct()

        fun string(vararg names: String): String {
            for (source in sources) for (name in names) {
                val value = source.opt(name) ?: continue
                val text = when (value) {
                    is String -> value.trim()
                    is Number, is Boolean -> value.toString()
                    else -> ""
                }
                if (text.isNotBlank() && !text.equals("null", ignoreCase = true)) return text
            }
            return ""
        }

        fun integer(vararg names: String): Int {
            for (source in sources) for (name in names) {
                val value = source.opt(name) ?: continue
                val parsed = when (value) {
                    is Number -> value.toInt()
                    is String -> value.replace(" ", "").toIntOrNull()
                    else -> null
                }
                if (parsed != null) return parsed.coerceAtLeast(0)
            }
            return 0
        }

        val activityArray = listOf("activityValues", "activity_values", "weeklyActivity", "weekly_activity", "activityHistory", "activity_history")
            .firstNotNullOfOrNull { key -> sources.firstNotNullOfOrNull { it.optJSONArray(key) } }
        val activity = activityArray?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.opt(index)
                    val value = when (item) {
                        is Number -> item.toInt()
                        is JSONObject -> item.optInt("minutes", item.optInt("count", item.optInt("value", 0)))
                        else -> 0
                    }
                    add(value.coerceAtLeast(0))
                }
            }
        }.orEmpty()
        val coinHistoryArray = listOf(
            "coinBalanceHistory", "coin_balance_history", "sportCoinsHistory", "sport_coins_history",
            "coinHistory", "coin_history", "balanceHistory", "balance_history"
        ).firstNotNullOfOrNull { key -> sources.firstNotNullOfOrNull { it.optJSONArray(key) } }
        val coinHistory = coinHistoryArray?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.opt(index)
                    val value = when (item) {
                        is Number -> item.toInt()
                        is JSONObject -> item.optInt("balance", item.optInt("coins", item.optInt("value", 0)))
                        is String -> item.replace(" ", "").toIntOrNull() ?: 0
                        else -> 0
                    }
                    add(value.coerceAtLeast(0))
                }
            }
        }.orEmpty()

        return UserProfile(
            login = string("login", "username", "userName"),
            email = string("email", "mail"),
            phone = string("phone", "phoneNumber", "phone_number"),
            nickname = string("nickname", "nickName", "nick_name"),
            birthDate = string("birthDate", "birth_date", "dateOfBirth", "date_of_birth"),
            goal = string("goal"),
            height = string("height", "heightCm", "height_cm"),
            weight = string("weight", "weightKg", "weight_kg"),
            gender = string("gender", "sex"),
            totalWorkouts = integer("totalWorkouts", "total_workouts", "workoutsCount", "workouts_count", "completedWorkouts", "completed_workouts", "trainingCount", "training_count", "totalTrainingCount", "total_training_count", "completedSessions", "completed_sessions"),
            sportCoins = integer("sportCoins", "sport_coins", "coins", "balance"),
            totalMinutes = integer("totalMinutes", "total_minutes", "trainingMinutes", "training_minutes", "minutesTrained", "minutes_trained", "totalTrainingMinutes", "total_training_minutes"),
            favoriteCount = integer("favoriteCount", "favorite_count", "favoritesCount", "favorites_count", "favoriteWorkoutsCount", "favorite_workouts_count"),
            activityValues = activity,
            coinBalanceHistory = coinHistory
        )
    }
}
