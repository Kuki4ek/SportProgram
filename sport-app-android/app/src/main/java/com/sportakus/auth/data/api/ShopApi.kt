package com.sportakus.auth.data.api

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection

/** Category returned by GET /api/shop/categories. */
data class ShopCategory(
    val id: Int,
    val name: String,
    val icon: String
)

data class ShopCategoryRequest(
    val name: String,
    val icon: String
)

/** Item returned by GET /api/shop/items. */
data class ShopItem(
    val id: String,
    val partnerId: Int,
    val categoryId: Int,
    val name: String,
    val price: Int,
    val isConsumable: Boolean
)

data class ShopItemRequest(
    val partnerId: Int,
    val categoryId: Int,
    val name: String,
    val price: Int,
    val isConsumable: Boolean = true
)

data class ShopPromocode(
    val id: String,
    val itemId: String,
    val code: String,
    val status: String,
    val claimedByUserId: String? = null,
    val claimedAt: String? = null
)

data class ShopPromocodeRequest(
    val itemId: String,
    val code: String,
    val status: String = "AVAILABLE"
)

data class ShopBuyRequest(val idempotencyKey: String)
data class ShopBuyAnswer(
    val name: String = "",
    val promocode: String,
    val claimedAt: String = ""
)

sealed class ShopApiResult<out T> {
    abstract val httpStatus: Int?
    abstract val renewedAccessToken: String?
    abstract val renewedRefreshToken: String?

    data class Success<T>(
        val data: T,
        override val httpStatus: Int,
        override val renewedAccessToken: String? = null,
        override val renewedRefreshToken: String? = null
    ) : ShopApiResult<T>()

    data class EmptySuccess(
        override val httpStatus: Int,
        override val renewedAccessToken: String? = null,
        override val renewedRefreshToken: String? = null
    ) : ShopApiResult<Nothing>()

    data class Failure(
        override val httpStatus: Int?,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap(),
        override val renewedAccessToken: String? = null,
        override val renewedRefreshToken: String? = null
    ) : ShopApiResult<Nothing>()
}

/**
 * API client for /api/shop. Requests use AuthApi's shared JWT refresh-and-retry logic,
 * so all responses include rotated tokens when the access token had to be refreshed.
 */
object ShopApi {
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

    fun getCategories(baseUrl: String, accessToken: String, refreshToken: String?): ShopApiResult<List<ShopCategory>> =
        listCall(baseUrl, "/api/shop/categories", accessToken, refreshToken, ::parseCategory)

    fun getCategory(
        baseUrl: String, categoryId: Int, accessToken: String, refreshToken: String?
    ): ShopApiResult<ShopCategory> = objectCall(
        call(baseUrl, "/api/shop/categories/$categoryId", "GET", accessToken, refreshToken),
        ::parseCategory,
        "Не удалось получить категорию"
    )

    fun createCategory(
        baseUrl: String, request: ShopCategoryRequest, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/categories", "POST", categoryPayload(request), accessToken, refreshToken,
        "Не удалось создать категорию"
    )

    fun updateCategory(
        baseUrl: String, categoryId: Int, request: ShopCategoryRequest, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/categories/$categoryId", "PUT", categoryPayload(request), accessToken, refreshToken,
        "Не удалось обновить категорию"
    )

    fun deleteCategory(
        baseUrl: String, categoryId: Int, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/categories/$categoryId", "DELETE", null, accessToken, refreshToken,
        "Не удалось удалить категорию"
    )

    fun getItems(baseUrl: String, accessToken: String, refreshToken: String?): ShopApiResult<List<ShopItem>> =
        listCall(baseUrl, "/api/shop/items", accessToken, refreshToken, ::parseItem)

    fun getItem(
        baseUrl: String, itemId: String, accessToken: String, refreshToken: String?
    ): ShopApiResult<ShopItem> = objectCall(
        call(baseUrl, "/api/shop/items/${pathSegment(itemId)}", "GET", accessToken, refreshToken),
        ::parseItem,
        "Не удалось получить товар"
    )

    fun createItem(
        baseUrl: String, request: ShopItemRequest, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/items", "POST", itemPayload(request), accessToken, refreshToken,
        "Не удалось создать товар"
    )

    fun updateItem(
        baseUrl: String, itemId: String, request: ShopItemRequest, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/items/${pathSegment(itemId)}", "PUT", itemPayload(request), accessToken, refreshToken,
        "Не удалось обновить товар"
    )

    fun deleteItem(
        baseUrl: String, itemId: String, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/items/${pathSegment(itemId)}", "DELETE", null, accessToken, refreshToken,
        "Не удалось удалить товар"
    )

    fun createPromocode(
        baseUrl: String, request: ShopPromocodeRequest, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/promocodes", "POST", promocodePayload(request), accessToken, refreshToken,
        "Не удалось создать промокод"
    )

    fun getPromocodes(
        baseUrl: String, accessToken: String, refreshToken: String?
    ): ShopApiResult<List<ShopPromocode>> =
        listCall(baseUrl, "/api/shop/promocodes", accessToken, refreshToken, ::parsePromocode)

    fun getPromocode(
        baseUrl: String, promocodeId: String, accessToken: String, refreshToken: String?
    ): ShopApiResult<ShopPromocode> = objectCall(
        call(baseUrl, "/api/shop/promocodes/${pathSegment(promocodeId)}", "GET", accessToken, refreshToken),
        ::parsePromocode,
        "Не удалось получить промокод"
    )

    fun revokePromocode(
        baseUrl: String, promocodeId: String, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/promocodes/${pathSegment(promocodeId)}/revoke", "POST", null,
        accessToken, refreshToken, "Не удалось отозвать промокод"
    )

    fun restorePromocode(
        baseUrl: String, promocodeId: String, accessToken: String, refreshToken: String?
    ): ShopApiResult<Nothing> = mutate(
        baseUrl, "/api/shop/promocodes/${pathSegment(promocodeId)}/restore", "POST", null,
        accessToken, refreshToken, "Не удалось восстановить промокод"
    )

    fun buyItem(
        baseUrl: String, itemId: String, idempotencyKey: String,
        accessToken: String, refreshToken: String?
    ): ShopApiResult<ShopBuyAnswer> = objectCall(
        call(
            baseUrl,
            "/api/shop/items/${pathSegment(itemId)}/buy",
            "POST",
            accessToken,
            refreshToken,
            JSONObject().put("idempotencyKey", idempotencyKey)
        ),
        { json ->
            ShopBuyAnswer(
                name = json.optIgnoreCase("name").asString().orEmpty(),
                promocode = requiredString(json, "promocode"),
                claimedAt = json.optIgnoreCase("claimedAt").asString().orEmpty()
            )
        },
        "Не удалось купить товар"
    )

    private fun <T> listCall(
        baseUrl: String,
        path: String,
        accessToken: String,
        refreshToken: String?,
        parser: (JSONObject) -> T
    ): ShopApiResult<List<T>> {
        val response = call(baseUrl, path, "GET", accessToken, refreshToken)
        if (response.httpStatus == null || response.httpStatus !in 200..299) return failure(response, "Не удалось загрузить список")
        return try {
            val array = parseArray(response.body)
            val data = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(parser(item))
                }
            }
            ShopApiResult.Success(data, response.httpStatus ?: HttpURLConnection.HTTP_OK,
                response.renewedAccessToken, response.renewedRefreshToken)
        } catch (error: Exception) {
            ShopApiResult.Failure(response.httpStatus, "Не удалось разобрать ответ сервера: ${error.message.orEmpty()}",
                renewedAccessToken = response.renewedAccessToken, renewedRefreshToken = response.renewedRefreshToken)
        }
    }

    private fun <T> objectCall(
        response: AuthorizedApiResponse,
        parser: (JSONObject) -> T,
        fallback: String
    ): ShopApiResult<T> {
        if (response.httpStatus == null || response.httpStatus !in 200..299) return failure(response, fallback)
        return try {
            val json = parseObject(response.body)
            ShopApiResult.Success(parser(json), response.httpStatus ?: HttpURLConnection.HTTP_OK,
                response.renewedAccessToken, response.renewedRefreshToken)
        } catch (error: Exception) {
            ShopApiResult.Failure(response.httpStatus, "$fallback: ${error.message.orEmpty()}",
                renewedAccessToken = response.renewedAccessToken, renewedRefreshToken = response.renewedRefreshToken)
        }
    }

    private fun mutate(
        baseUrl: String,
        path: String,
        method: String,
        payload: JSONObject?,
        accessToken: String,
        refreshToken: String?,
        fallback: String
    ): ShopApiResult<Nothing> {
        val response = call(baseUrl, path, method, accessToken, refreshToken, payload)
        return if (response.httpStatus != null && response.httpStatus in 200..299) {
            ShopApiResult.EmptySuccess(response.httpStatus ?: HttpURLConnection.HTTP_OK,
                response.renewedAccessToken, response.renewedRefreshToken)
        } else failure(response, fallback)
    }

    private fun failure(response: AuthorizedApiResponse, fallback: String): ShopApiResult.Failure =
        ShopApiResult.Failure(
            httpStatus = response.httpStatus,
            message = response.message.ifBlank { fallback },
            fieldErrors = response.fieldErrors,
            renewedAccessToken = response.renewedAccessToken,
            renewedRefreshToken = response.renewedRefreshToken
        )

    private fun categoryPayload(request: ShopCategoryRequest) = JSONObject()
        .put("name", request.name)
        .put("icon", request.icon)

    private fun itemPayload(request: ShopItemRequest) = JSONObject()
        .put("partnerId", request.partnerId)
        .put("categoryId", request.categoryId)
        .put("name", request.name)
        .put("price", request.price)
        .put("isConsumable", request.isConsumable)

    private fun promocodePayload(request: ShopPromocodeRequest) = JSONObject()
        .put("itemId", request.itemId)
        .put("code", request.code)
        .put("status", request.status)

    private fun parseArray(body: String): JSONArray {
        val clean = body.trim()
        if (clean.startsWith("[")) return JSONArray(clean)
        val root = JSONObject(clean)
        val keys = listOf("items", "categories", "promocodes", "data", "result")
        for (key in keys) {
            val value = root.optIgnoreCase(key)
            if (value is JSONArray) return value
            if (value is JSONObject) {
                for (nested in keys) (value.optIgnoreCase(nested) as? JSONArray)?.let { return it }
            }
        }
        throw IllegalArgumentException("Ожидался JSON-массив")
    }

    private fun parseObject(body: String): JSONObject {
        val clean = body.trim()
        if (clean.startsWith("{")) {
            val root = JSONObject(clean)
            val data = root.optIgnoreCase("data")
            return if (data is JSONObject) data else root
        }
        throw IllegalArgumentException("Ожидался JSON-объект")
    }

    private fun parseCategory(json: JSONObject) = ShopCategory(
        id = json.optIgnoreCase("id").asInt(),
        name = requiredString(json, "name"),
        icon = json.optIgnoreCase("icon").asString().orEmpty()
    )

    private fun parseItem(json: JSONObject) = ShopItem(
        id = requiredString(json, "id"),
        partnerId = json.optIgnoreCase("partnerId").asInt(),
        categoryId = json.optIgnoreCase("categoryId").asInt(),
        name = requiredString(json, "name"),
        price = json.optIgnoreCase("price").asInt(),
        isConsumable = json.optIgnoreCase("isConsumable").asBoolean(default = true)
    )

    private fun parsePromocode(json: JSONObject) = ShopPromocode(
        id = requiredString(json, "id"),
        itemId = requiredString(json, "itemId"),
        code = requiredString(json, "code"),
        status = requiredString(json, "status").uppercase(),
        claimedByUserId = json.optIgnoreCase("claimedByUserId").asNullableString(),
        claimedAt = json.optIgnoreCase("claimedAt").asNullableString()
    )

    private fun requiredString(json: JSONObject, key: String): String =
        json.optIgnoreCase(key).asString()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("В ответе сервера отсутствует поле '$key'")

    private fun JSONObject.optIgnoreCase(key: String): Any? {
        val keys = keys()
        while (keys.hasNext()) {
            val actual = keys.next()
            if (actual.equals(key, ignoreCase = true)) return opt(actual)
        }
        return null
    }

    private fun Any?.asString(): String? = when (this) {
        null, JSONObject.NULL -> null
        is String -> this
        is Number, is Boolean -> toString()
        else -> null
    }

    private fun Any?.asNullableString(): String? = asString()?.takeIf { it.isNotBlank() && !it.equals("null", true) }

    private fun Any?.asInt(): Int = when (this) {
        is Number -> toInt()
        is String -> toIntOrNull() ?: 0
        else -> 0
    }

    private fun Any?.asBoolean(default: Boolean): Boolean = when (this) {
        is Boolean -> this
        is String -> toBooleanStrictOrNull() ?: default
        is Number -> toInt() != 0
        else -> default
    }

    private fun pathSegment(value: String): String = value.trim().replace("/", "%2F")
}
