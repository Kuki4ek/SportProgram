package com.sportakus.auth.data.api

import org.json.JSONArray
import org.json.JSONObject

/** An exercise row stored by the backend for one user's workout session. */
data class ExerciseProgressRecord(
    val exerciseId: Int,
    /** Backend JSON property is intentionally misspelled: exersiceStatus. */
    val exerciseStatus: String,
    val calories: Double
)

data class TaskProgressAnswer(
    val exerciseList: List<ExerciseProgressRecord>,
    val rewardSum: Int
)

data class UserTaskProgressAnswer(
    val taskId: String,
    val exerciseList: List<ExerciseProgressRecord>,
    val taskStatus: String,
    val rewardSum: Int
)

data class UserBoughtItem(
    val name: String,
    val promocode: String,
    val claimedAt: String
)

sealed class UserActivityApiResult<out T> {
    abstract val httpStatus: Int?
    abstract val renewedAccessToken: String?
    abstract val renewedRefreshToken: String?

    data class Success<T>(
        val data: T,
        override val httpStatus: Int,
        override val renewedAccessToken: String? = null,
        override val renewedRefreshToken: String? = null
    ) : UserActivityApiResult<T>()

    data class EmptySuccess(
        override val httpStatus: Int,
        override val renewedAccessToken: String? = null,
        override val renewedRefreshToken: String? = null
    ) : UserActivityApiResult<Nothing>()

    data class Failure(
        override val httpStatus: Int?,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap(),
        override val renewedAccessToken: String? = null,
        override val renewedRefreshToken: String? = null
    ) : UserActivityApiResult<Nothing>()
}

/**
 * Authenticated workout-session and user-purchase APIs from the backend specification dated 23.12.
 * All calls reuse AuthApi's JWT refresh/retry logic and its JSON error parser (including {"error":"..."}).
 */
object UserActivityApi {
    private fun call(
        baseUrl: String,
        path: String,
        method: String,
        accessToken: String,
        refreshToken: String?,
        payload: JSONObject? = null
    ): AuthorizedApiResponse = AuthApi.executeAuthorizedJsonRequest(
        baseUrl = baseUrl,
        path = path,
        method = method,
        payload = payload,
        accessTokenValue = accessToken,
        storedRefreshToken = refreshToken
    )

    fun startTask(
        baseUrl: String, taskId: String, accessToken: String, refreshToken: String?
    ): UserActivityApiResult<Nothing> = emptyMutation(
        baseUrl, "/api/tasks/${pathSegment(taskId)}/start", "POST", null,
        accessToken, refreshToken, "Не удалось начать тренировку"
    )

    fun cancelTask(
        baseUrl: String, taskId: String, accessToken: String, refreshToken: String?
    ): UserActivityApiResult<Nothing> = emptyMutation(
        baseUrl, "/api/tasks/${pathSegment(taskId)}/cancel", "POST", null,
        accessToken, refreshToken, "Не удалось отменить тренировку"
    )

    fun updateTaskProgress(
        baseUrl: String,
        taskId: String,
        exerciseStatuses: Map<Int, String>,
        accessToken: String,
        refreshToken: String?
    ): UserActivityApiResult<Nothing> {
        val allowed = setOf("PENDING", "COMPLETED", "SKIPPED")
        require(exerciseStatuses.isNotEmpty()) { "Передай хотя бы одно упражнение для обновления." }
        require(exerciseStatuses.all { (id, status) -> id > 0 && status.uppercase() in allowed }) {
            "Недопустимый статус упражнения. Используй PENDING, COMPLETED или SKIPPED."
        }
        val payload = JSONObject().put("exerciseList", JSONArray().apply {
            exerciseStatuses.forEach { (exerciseId, status) ->
                put(JSONObject()
                    .put("exerciseId", exerciseId)
                    // Keep the backend's spelling exactly as documented.
                    .put("exersiceStatus", status.uppercase()))
            }
        })
        return emptyMutation(
            baseUrl, "/api/tasks/${pathSegment(taskId)}/progress", "PATCH", payload,
            accessToken, refreshToken, "Не удалось обновить прогресс тренировки"
        )
    }

    fun getTaskProgress(
        baseUrl: String, taskId: String, accessToken: String, refreshToken: String?
    ): UserActivityApiResult<TaskProgressAnswer> {
        val response = call(
            baseUrl, "/api/tasks/${pathSegment(taskId)}/progress", "GET",
            accessToken, refreshToken
        )
        return objectResult(response, "Не удалось загрузить прогресс тренировки", ::parseTaskProgress)
    }

    fun finishTask(
        baseUrl: String,
        taskId: String,
        idempotencyKey: String,
        accessToken: String,
        refreshToken: String?
    ): UserActivityApiResult<Nothing> {
        require(idempotencyKey.isNotBlank() && idempotencyKey.length <= 255) {
            "Ключ завершения тренировки обязателен и должен быть не длиннее 255 символов."
        }
        return emptyMutation(
            baseUrl,
            "/api/tasks/${pathSegment(taskId)}/finish",
            "POST",
            JSONObject().put("idempotencyKey", idempotencyKey),
            accessToken,
            refreshToken,
            "Не удалось завершить тренировку"
        )
    }

    fun getUserTasks(
        baseUrl: String, accessToken: String, refreshToken: String?
    ): UserActivityApiResult<List<UserTaskProgressAnswer>> {
        val response = call(baseUrl, "/api/users/me/tasks", "GET", accessToken, refreshToken)
        if (response.httpStatus == null || response.httpStatus !in 200..299) {
            return failure(response, "Не удалось загрузить историю тренировок")
        }
        return try {
            val array = parseArray(response.body, "tasks", "items", "result")
            val tasks = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(parseUserTask(item))
                }
            }
            UserActivityApiResult.Success(
                tasks,
                response.httpStatus,
                response.renewedAccessToken,
                response.renewedRefreshToken
            )
        } catch (error: Exception) {
            UserActivityApiResult.Failure(
                response.httpStatus,
                "Не удалось разобрать историю тренировок: ${error.message.orEmpty()}",
                renewedAccessToken = response.renewedAccessToken,
                renewedRefreshToken = response.renewedRefreshToken
            )
        }
    }

    fun getBoughtItems(
        baseUrl: String, accessToken: String, refreshToken: String?
    ): UserActivityApiResult<List<UserBoughtItem>> {
        val response = call(baseUrl, "/api/users/me/items", "GET", accessToken, refreshToken)
        if (response.httpStatus == null || response.httpStatus !in 200..299) {
            return failure(response, "Не удалось загрузить купленные товары")
        }
        return try {
            val array = parseArray(response.body, "items", "purchases", "result")
            val items = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        UserBoughtItem(
                            name = item.optStringIgnoreCase("name").orEmpty(),
                            promocode = item.optStringIgnoreCase("promocode").orEmpty(),
                            claimedAt = item.optStringIgnoreCase("claimedAt").orEmpty()
                        )
                    )
                }
            }
            UserActivityApiResult.Success(
                items,
                response.httpStatus,
                response.renewedAccessToken,
                response.renewedRefreshToken
            )
        } catch (error: Exception) {
            UserActivityApiResult.Failure(
                response.httpStatus,
                "Не удалось разобрать список покупок: ${error.message.orEmpty()}",
                renewedAccessToken = response.renewedAccessToken,
                renewedRefreshToken = response.renewedRefreshToken
            )
        }
    }

    private fun emptyMutation(
        baseUrl: String,
        path: String,
        method: String,
        payload: JSONObject?,
        accessToken: String,
        refreshToken: String?,
        fallback: String
    ): UserActivityApiResult<Nothing> {
        val response = call(baseUrl, path, method, accessToken, refreshToken, payload)
        return if (response.httpStatus != null && response.httpStatus in 200..299) {
            UserActivityApiResult.EmptySuccess(
                response.httpStatus,
                response.renewedAccessToken,
                response.renewedRefreshToken
            )
        } else {
            failure(response, fallback)
        }
    }

    private fun <T> objectResult(
        response: AuthorizedApiResponse,
        fallback: String,
        parser: (JSONObject) -> T
    ): UserActivityApiResult<T> {
        if (response.httpStatus == null || response.httpStatus !in 200..299) {
            return failure(response, fallback)
        }
        return try {
            val root = parseObject(response.body)
            val data = root.optJSONObjectIgnoreCase("data") ?: root
            UserActivityApiResult.Success(
                parser(data),
                response.httpStatus,
                response.renewedAccessToken,
                response.renewedRefreshToken
            )
        } catch (error: Exception) {
            UserActivityApiResult.Failure(
                response.httpStatus,
                "$fallback: ${error.message.orEmpty()}",
                renewedAccessToken = response.renewedAccessToken,
                renewedRefreshToken = response.renewedRefreshToken
            )
        }
    }

    private fun failure(response: AuthorizedApiResponse, fallback: String) =
        UserActivityApiResult.Failure(
            response.httpStatus,
            response.message.ifBlank { fallback },
            response.fieldErrors,
            response.renewedAccessToken,
            response.renewedRefreshToken
        )

    private fun parseTaskProgress(json: JSONObject) = TaskProgressAnswer(
        exerciseList = parseExerciseList(json.optJSONArrayIgnoreCase("exerciseList")),
        rewardSum = json.optIntIgnoreCase("rewardSum")
    )

    private fun parseUserTask(json: JSONObject) = UserTaskProgressAnswer(
        taskId = json.optStringIgnoreCase("taskId").orEmpty(),
        exerciseList = parseExerciseList(json.optJSONArrayIgnoreCase("exerciseList")),
        taskStatus = json.optStringIgnoreCase("taskStatus").orEmpty().uppercase(),
        rewardSum = json.optIntIgnoreCase("rewardSum")
    )

    private fun parseExerciseList(array: JSONArray?): List<ExerciseProgressRecord> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(
                    ExerciseProgressRecord(
                        exerciseId = item.optIntIgnoreCase("exerciseId"),
                        exerciseStatus = item.optStringIgnoreCase("exersiceStatus", "exerciseStatus")
                            .orEmpty().uppercase().ifBlank { "PENDING" },
                        calories = item.optDoubleIgnoreCase("calories")
                    )
                )
            }
        }
    }

    private fun parseArray(body: String, vararg wrapperKeys: String): JSONArray {
        val clean = body.trim()
        if (clean.isBlank()) return JSONArray()
        if (clean.startsWith("[")) return JSONArray(clean)
        val root = JSONObject(clean)
        root.optJSONArrayIgnoreCase("data")?.let { return it }
        wrapperKeys.forEach { key ->
            root.optJSONArrayIgnoreCase(key)?.let { return it }
            root.optJSONObjectIgnoreCase(key)?.let { nested ->
                nested.optJSONArrayIgnoreCase("data")?.let { return it }
            }
        }
        throw IllegalArgumentException("Ожидался JSON-массив")
    }

    private fun parseObject(body: String): JSONObject {
        val clean = body.trim()
        if (!clean.startsWith("{")) throw IllegalArgumentException("Ожидался JSON-объект")
        return JSONObject(clean)
    }

    private fun pathSegment(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    private fun JSONObject.optStringIgnoreCase(vararg names: String): String? {
        val keys = keys().asSequence().toList()
        val key = names.firstNotNullOfOrNull { name -> keys.firstOrNull { it.equals(name, true) } } ?: return null
        val value = opt(key)
        return when (value) {
            is String -> value
            is Number, is Boolean -> value.toString()
            else -> null
        }
    }

    private fun JSONObject.optJSONObjectIgnoreCase(name: String): JSONObject? {
        val key = keys().asSequence().firstOrNull { it.equals(name, true) } ?: return null
        return optJSONObject(key)
    }

    private fun JSONObject.optJSONArrayIgnoreCase(name: String): JSONArray? {
        val key = keys().asSequence().firstOrNull { it.equals(name, true) } ?: return null
        return optJSONArray(key)
    }

    private fun JSONObject.optIntIgnoreCase(name: String): Int =
        optStringIgnoreCase(name)?.toDoubleOrNull()?.toInt() ?: 0

    private fun JSONObject.optDoubleIgnoreCase(name: String): Double =
        optStringIgnoreCase(name)?.toDoubleOrNull() ?: 0.0
}
