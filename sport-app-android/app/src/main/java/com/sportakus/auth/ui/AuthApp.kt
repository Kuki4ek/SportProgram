package com.sportakus.auth.ui

import com.sportakus.auth.ui.theme.sportakusTextColor

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import com.sportakus.auth.ui.theme.SportakusTheme
import com.sportakus.auth.data.api.AuthApi
import com.sportakus.auth.data.api.RegisterApiResult
import com.sportakus.auth.data.api.EmailConfirmationApiResult
import com.sportakus.auth.data.api.RegisterRequest
import com.sportakus.auth.data.api.LoginApiRequest
import com.sportakus.auth.data.api.LoginApiResult
import com.sportakus.auth.data.api.PasswordRecoveryApiResult
import com.sportakus.auth.data.api.AuthActionApiResult
import com.sportakus.auth.data.api.UserProfile
import com.sportakus.auth.data.api.ProfileUpdateRequest
import com.sportakus.auth.data.api.Partner
import com.sportakus.auth.data.api.PartnerUpsertRequest
import com.sportakus.auth.data.api.PartnerListApiResult
import com.sportakus.auth.data.api.PartnerDetailsApiResult
import com.sportakus.auth.data.api.PartnerMutationApiResult
import com.sportakus.auth.data.api.UserSurveyRequest
import com.sportakus.auth.data.api.SurveyApiResult
import com.sportakus.auth.data.api.TagListApiResult
import com.sportakus.auth.data.api.TagMutationApiResult
import com.sportakus.auth.data.api.TagUpsertRequest
import com.sportakus.auth.data.api.WorkoutCatalogApiResult
import com.sportakus.auth.data.api.WorkoutTag
import com.sportakus.auth.data.api.ServerExercise
import com.sportakus.auth.data.api.ServerWorkoutTask
import com.sportakus.auth.data.api.ExerciseUpsertRequest
import com.sportakus.auth.data.api.TaskUpsertRequest
import com.sportakus.auth.data.api.TaskExerciseLink
import com.sportakus.auth.data.api.CatalogMutationApiResult
import com.sportakus.auth.data.api.ShopApi
import com.sportakus.auth.data.api.ShopApiResult
import com.sportakus.auth.data.api.ShopCategory
import com.sportakus.auth.data.api.ShopCategoryRequest
import com.sportakus.auth.data.api.ShopItem
import com.sportakus.auth.data.api.ShopItemRequest
import com.sportakus.auth.data.api.ShopPromocode
import com.sportakus.auth.data.api.ShopPromocodeRequest
import com.sportakus.auth.data.api.CurrentUserApiResult
import com.sportakus.auth.data.api.UserActivityApi
import com.sportakus.auth.data.api.UserActivityApiResult
import com.sportakus.auth.data.api.UserTaskProgressAnswer
import com.sportakus.auth.data.api.TaskProgressAnswer
import com.sportakus.auth.data.api.UserBoughtItem
import com.sportakus.auth.data.token.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.withContext


private enum class AuthDestination {
    SPLASH,
    SAFETY_NOTE,
    INTRO,
    QUESTION_BODY,
    QUESTION_GOAL,
    QUESTION_TAGS,
    AUTH_WELCOME,
    LOGIN,
    REGISTER,
    REGISTER_CONTACT,
    REGISTRATION_VERIFY_CODE,
    RECOVERY,
    RECOVERY_VERIFY_CODE,
    RESET_PASSWORD,
    SERVER_SETTINGS,
    GUEST_HOME,
    SERVER_HELLO,
    MAIN_APP,
    WORKOUT_DETAIL,
    ADMIN_LIST,
    ADMIN_EDITOR,
    ADMIN_EXERCISES,
    ADMIN_EXERCISE_EDITOR,
    ADMIN_COMPOSITION,
    ADMIN_TAG_LIST,
    ADMIN_TAG_EDITOR,
    PARTNERS,
    PARTNER_DETAILS,
    PARTNER_EDITOR,
    ADMIN_SHOP_CATEGORIES,
    ADMIN_SHOP_PROMOCODES
}

@Composable
fun AuthApp() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("sportakus_preferences", Context.MODE_PRIVATE)
    }
    // Always show the branded splash. On the first launch the safety note follows;
    // afterwards the app opens the authentication landing screen. A first-time guest
    // is sent to the intro cards and questionnaire.
    var destination by remember { mutableStateOf(AuthDestination.SPLASH) }
    var serverSettingsReturn by remember { mutableStateOf(AuthDestination.AUTH_WELCOME) }
    // Profile display name now comes from the server nickname (or login/email fallback).
    var currentUserName by rememberSaveable { mutableStateOf("") }
    var profileSaving by remember { mutableStateOf(false) }
    var currentProfile by remember { mutableStateOf(UserProfile()) }
    val partnerCatalog = remember { mutableStateListOf<Partner>() }
    var selectedPartner by remember { mutableStateOf<Partner?>(null) }
    var partnerLoading by remember { mutableStateOf(false) }
    var partnerSaving by remember { mutableStateOf(false) }
    var partnerMessage by remember { mutableStateOf<String?>(null) }
    val surveyTagCatalog = remember { mutableStateListOf<WorkoutTag>() }
    var surveyTagsLoading by remember { mutableStateOf(false) }
    var surveyTagsError by remember { mutableStateOf<String?>(null) }
    var surveySubmitting by remember { mutableStateOf(false) }
    var workoutCatalogLoading by remember { mutableStateOf(false) }
    var workoutCatalogError by remember { mutableStateOf<String?>(null) }
    var selectedAdminTag by remember { mutableStateOf<WorkoutTag?>(null) }
    var tagAdminSaving by remember { mutableStateOf(false) }
    var tagAdminMessage by remember { mutableStateOf<String?>(null) }
    val serverTaskCatalog = remember { mutableStateListOf<ServerWorkoutTask>() }
    val serverExerciseCatalog = remember { mutableStateListOf<ServerExercise>() }
    var selectedAdminTask by remember { mutableStateOf<ServerWorkoutTask?>(null) }
    var selectedServerExercise by remember { mutableStateOf<ServerExercise?>(null) }
    var adminCatalogSaving by remember { mutableStateOf(false) }
    var adminCatalogMessage by remember { mutableStateOf<String?>(null) }
    var recommendedProfileTagIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var excludedProfileTagIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var favoriteExerciseIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var coinBalanceHistory by remember { mutableStateOf<List<Int>>(emptyList()) }
    var userWorkoutHistory by remember { mutableStateOf<List<UserTaskProgressAnswer>>(emptyList()) }
    var workoutRewardEntries by remember { mutableStateOf<List<WorkoutRewardEntry>>(emptyList()) }
    var userWorkoutHistoryLoading by remember { mutableStateOf(false) }
    var activeWorkoutTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeWorkoutProgress by remember { mutableStateOf<TaskProgressAnswer?>(null) }
    var activeWorkoutProgressLoading by remember { mutableStateOf(false) }
    var activeWorkoutActionLoading by remember { mutableStateOf(false) }
    var activeWorkoutStarting by remember { mutableStateOf(false) }
    var streakDays by remember { mutableStateOf(0) }
    var mainReturnToShop by rememberSaveable { mutableStateOf(false) }
    val shopProducts = remember { mutableStateListOf<ShopItem>() }
    val shopCategories = remember { mutableStateListOf<ShopCategory>() }
    val shopPromocodes = remember { mutableStateListOf<ShopPromocode>() }
    val boughtItems = remember { mutableStateListOf<UserBoughtItem>() }
    var shopLoading by remember { mutableStateOf(false) }
    var shopPromocodesLoading by remember { mutableStateOf(false) }
    var boughtItemsLoading by remember { mutableStateOf(false) }
    var shopSaving by remember { mutableStateOf(false) }
    var shopMessage by remember { mutableStateOf<String?>(null) }
    var buyingShopItemId by remember { mutableStateOf<String?>(null) }
    var purchasedPromocode by remember { mutableStateOf<String?>(null) }
    var purchasedItemName by remember { mutableStateOf<String?>(null) }
    var purchasedClaimedAt by remember { mutableStateOf<String?>(null) }
    var activeWorkoutTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var activeWorkoutSeconds by rememberSaveable { mutableStateOf(0) }
    var activeWorkoutPaused by rememberSaveable { mutableStateOf(false) }
    var currentAccountKey by rememberSaveable {
        mutableStateOf(preferences.getString("active_account_identity", "") ?: "")
    }
    var isGuestSession by rememberSaveable { mutableStateOf(false) }
    // Authenticated workouts are always replaced by records from GET /api/tasks.
    // The local list is deliberately empty on startup so the previous four demo
    // workouts cannot masquerade as server data.
    val exerciseCatalog = remember(preferences) { mutableStateListOf<WorkoutExercise>() }
    val persistExerciseCatalog: () -> Unit = {
        preferences.edit()
            .putString("local_exercise_catalog_v3_json", encodeWorkoutExercises(exerciseCatalog))
            .apply()
    }
    LaunchedEffect(currentAccountKey) {
        favoriteExerciseIds = readFavoriteExerciseIds(preferences, currentAccountKey)
        coinBalanceHistory = readCoinBalanceHistory(preferences, currentAccountKey)
        streakDays = readWorkoutStreak(preferences, currentAccountKey)
        shopProducts.clear()
        shopCategories.clear()
        shopPromocodes.clear()
        boughtItemsLoading = false
        userWorkoutHistoryLoading = false
        boughtItems.clear()
        purchasedPromocode = null
        purchasedItemName = null
        purchasedClaimedAt = null
        userWorkoutHistory = emptyList()
        workoutRewardEntries = emptyList()
        activeWorkoutTaskId = null
        activeWorkoutTitle = null
        activeWorkoutSeconds = 0
        activeWorkoutPaused = false
        activeWorkoutProgress = null
        activeWorkoutProgressLoading = false
        activeWorkoutActionLoading = false
        shopMessage = null
    }
    val toggleFavorite: (String) -> Unit = { id ->
        val next = if (id in favoriteExerciseIds) favoriteExerciseIds - id else favoriteExerciseIds + id
        favoriteExerciseIds = next
        preferences.edit().putString(favoritesPreferenceKey(currentAccountKey), encodeFavoriteIds(next)).apply()
    }
    val persistCoinBalance: (Int) -> Unit = { balance ->
        coinBalanceHistory = saveCoinBalanceSnapshot(preferences, currentAccountKey, balance)
    }
    var selectedExerciseId by rememberSaveable { mutableStateOf("") }
    var editingExerciseId by rememberSaveable { mutableStateOf<String?>(null) }

    // Test server address is editable in the app and persisted across restarts.
    val defaultServerUrl = "http://10.0.2.2:5000"
    var serverBaseUrl by remember {
        mutableStateOf(preferences.getString("api_base_url", defaultServerUrl) ?: defaultServerUrl)
    }
    var serverUrlDraft by rememberSaveable {
        mutableStateOf(preferences.getString("api_base_url", defaultServerUrl) ?: defaultServerUrl)
    }
    var registrationSubmitting by remember { mutableStateOf(false) }
    var registrationCodeRequesting by remember { mutableStateOf(false) }
    var loginSubmitting by remember { mutableStateOf(false) }
    var serverRegistrationFieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    // Shared UI message state must be declared before callbacks that capture it.
    var notice by remember { mutableStateOf<String?>(null) }

    // A 401 after the automatic refresh attempt means the refresh token is no longer valid.
    // Clear only the active session and route the user to authentication; account-local data remains.
    val requireFreshLogin: (String) -> Unit = { message ->
        TokenStore.clear(context)
        isGuestSession = false
        currentAccountKey = ""
        currentProfile = UserProfile()
        currentUserName = ""
        activeWorkoutTitle = null
        activeWorkoutTaskId = null
        activeWorkoutProgress = null
        activeWorkoutSeconds = 0
        activeWorkoutPaused = false
        partnerCatalog.clear()
        preferences.edit().remove("active_account_identity").apply()
        destination = AuthDestination.LOGIN
        notice = message.ifBlank { "Сессия истекла. Войди в аккаунт повторно." }
    }

    val loadPartners: () -> Unit = {
        val jwt = TokenStore.getAccessToken(context)
        val refresh = TokenStore.getRefreshToken(context)
        if (jwt.isNullOrBlank()) {
            partnerMessage = "Для просмотра партнёров необходимо войти в аккаунт."
        } else {
            partnerLoading = true
            partnerMessage = null
            coroutineScope.launch {
                when (val result = withContext(Dispatchers.IO) {
                    AuthApi.getPartners(serverBaseUrl, jwt, refresh)
                }) {
                    is PartnerListApiResult.Success -> {
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                        }
                        partnerCatalog.clear()
                        partnerCatalog.addAll(result.partners)
                        partnerMessage = null
                    }
                    is PartnerListApiResult.Failure -> {
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                        }
                        partnerMessage = result.message
                        if (result.httpStatus == 401) {
                            requireFreshLogin("Сессия партнёров истекла. Войди в аккаунт повторно.")
                        }
                    }
                }
                partnerLoading = false
            }
        }
    }

    val persistShopTokens: (ShopApiResult<*>, String?) -> Unit = { result, previousRefresh ->
        // Store the custom-getter property in a local variable so Kotlin can smart-cast it.
        val renewedAccessToken = result.renewedAccessToken
        if (!renewedAccessToken.isNullOrBlank()) {
            val renewedRefreshToken = result.renewedRefreshToken ?: previousRefresh
            TokenStore.saveTokens(context, renewedAccessToken, renewedRefreshToken)
        }
    }

    val reportShopFailure: (ShopApiResult.Failure) -> Unit = { result ->
        val noAvailablePromocodes = result.httpStatus == 409 && listOf(
            "позиции закончились",
            "временно недоступен",
            "нет доступных промокодов"
        ).any { marker -> result.message.contains(marker, ignoreCase = true) }
        shopMessage = if (noAvailablePromocodes) {
            "${result.message}. Для каждой новой покупки нужен отдельный свободный промокод со статусом AVAILABLE. Администратору нужно добавить промокоды в разделе управления магазином."
        } else {
            result.message
        }
        if (result.httpStatus == 401) requireFreshLogin("Сессия магазина истекла. Войди в аккаунт повторно.")
    }

    val loadBoughtItems: () -> Unit = {
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (!accessToken.isNullOrBlank() && !isGuestSession && !boughtItemsLoading) {
            boughtItemsLoading = true
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    UserActivityApi.getBoughtItems(serverBaseUrl, accessToken, refreshToken)
                }
                val renewedAccessToken = result.renewedAccessToken
                if (!renewedAccessToken.isNullOrBlank()) {
                    TokenStore.saveTokens(
                        context,
                        renewedAccessToken,
                        result.renewedRefreshToken ?: refreshToken
                    )
                }
                when (result) {
                    is UserActivityApiResult.Success -> {
                        boughtItems.clear()
                        boughtItems.addAll(result.data.sortedByDescending { it.claimedAt })
                    }
                    is UserActivityApiResult.Failure -> {
                        if (result.httpStatus == 401) requireFreshLogin("Сессия магазина истекла. Войди в аккаунт повторно.")
                        else shopMessage = result.message
                    }
                    is UserActivityApiResult.EmptySuccess -> Unit
                }
                boughtItemsLoading = false
            }
        } else if (isGuestSession) {
            boughtItems.clear()
        }
    }

    val loadShopCatalog: () -> Unit = {
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (accessToken.isNullOrBlank() || isGuestSession) {
            shopProducts.clear()
            shopCategories.clear()
            shopMessage = "Для просмотра магазина необходимо войти в аккаунт."
        } else if (!shopLoading) {
            shopLoading = true
            shopMessage = null
            coroutineScope.launch {
                when (val categoriesResult = withContext(Dispatchers.IO) {
                    ShopApi.getCategories(serverBaseUrl, accessToken, refreshToken)
                }) {
                    is ShopApiResult.Success -> {
                        persistShopTokens(categoriesResult, refreshToken)
                        shopCategories.clear()
                        shopCategories.addAll(categoriesResult.data.sortedBy { it.name.lowercase(Locale.ROOT) })
                        val activeAccess = TokenStore.getAccessToken(context) ?: accessToken
                        val activeRefresh = TokenStore.getRefreshToken(context) ?: refreshToken
                        when (val itemsResult = withContext(Dispatchers.IO) {
                            ShopApi.getItems(serverBaseUrl, activeAccess, activeRefresh)
                        }) {
                            is ShopApiResult.Success -> {
                                persistShopTokens(itemsResult, activeRefresh)
                                shopProducts.clear()
                                shopProducts.addAll(itemsResult.data)
                                shopMessage = null
                                loadBoughtItems()
                            }
                            is ShopApiResult.Failure -> {
                                persistShopTokens(itemsResult, activeRefresh)
                                shopProducts.clear()
                                reportShopFailure(itemsResult)
                            }
                            is ShopApiResult.EmptySuccess -> Unit
                        }
                    }
                    is ShopApiResult.Failure -> {
                        persistShopTokens(categoriesResult, refreshToken)
                        reportShopFailure(categoriesResult)
                        shopProducts.clear()
                    }
                    is ShopApiResult.EmptySuccess -> shopMessage = "Сервер вернул пустой ответ вместо списка категорий."
                }
                shopLoading = false
            }
        }
    }

    val loadShopPromocodes: () -> Unit = {
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (accessToken.isNullOrBlank() || !jwtHasAdminRole(accessToken)) {
            shopMessage = "Управление промокодами доступно только пользователям с ролью ADMIN."
        } else if (!shopPromocodesLoading) {
            shopPromocodesLoading = true
            shopMessage = null
            coroutineScope.launch {
                when (val result = withContext(Dispatchers.IO) {
                    ShopApi.getPromocodes(serverBaseUrl, accessToken, refreshToken)
                }) {
                    is ShopApiResult.Success -> {
                        persistShopTokens(result, refreshToken)
                        shopPromocodes.clear()
                        shopPromocodes.addAll(result.data.sortedBy { it.code.lowercase(Locale.ROOT) })
                        shopMessage = null
                    }
                    is ShopApiResult.Failure -> {
                        persistShopTokens(result, refreshToken)
                        reportShopFailure(result)
                    }
                    is ShopApiResult.EmptySuccess -> shopMessage = "Сервер вернул пустой список промокодов."
                }
                shopPromocodesLoading = false
            }
        }
    }

    val runShopMutation: (suspend () -> ShopApiResult<*>, String, () -> Unit) -> Unit = { operation, successMessage, afterSuccess ->
        if (!shopSaving) {
            val previousRefresh = TokenStore.getRefreshToken(context)
            shopSaving = true
            shopMessage = null
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) { operation() }
                persistShopTokens(result, previousRefresh)
                shopSaving = false
                when (result) {
                    is ShopApiResult.EmptySuccess -> {
                        shopMessage = null
                        afterSuccess()
                        notice = successMessage
                    }
                    is ShopApiResult.Success<*> -> {
                        shopMessage = null
                        afterSuccess()
                        notice = successMessage
                    }
                    is ShopApiResult.Failure -> reportShopFailure(result)
                }
            }
        }
    }

    val loadSurveyTags: () -> Unit = {
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (accessToken.isNullOrBlank()) {
            surveyTagsError = "Для загрузки тегов необходимо войти в аккаунт."
        } else if (!surveyTagsLoading) {
            surveyTagsLoading = true
            surveyTagsError = null
            coroutineScope.launch {
                when (val result = withContext(Dispatchers.IO) {
                    AuthApi.getTags(serverBaseUrl, accessToken, refreshToken)
                }) {
                    is TagListApiResult.Success -> {
                        surveyTagCatalog.clear()
                        surveyTagCatalog.addAll(result.tags.sortedBy { it.name.lowercase(Locale.ROOT) })
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refreshToken)
                        }
                        surveyTagsError = null
                    }
                    is TagListApiResult.Failure -> {
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refreshToken)
                        }
                        surveyTagsError = result.message
                        if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при загрузке тегов. Войди повторно.")
                    }
                }
                surveyTagsLoading = false
            }
        }
    }

    val persistActivityTokens: (UserActivityApiResult<*>, String?) -> Unit = { result, previousRefresh ->
        val renewedAccessToken = result.renewedAccessToken
        if (!renewedAccessToken.isNullOrBlank()) {
            TokenStore.saveTokens(context, renewedAccessToken, result.renewedRefreshToken ?: previousRefresh)
        }
    }

    val loadTaskProgress: (String) -> Unit = { taskId ->
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (accessToken.isNullOrBlank()) {
            activeWorkoutProgress = null
        } else if (!activeWorkoutProgressLoading) {
            activeWorkoutProgressLoading = true
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    UserActivityApi.getTaskProgress(serverBaseUrl, taskId, accessToken, refreshToken)
                }
                persistActivityTokens(result, refreshToken)
                when (result) {
                    is UserActivityApiResult.Success -> activeWorkoutProgress = result.data
                    is UserActivityApiResult.Failure -> {
                        if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при загрузке прогресса тренировки.")
                        else notice = result.message
                    }
                    is UserActivityApiResult.EmptySuccess -> Unit
                }
                activeWorkoutProgressLoading = false
            }
        }
    }

    val loadUserTaskHistory: () -> Unit = {
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (!accessToken.isNullOrBlank() && !userWorkoutHistoryLoading && !isGuestSession) {
            userWorkoutHistoryLoading = true
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    UserActivityApi.getUserTasks(serverBaseUrl, accessToken, refreshToken)
                }
                persistActivityTokens(result, refreshToken)
                when (result) {
                    is UserActivityApiResult.Success -> {
                        userWorkoutHistory = result.data
                        workoutRewardEntries = result.data
                            .filter { it.taskStatus == "COMPLETED" }
                            .groupBy { it.taskId }
                            .map { (taskId, sessions) ->
                                val taskName = serverTaskCatalog
                                    .firstOrNull { it.id.equals(taskId, ignoreCase = true) }
                                    ?.name
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Задание ${taskId.take(8)}"
                                WorkoutRewardEntry(
                                    title = taskName,
                                    coins = sessions.sumOf { session -> session.rewardSum }.coerceAtLeast(0),
                                    completedSessions = sessions.size
                                )
                            }
                            .filter { it.coins > 0 }
                            .sortedByDescending { it.coins }

                        val activeTask = result.data.firstOrNull { it.taskStatus == "IN_PROGRESS" }
                        if (activeTask != null) {
                            activeWorkoutTaskId = activeTask.taskId
                            activeWorkoutTitle = serverTaskCatalog
                                .firstOrNull { it.id.equals(activeTask.taskId, ignoreCase = true) }
                                ?.name ?: "Активная тренировка"
                            activeWorkoutSeconds = 0
                            activeWorkoutPaused = false
                            activeWorkoutProgress = TaskProgressAnswer(
                                exerciseList = activeTask.exerciseList,
                                rewardSum = activeTask.rewardSum
                            )
                            loadTaskProgress(activeTask.taskId)
                        } else {
                            activeWorkoutTaskId = null
                            activeWorkoutTitle = null
                            activeWorkoutProgress = null
                            activeWorkoutSeconds = 0
                            activeWorkoutPaused = false
                        }
                    }
                    is UserActivityApiResult.Failure -> {
                        if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при загрузке истории тренировок.")
                    }
                    is UserActivityApiResult.EmptySuccess -> Unit
                }
                userWorkoutHistoryLoading = false
            }
        } else if (isGuestSession) {
            userWorkoutHistory = emptyList()
            workoutRewardEntries = emptyList()
        }
    }

    val loadWorkoutCatalog: () -> Unit = {
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (isGuestSession) {
            exerciseCatalog.clear()
            serverTaskCatalog.clear()
            serverExerciseCatalog.clear()
            exerciseCatalog.addAll(demoWorkoutExercises())
            workoutCatalogError = null
        } else if (accessToken.isNullOrBlank()) {
            exerciseCatalog.clear()
            serverTaskCatalog.clear()
            serverExerciseCatalog.clear()
            workoutCatalogError = "Для загрузки тренировок необходимо войти в аккаунт."
        } else if (!workoutCatalogLoading) {
            workoutCatalogLoading = true
            workoutCatalogError = null
            exerciseCatalog.clear()
            serverTaskCatalog.clear()
            serverExerciseCatalog.clear()
            coroutineScope.launch {
                when (val result = withContext(Dispatchers.IO) {
                    AuthApi.getWorkoutCatalog(serverBaseUrl, accessToken, refreshToken)
                }) {
                    is WorkoutCatalogApiResult.Success -> {
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refreshToken)
                        }
                        surveyTagCatalog.clear()
                        surveyTagCatalog.addAll(result.tags.sortedBy { it.name.lowercase(Locale.ROOT) })
                        serverTaskCatalog.clear()
                        serverTaskCatalog.addAll(result.tasks)
                        serverExerciseCatalog.clear()
                        serverExerciseCatalog.addAll(result.exercises)
                        exerciseCatalog.clear()
                        exerciseCatalog.addAll(result.tasks.map { task ->
                            WorkoutExercise(
                                id = task.id,
                                title = task.name,
                                shortDescription = task.description.take(120),
                                description = task.description,
                                durationMinutes = task.estimatedDurationMinutes,
                                distance = "—",
                                calories = task.estimatedCalories,
                                coins = task.reward,
                                contraindications = "",
                                tips = task.exerciseTips,
                                steps = task.exerciseSteps,
                                published = true,
                                intensity = "",
                                category = task.tags.firstOrNull() ?: "Тренировка",
                                tags = task.tags,
                                coverImage = task.coverImage,
                                exerciseDetails = task.exerciseDetails
                            )
                        })
                        workoutCatalogError = null
                        surveyTagsError = null
                        loadUserTaskHistory()
                    }
                    is WorkoutCatalogApiResult.Failure -> {
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refreshToken)
                        }
                        exerciseCatalog.clear()
                        serverTaskCatalog.clear()
                        serverExerciseCatalog.clear()
                        workoutCatalogError = result.message
                        notice = result.message
                        if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при загрузке тренировок. Войди повторно.")
                    }
                }
                workoutCatalogLoading = false
            }
        }
    }

    LaunchedEffect(currentAccountKey, serverBaseUrl, isGuestSession) {
        if (isGuestSession) {
            serverTaskCatalog.clear()
            serverExerciseCatalog.clear()
            exerciseCatalog.clear()
            exerciseCatalog.addAll(demoWorkoutExercises())
        } else if (currentAccountKey.isNotBlank()) {
            loadWorkoutCatalog()
        } else {
            exerciseCatalog.clear()
            serverTaskCatalog.clear()
            serverExerciseCatalog.clear()
        }
    }

    val loadCurrentProfile: () -> Unit = {
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (!accessToken.isNullOrBlank()) {
            coroutineScope.launch {
                when (val result = withContext(Dispatchers.IO) {
                    AuthApi.getCurrentUserName(serverBaseUrl, accessToken, refreshToken)
                }) {
                    is CurrentUserApiResult.Success -> {
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refreshToken)
                        }
                        // Height/weight are part of the one-time survey in the 02.12 API contract.
                        // Keep the editable values in account-scoped preferences because GET /users/me
                        // is not required to return survey fields.
                        val suffix = accountPreferenceSuffix(currentAccountKey)
                        val cachedHeight = preferences.getString("survey_${suffix}_height", "").orEmpty()
                        val cachedWeight = preferences.getString("survey_${suffix}_weight", "").orEmpty()
                        currentProfile = result.profile.copy(
                            height = cachedHeight.ifBlank { result.profile.height },
                            weight = cachedWeight.ifBlank { result.profile.weight }
                        )
                        persistCoinBalance(currentProfile.sportCoins)
                        currentUserName = currentProfile.displayName
                        val activeJwt = TokenStore.getAccessToken(context) ?: result.renewedAccessToken ?: accessToken
                        val activeRefresh = TokenStore.getRefreshToken(context) ?: result.renewedRefreshToken ?: refreshToken
                        when (val goalResult = withContext(Dispatchers.IO) { AuthApi.getUserGoal(serverBaseUrl, activeJwt, activeRefresh) }) {
                            is com.sportakus.auth.data.api.GoalApiResult.Success -> {
                                currentProfile = currentProfile.copy(goal = goalResult.goal.orEmpty())
                                if (!goalResult.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, goalResult.renewedAccessToken, goalResult.renewedRefreshToken ?: activeRefresh)
                            }
                            is com.sportakus.auth.data.api.GoalApiResult.Failure -> {
                                val cachedGoal = preferences.getString("survey_${suffix}_goal", "").orEmpty()
                                currentProfile = currentProfile.copy(goal = currentProfile.goal.ifBlank { cachedGoal })
                                if (!goalResult.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, goalResult.renewedAccessToken, goalResult.renewedRefreshToken ?: activeRefresh)
                            }
                        }
                        when (val tagsResult = withContext(Dispatchers.IO) { AuthApi.getRecommendedTags(serverBaseUrl, TokenStore.getAccessToken(context) ?: activeJwt, TokenStore.getRefreshToken(context) ?: activeRefresh) }) {
                            is com.sportakus.auth.data.api.UserTagIdsApiResult.Success -> {
                                recommendedProfileTagIds = tagsResult.tagIds.toSet()
                                if (!tagsResult.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, tagsResult.renewedAccessToken, tagsResult.renewedRefreshToken ?: activeRefresh)
                            }
                            is com.sportakus.auth.data.api.UserTagIdsApiResult.Failure -> {
                                recommendedProfileTagIds = preferences.getString("survey_${suffix}_recommended_tags", "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()
                            }
                        }
                        when (val tagsResult = withContext(Dispatchers.IO) { AuthApi.getExcludedTags(serverBaseUrl, TokenStore.getAccessToken(context) ?: activeJwt, TokenStore.getRefreshToken(context) ?: activeRefresh) }) {
                            is com.sportakus.auth.data.api.UserTagIdsApiResult.Success -> {
                                excludedProfileTagIds = tagsResult.tagIds.toSet()
                                if (!tagsResult.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, tagsResult.renewedAccessToken, tagsResult.renewedRefreshToken ?: activeRefresh)
                            }
                            is com.sportakus.auth.data.api.UserTagIdsApiResult.Failure -> {
                                excludedProfileTagIds = preferences.getString("survey_${suffix}_excluded_tags", "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()
                            }
                        }
                    }
                    is CurrentUserApiResult.Failure -> {
                        if (!result.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refreshToken)
                        }
                        // Do not manufacture profile data on API failure. Unknown fields stay blank/zero.
                        currentUserName = currentProfile.displayName
                        notice = result.message
                        if (result.httpStatus == 401) {
                            requireFreshLogin("Сессия истекла. Войди в аккаунт повторно.")
                        }
                    }
                }
            }
        }
    }

    val clearActiveWorkout: () -> Unit = {
        activeWorkoutTaskId = null
        activeWorkoutTitle = null
        activeWorkoutProgress = null
        activeWorkoutSeconds = 0
        activeWorkoutPaused = false
        activeWorkoutActionLoading = false
        activeWorkoutStarting = false
    }

    val startWorkout: (WorkoutExercise) -> Unit = { exercise ->
        if (isGuestSession || exercise.id.startsWith("demo-")) {
            activeWorkoutTaskId = null
            activeWorkoutProgress = null
            activeWorkoutTitle = exercise.title
            activeWorkoutSeconds = 0
            activeWorkoutPaused = false
            destination = AuthDestination.MAIN_APP
        } else if (activeWorkoutStarting || activeWorkoutActionLoading) {
            Unit
        } else {
            val accessToken = TokenStore.getAccessToken(context)
            val refreshToken = TokenStore.getRefreshToken(context)
            if (accessToken.isNullOrBlank()) {
                notice = "Для начала тренировки необходимо войти в аккаунт."
            } else {
                activeWorkoutStarting = true
                notice = null
                coroutineScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        UserActivityApi.startTask(serverBaseUrl, exercise.id, accessToken, refreshToken)
                    }
                    persistActivityTokens(result, refreshToken)
                    when (result) {
                        is UserActivityApiResult.EmptySuccess -> {
                            activeWorkoutTaskId = exercise.id
                            activeWorkoutTitle = exercise.title
                            activeWorkoutSeconds = 0
                            activeWorkoutPaused = false
                            activeWorkoutProgress = null
                            destination = AuthDestination.MAIN_APP
                            loadTaskProgress(exercise.id)
                        }
                        is UserActivityApiResult.Failure -> {
                            if (result.httpStatus == 409 && result.message.contains("уже начата", ignoreCase = true)) {
                                // The request may have succeeded earlier and the client may have lost its response.
                                activeWorkoutTaskId = exercise.id
                                activeWorkoutTitle = exercise.title
                                activeWorkoutSeconds = 0
                                activeWorkoutPaused = false
                                destination = AuthDestination.MAIN_APP
                                loadTaskProgress(exercise.id)
                            } else {
                                notice = result.message
                                if (result.httpStatus == 401) requireFreshLogin("Сессия истекла. Войди в аккаунт повторно.")
                            }
                        }
                        is UserActivityApiResult.Success<*> -> Unit
                    }
                    activeWorkoutStarting = false
                }
            }
        }
    }

    val updateActiveExerciseStatus: (Int, String) -> Unit = { exerciseId, status ->
        val taskId = activeWorkoutTaskId
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        if (taskId.isNullOrBlank()) {
            notice = "Прогресс доступен только для тренировки, запущенной на сервере."
        } else if (accessToken.isNullOrBlank()) {
            notice = "Для обновления прогресса необходимо войти в аккаунт."
        } else if (!activeWorkoutActionLoading) {
            activeWorkoutActionLoading = true
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    UserActivityApi.updateTaskProgress(
                        serverBaseUrl,
                        taskId,
                        mapOf(exerciseId to status),
                        accessToken,
                        refreshToken
                    )
                }
                persistActivityTokens(result, refreshToken)
                when (result) {
                    is UserActivityApiResult.EmptySuccess -> loadTaskProgress(taskId)
                    is UserActivityApiResult.Failure -> {
                        notice = result.message
                        if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при сохранении прогресса.")
                    }
                    is UserActivityApiResult.Success<*> -> Unit
                }
                activeWorkoutActionLoading = false
            }
        }
    }

    val cancelActiveWorkout: () -> Unit = {
        val taskId = activeWorkoutTaskId
        if (taskId.isNullOrBlank()) {
            // Guest/demo sessions are local previews and never create server rewards.
            clearActiveWorkout()
        } else {
            val accessToken = TokenStore.getAccessToken(context)
            val refreshToken = TokenStore.getRefreshToken(context)
            if (accessToken.isNullOrBlank()) {
                notice = "Для отмены тренировки необходимо войти в аккаунт."
            } else if (!activeWorkoutActionLoading) {
                activeWorkoutActionLoading = true
                coroutineScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        UserActivityApi.cancelTask(serverBaseUrl, taskId, accessToken, refreshToken)
                    }
                    persistActivityTokens(result, refreshToken)
                    when (result) {
                        is UserActivityApiResult.EmptySuccess -> {
                            clearActiveWorkout()
                            notice = "Тренировка отменена. Награда не начислена."
                            loadUserTaskHistory()
                        }
                        is UserActivityApiResult.Failure -> {
                            if (result.httpStatus == 409 && result.message.contains("не начата", ignoreCase = true)) {
                                clearActiveWorkout()
                                notice = "Тренировка уже не активна."
                                loadUserTaskHistory()
                            } else {
                                notice = result.message
                                if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при отмене тренировки.")
                            }
                        }
                        is UserActivityApiResult.Success<*> -> Unit
                    }
                    activeWorkoutActionLoading = false
                }
            }
        }
    }

    val finishActiveWorkout: () -> Unit = {
        val taskId = activeWorkoutTaskId
        val activeTaskExerciseIds = exerciseCatalog
            .firstOrNull { it.id.equals(taskId, ignoreCase = true) }
            ?.exerciseDetails
            ?.map { it.exerciseId }
            ?.toSet()
            .orEmpty()
        val hasCompletedExercise = activeTaskExerciseIds.isNotEmpty() &&
            activeWorkoutProgress?.exerciseList?.any {
                it.exerciseId in activeTaskExerciseIds && it.exerciseStatus == "COMPLETED"
            } == true
        if (!taskId.isNullOrBlank() && !hasCompletedExercise) {
            notice = "Чтобы завершить тренировку, отметь хотя бы одно упражнение как выполненное."
        } else if (taskId.isNullOrBlank()) {
            if (!activeWorkoutTitle.isNullOrBlank()) {
                streakDays = recordCompletedWorkout(preferences, currentAccountKey)
            }
            clearActiveWorkout()
        } else {
            val accessToken = TokenStore.getAccessToken(context)
            val refreshToken = TokenStore.getRefreshToken(context)
            if (accessToken.isNullOrBlank()) {
                notice = "Для завершения тренировки необходимо войти в аккаунт."
            } else if (!activeWorkoutActionLoading) {
                val preferenceKey = finishTaskIdempotencyPreferenceKey(currentAccountKey, taskId)
                val idempotencyKey = preferences.getString(preferenceKey, null)?.takeIf { it.isNotBlank() }
                    ?: java.util.UUID.randomUUID().toString().also {
                        preferences.edit().putString(preferenceKey, it).apply()
                    }
                val reward = activeWorkoutProgress?.rewardSum ?: 0
                activeWorkoutActionLoading = true
                coroutineScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        UserActivityApi.finishTask(serverBaseUrl, taskId, idempotencyKey, accessToken, refreshToken)
                    }
                    persistActivityTokens(result, refreshToken)
                    when (result) {
                        is UserActivityApiResult.EmptySuccess -> {
                            preferences.edit().remove(preferenceKey).apply()
                            streakDays = recordCompletedWorkout(preferences, currentAccountKey)
                            clearActiveWorkout()
                            notice = "Тренировка завершена. Начислено $reward СпортКоинов."
                            loadCurrentProfile()
                            loadUserTaskHistory()
                        }
                        is UserActivityApiResult.Failure -> {
                            val alreadyCompleted = result.httpStatus == 409 &&
                                result.message.contains("уже было завершено", ignoreCase = true)
                            if (alreadyCompleted) {
                                preferences.edit().remove(preferenceKey).apply()
                                streakDays = recordCompletedWorkout(preferences, currentAccountKey)
                                clearActiveWorkout()
                                notice = "Эта тренировка уже завершена. Обновляю баланс."
                                loadCurrentProfile()
                                loadUserTaskHistory()
                            } else {
                                if (result.httpStatus in setOf(400, 404, 409)) preferences.edit().remove(preferenceKey).apply()
                                notice = result.message
                                if (result.httpStatus == 409 && result.message.contains("не начата", ignoreCase = true)) {
                                    clearActiveWorkout()
                                    loadUserTaskHistory()
                                }
                                if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при завершении тренировки.")
                            }
                        }
                        is UserActivityApiResult.Success<*> -> Unit
                    }
                    activeWorkoutActionLoading = false
                }
            }
        }
    }

    val buyShopProduct: (ShopItem) -> Unit = { item ->
        val accessToken = TokenStore.getAccessToken(context)
        val refreshToken = TokenStore.getRefreshToken(context)
        when {
            accessToken.isNullOrBlank() -> shopMessage = "Для покупки необходимо войти в аккаунт."
            buyingShopItemId != null -> Unit
            else -> {
                val preferenceKey = shopPurchaseIdempotencyPreferenceKey(currentAccountKey, item.id)
                val idempotencyKey = preferences.getString(preferenceKey, null)?.takeIf { it.isNotBlank() }
                    ?: java.util.UUID.randomUUID().toString().also {
                        preferences.edit().putString(preferenceKey, it).apply()
                    }
                buyingShopItemId = item.id
                shopMessage = null
                coroutineScope.launch {
                    when (val result = withContext(Dispatchers.IO) {
                        ShopApi.buyItem(serverBaseUrl, item.id, idempotencyKey, accessToken, refreshToken)
                    }) {
                        is ShopApiResult.Success -> {
                            persistShopTokens(result, refreshToken)
                            preferences.edit().remove(preferenceKey).apply()
                            purchasedPromocode = result.data.promocode
                            purchasedItemName = result.data.name.ifBlank { item.name }
                            purchasedClaimedAt = result.data.claimedAt
                            shopMessage = null
                            // The server may return a prior result for an idempotent retry; only GET /api/users/me
                            // is authoritative for the current balance, so do not subtract locally here.
                            loadCurrentProfile()
                            loadBoughtItems()
                        }
                        is ShopApiResult.Failure -> {
                            persistShopTokens(result, refreshToken)
                            // Definite validation/business failures did not create a transaction;
                            // clear the pending key so a later intentional attempt gets a fresh one.
                            if (result.httpStatus in setOf(400, 404, 409, 422)) {
                                preferences.edit().remove(preferenceKey).apply()
                            }
                            reportShopFailure(result)
                        }
                        is ShopApiResult.EmptySuccess -> shopMessage = "Покупка прошла, но сервер не вернул промокод. Обратись к администратору."
                    }
                    buyingShopItemId = null
                }
            }
        }
    }

    LaunchedEffect(activeWorkoutTitle, activeWorkoutPaused) {
        if (activeWorkoutTitle.isNullOrBlank()) {
            activeWorkoutSeconds = 0
            activeWorkoutPaused = false
        } else if (!activeWorkoutPaused) {
            while (true) {
                delay(1_000)
                activeWorkoutSeconds += 1
            }
        }
    }

    // V2 always uses the light palette; legacy dark-theme preferences are ignored.
    val activeDarkTheme = false

    // Authentication form state.
    var loginIdentifier by rememberSaveable { mutableStateOf("") }
    var loginPassword by rememberSaveable { mutableStateOf("") }
    var registrationLogin by rememberSaveable { mutableStateOf("") }
    var registrationEmail by rememberSaveable { mutableStateOf("") }
    var registrationPhone by rememberSaveable { mutableStateOf("") }
    var registrationPassword by rememberSaveable { mutableStateOf("") }
    var registrationAttempted by rememberSaveable { mutableStateOf(false) }
    var registrationLoginTouched by rememberSaveable { mutableStateOf(false) }
    var registrationEmailTouched by rememberSaveable { mutableStateOf(false) }
    var registrationPhoneTouched by rememberSaveable { mutableStateOf(false) }
    var registrationPasswordTouched by rememberSaveable { mutableStateOf(false) }
    var registrationContactMethod by rememberSaveable { mutableStateOf("Почта") }
    var registrationContact by rememberSaveable { mutableStateOf("") }
    var registrationVerificationCode by rememberSaveable { mutableStateOf("") }
    var registrationResendKey by rememberSaveable { mutableStateOf(0) }
    var recoveryMethod by rememberSaveable { mutableStateOf("Почта") }
    var recoveryContact by rememberSaveable { mutableStateOf("") }
    var recoveryVerificationCode by rememberSaveable { mutableStateOf("") }
    var recoveryResendKey by rememberSaveable { mutableStateOf(0) }
    var recoveryCodeToken by rememberSaveable { mutableStateOf("") }
    var recoveryResetToken by rememberSaveable { mutableStateOf("") }
    var recoverySubmitting by rememberSaveable { mutableStateOf(false) }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    // Survey fields exactly match POST /api/users/me/survey.
    var questionnaireHeight by rememberSaveable { mutableStateOf("") }
    var questionnaireWeight by rememberSaveable { mutableStateOf("") }
    var questionnaireGoal by rememberSaveable { mutableStateOf("") }
    var recommendedTagIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var excludedTagIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val resetQuestionnaireAnswers: () -> Unit = {
        questionnaireHeight = ""
        questionnaireWeight = ""
        questionnaireGoal = ""
        recommendedTagIds = emptySet()
        excludedTagIds = emptySet()
        surveyTagCatalog.clear()
        surveyTagsError = null
    }

    val submitUserSurvey: () -> Unit = {
        val height = questionnaireHeight.toIntOrNull()
        val weight = questionnaireWeight.toIntOrNull()
        when {
            height == null || height !in 0..300 -> notice = "Укажите рост целым числом от 0 до 300 см."
            weight == null || weight !in 0..700 -> notice = "Укажите вес целым числом от 0 до 700 кг."
            surveySubmitting -> Unit
            else -> {
                val jwt = TokenStore.getAccessToken(context)
                val refresh = TokenStore.getRefreshToken(context)
                if (jwt.isNullOrBlank()) {
                    notice = "Для отправки анкеты необходимо войти в аккаунт."
                    destination = AuthDestination.LOGIN
                } else {
                    notice = null
                    surveySubmitting = true
                    coroutineScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            AuthApi.createUserSurvey(
                                baseUrl = serverBaseUrl,
                                jwt = jwt,
                                storedRefreshToken = refresh,
                                survey = UserSurveyRequest(
                                    weight = weight,
                                    height = height,
                                    goal = questionnaireGoal.trim().takeIf { it.isNotBlank() },
                                    recommendedTagsId = recommendedTagIds.toList(),
                                    excludedTagsId = excludedTagIds.toList()
                                )
                            )
                        }
                        surveySubmitting = false
                        when (result) {
                            is SurveyApiResult.Success -> {
                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                }
                                val suffix = accountPreferenceSuffix(currentAccountKey)
                                preferences.edit()
                                    .putBoolean(questionnaireCompletedPreferenceKey(currentAccountKey), true)
                                    .putBoolean(questionnairePendingPreferenceKey(currentAccountKey), false)
                                    .putBoolean("questionnaire_completed", true)
                                    .putString("survey_${suffix}_height", height.toString())
                                    .putString("survey_${suffix}_weight", weight.toString())
                                    .putString("survey_${suffix}_goal", questionnaireGoal.trim())
                                    .putString("survey_${suffix}_recommended_tags", recommendedTagIds.sorted().joinToString(","))
                                    .putString("survey_${suffix}_excluded_tags", excludedTagIds.sorted().joinToString(","))
                                    .apply()
                                currentProfile = currentProfile.copy(height = height.toString(), weight = weight.toString(), goal = questionnaireGoal.trim())
                                recommendedProfileTagIds = recommendedTagIds
                                excludedProfileTagIds = excludedTagIds
                                destination = AuthDestination.MAIN_APP
                                notice = null
                            }
                            is SurveyApiResult.Failure -> {
                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                }
                                if (result.httpStatus == 409) {
                                    // The survey endpoint is one-time. On a freshly installed
                                    // device the local completion flag is absent; a 409 here
                                    // means the server already has this user's survey.
                                    preferences.edit()
                                        .putBoolean(questionnaireCompletedPreferenceKey(currentAccountKey), true)
                                        .putBoolean(questionnairePendingPreferenceKey(currentAccountKey), false)
                                        .putBoolean("questionnaire_completed", true)
                                        .apply()
                                    destination = AuthDestination.MAIN_APP
                                    notice = "Анкета уже заполнена. Продолжаем работу с приложением."
                                } else {
                                    val details = result.fieldErrors.values.flatten().distinct().joinToString("\n")
                                    notice = if (details.isBlank()) result.message else "${result.message}\n$details"
                                    if (result.httpStatus == 401) requireFreshLogin("Сессия истекла при отправке анкеты. Войди повторно.")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Intro is optional and is not the server survey. A guest may leave it without
    // submitting authenticated survey data.
    val completeIntroWithoutSurvey: () -> Unit = {
        destination = if (isGuestSession) AuthDestination.GUEST_HOME else AuthDestination.QUESTION_BODY
    }

    val toggleTheme: () -> Unit = {}

    val navigateBack: () -> Unit = {
        destination = when (destination) {
            AuthDestination.SPLASH -> AuthDestination.SPLASH
            AuthDestination.SAFETY_NOTE -> AuthDestination.SPLASH
            AuthDestination.INTRO -> AuthDestination.SAFETY_NOTE
            AuthDestination.QUESTION_BODY -> AuthDestination.AUTH_WELCOME
            AuthDestination.QUESTION_GOAL -> AuthDestination.QUESTION_BODY
            AuthDestination.QUESTION_TAGS -> AuthDestination.QUESTION_GOAL
            AuthDestination.AUTH_WELCOME -> AuthDestination.SPLASH
            AuthDestination.LOGIN -> AuthDestination.AUTH_WELCOME
            AuthDestination.REGISTER -> AuthDestination.AUTH_WELCOME
            AuthDestination.REGISTER_CONTACT -> AuthDestination.REGISTER
            AuthDestination.REGISTRATION_VERIFY_CODE -> AuthDestination.REGISTER
            AuthDestination.RECOVERY -> AuthDestination.LOGIN
            AuthDestination.RECOVERY_VERIFY_CODE -> AuthDestination.RECOVERY
            AuthDestination.RESET_PASSWORD -> AuthDestination.RECOVERY_VERIFY_CODE
            AuthDestination.SERVER_SETTINGS -> serverSettingsReturn
            AuthDestination.GUEST_HOME -> AuthDestination.AUTH_WELCOME
            AuthDestination.SERVER_HELLO -> AuthDestination.AUTH_WELCOME
            AuthDestination.MAIN_APP -> AuthDestination.AUTH_WELCOME
            AuthDestination.WORKOUT_DETAIL -> AuthDestination.MAIN_APP
            AuthDestination.ADMIN_LIST -> AuthDestination.MAIN_APP
            AuthDestination.ADMIN_EDITOR -> AuthDestination.ADMIN_LIST
            AuthDestination.ADMIN_EXERCISES -> AuthDestination.ADMIN_LIST
            AuthDestination.ADMIN_EXERCISE_EDITOR -> AuthDestination.ADMIN_EXERCISES
            AuthDestination.ADMIN_COMPOSITION -> AuthDestination.ADMIN_LIST
            AuthDestination.ADMIN_TAG_LIST -> AuthDestination.MAIN_APP
            AuthDestination.ADMIN_TAG_EDITOR -> AuthDestination.ADMIN_TAG_LIST
            AuthDestination.PARTNERS -> AuthDestination.MAIN_APP
            AuthDestination.PARTNER_DETAILS -> AuthDestination.PARTNERS
            AuthDestination.PARTNER_EDITOR -> AuthDestination.PARTNERS
            AuthDestination.ADMIN_SHOP_CATEGORIES -> { mainReturnToShop = true; AuthDestination.MAIN_APP }
            AuthDestination.ADMIN_SHOP_PROMOCODES -> { mainReturnToShop = true; AuthDestination.MAIN_APP }
        }
    }

    val submitRegistration: () -> Unit = {
        registrationAttempted = true
        val loginError = registrationUsernameError(registrationLogin)
        val emailError = registrationEmailError(registrationEmail)
        val phoneError = registrationPhoneError(registrationPhone)
        val passwordError = passwordPolicyError(registrationPassword)
        val locallyValid = loginError == null && emailError == null && phoneError == null && passwordError == null

        // Step 1: validate locally and ask the server to send an email code.
        // Account creation is intentionally deferred until the user submits that code.
        if (locallyValid && !registrationSubmitting) {
            serverRegistrationFieldErrors = emptyMap()
            notice = null
            registrationSubmitting = true
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    AuthApi.requestEmailConfirmation(
                        baseUrl = serverBaseUrl,
                        login = registrationLogin,
                        email = registrationEmail
                    )
                }
                registrationSubmitting = false
                when (result) {
                    is EmailConfirmationApiResult.Success -> {
                        registrationVerificationCode = ""
                        registrationResendKey += 1
                        registrationContactMethod = "Почта"
                        registrationContact = registrationEmail
                        destination = AuthDestination.REGISTRATION_VERIFY_CODE
                        notice = null
                    }
                    is EmailConfirmationApiResult.Failure -> {
                        serverRegistrationFieldErrors = mapRegistrationFieldErrors(result.fieldErrors)
                        notice = result.message
                    }
                }
            }
        }
    }

    val submitLogin: () -> Unit = {
        when {
            loginIdentifier.isBlank() -> notice = "Введите логин, почту или телефон."
            loginIdentifierError(loginIdentifier) != null -> notice = loginIdentifierError(loginIdentifier)
            loginPassword.isBlank() -> notice = "Введите пароль."
            loginSubmitting -> Unit
            else -> {
                notice = null
                loginSubmitting = true
                coroutineScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        AuthApi.login(
                            baseUrl = serverBaseUrl,
                            credentials = LoginApiRequest(
                                identifier = if (!loginIdentifier.contains('@') && loginIdentifier.all { it.isDigit() || it in "+ ()-" }) {
                                    formatPhoneForRegistrationApi(loginIdentifier) ?: loginIdentifier
                                } else loginIdentifier,
                                password = loginPassword
                            )
                        )
                    }
                    loginSubmitting = false
                    when (result) {
                        is LoginApiResult.Success -> {
                            mainReturnToShop = false
                            TokenStore.saveTokens(context, result.jwt, result.refreshToken)
                            isGuestSession = false
                            val tokenIdentity = jwtAccountIdentity(result.jwt, loginIdentifier)
                            currentAccountKey = preferences.getString(accountAliasPreferenceKey(loginIdentifier), null)
                                ?: tokenIdentity
                            preferences.edit().putString("active_account_identity", currentAccountKey).apply()
                            currentProfile = UserProfile(
                                login = if (loginIdentifier.contains('@')) "" else loginIdentifier,
                                email = loginIdentifier.takeIf { it.contains('@') }.orEmpty()
                            )
                            currentUserName = currentProfile.displayName
                            loadCurrentProfile()
                            // A login is an existing account. On a new installation there
                            // is no local survey flag, so do not force the user through the
                            // one-time registration questionnaire again. Only an explicit
                            // pending marker written during registration resumes the survey.
                            val questionnairePending = preferences.getBoolean(
                                questionnairePendingPreferenceKey(currentAccountKey), false
                            )
                            destination = if (questionnairePending) {
                                resetQuestionnaireAnswers()
                                AuthDestination.QUESTION_BODY
                            } else {
                                AuthDestination.MAIN_APP
                            }
                            notice = null
                        }
                        is LoginApiResult.Failure -> {
                            val serverDetails = result.fieldErrors.values.flatten()
                                .distinct()
                                .joinToString("\n")
                            notice = if (serverDetails.isBlank()) result.message
                            else "${result.message}\n$serverDetails"
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        // Keep the branded splash visible briefly, then restore the persisted session.
        // SharedPreferences survives process death; refreshing here makes the saved
        // refresh token usable even when the previous JWT has expired.
        delay(1200)
        if (destination != AuthDestination.SPLASH) return@LaunchedEffect

        val storedRefreshToken = TokenStore.getRefreshToken(context)
        if (storedRefreshToken.isNullOrBlank()) {
            destination = if (preferences.getBoolean("safety_note_seen", false)) {
                AuthDestination.AUTH_WELCOME
            } else {
                AuthDestination.SAFETY_NOTE
            }
            return@LaunchedEffect
        }

        when (val refreshResult = withContext(Dispatchers.IO) {
            AuthApi.refreshAccessToken(serverBaseUrl, storedRefreshToken)
        }) {
            is com.sportakus.auth.data.api.RefreshTokenApiResult.Success -> {
                // Persist the rotated pair immediately: the old refresh token may no
                // longer be accepted after a successful refresh exchange.
                TokenStore.saveTokens(context, refreshResult.accessToken, refreshResult.refreshToken)
                isGuestSession = false

                val savedIdentity = preferences.getString("active_account_identity", "").orEmpty()
                currentAccountKey = savedIdentity.ifBlank {
                    jwtAccountIdentity(refreshResult.accessToken, currentUserName.ifBlank { "account" })
                }
                if (savedIdentity.isBlank()) {
                    preferences.edit().putString("active_account_identity", currentAccountKey).apply()
                }
                // Fetch the real account profile. A temporary profile endpoint/network
                // failure must not discard a valid refreshed authentication session.
                when (val profileResult = withContext(Dispatchers.IO) {
                    AuthApi.getCurrentUserName(serverBaseUrl, refreshResult.accessToken, refreshResult.refreshToken)
                }) {
                    is CurrentUserApiResult.Success -> {
                        currentProfile = profileResult.profile
                        persistCoinBalance(currentProfile.sportCoins)
                        currentUserName = currentProfile.displayName
                        if (!profileResult.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(
                                context,
                                profileResult.renewedAccessToken,
                                profileResult.renewedRefreshToken ?: refreshResult.refreshToken
                            )
                        }
                    }
                    is CurrentUserApiResult.Failure -> {
                        if (!profileResult.renewedAccessToken.isNullOrBlank()) {
                            TokenStore.saveTokens(
                                context,
                                profileResult.renewedAccessToken,
                                profileResult.renewedRefreshToken ?: refreshResult.refreshToken
                            )
                        }
                        if (profileResult.httpStatus == 401) {
                            TokenStore.clear(context)
                            preferences.edit().remove("active_account_identity").apply()
                            currentAccountKey = ""
                            notice = "Сессия больше не действительна. Войди в аккаунт повторно."
                            destination = AuthDestination.AUTH_WELCOME
                            return@LaunchedEffect
                        }
                        // Keep the session; profile details can be reloaded when the
                        // backend becomes available again.
                        currentUserName = currentProfile.displayName
                        notice = "Не удалось обновить данные профиля. Авторизация сохранена. ${profileResult.message}"
                    }
                }

                // Restore an interrupted survey only when this installation knows
                // that registration completed but the one-time survey is still pending.
                // No local marker means this is an existing account on this device.
                val questionnairePending = preferences.getBoolean(
                    questionnairePendingPreferenceKey(currentAccountKey), false
                )
                destination = if (questionnairePending) AuthDestination.QUESTION_BODY else AuthDestination.MAIN_APP
            }
            is com.sportakus.auth.data.api.RefreshTokenApiResult.Failure -> {
                if (refreshResult.httpStatus == 401) {
                    TokenStore.clear(context)
                    preferences.edit().remove("active_account_identity").apply()
                    currentAccountKey = ""
                    currentProfile = UserProfile()
                    currentUserName = ""
                    notice = "Срок действия сессии истёк. Войди в аккаунт повторно."
                    destination = if (preferences.getBoolean("safety_note_seen", false)) {
                        AuthDestination.AUTH_WELCOME
                    } else {
                        AuthDestination.SAFETY_NOTE
                    }
                } else {
                    // A network/server outage is not proof that the refresh token is
                    // invalid. Retain both tokens and let the user continue to the app;
                    // subsequent protected requests will retry refresh on HTTP 401.
                    currentAccountKey = preferences.getString("active_account_identity", "").orEmpty()
                    currentUserName = currentProfile.displayName
                    notice = "Не удалось проверить сохранённую сессию. Токены сохранены, повторная проверка будет выполнена при следующем запросе. ${refreshResult.message}"
                    val questionnairePending = currentAccountKey.isNotBlank() && preferences.getBoolean(
                        questionnairePendingPreferenceKey(currentAccountKey), false
                    )
                    destination = when {
                        currentAccountKey.isBlank() -> AuthDestination.AUTH_WELCOME
                        questionnairePending -> AuthDestination.QUESTION_BODY
                        else -> AuthDestination.MAIN_APP
                    }
                }
            }
        }
    }

    SportakusTheme(darkTheme = activeDarkTheme) {
        val view = LocalView.current
        val colors = MaterialTheme.colorScheme
        androidx.compose.runtime.SideEffect {
            view.context.findActivity()?.window?.let { window ->
                val barColor = if (destination == AuthDestination.SPLASH) android.graphics.Color.rgb(121, 181, 5) else colors.background.toArgb()
                window.statusBarColor = barColor
                window.navigationBarColor = barColor
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = destination != AuthDestination.SPLASH
                    isAppearanceLightNavigationBars = destination != AuthDestination.SPLASH
                }
            }
        }

        // Recreate screen-local remembered components when route or theme changes.
        // Form data lives in AuthApp state, so credentials and questionnaire answers persist.
        key(destination, activeDarkTheme) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = colors.background,
                contentColor = sportakusTextColor()
            ) {
                Box(Modifier.fillMaxSize().imePadding()) {
                    when (destination) {
                        AuthDestination.SPLASH -> SplashScreen()

                        AuthDestination.SAFETY_NOTE -> SafetyNoteScreen(darkTheme = activeDarkTheme) {
                            preferences.edit().putBoolean("safety_note_seen", true).apply()
                            destination = AuthDestination.AUTH_WELCOME
                        }

                        AuthDestination.INTRO -> IntroScreen(
                            onStart = { destination = AuthDestination.QUESTION_BODY },
                            onSkip = completeIntroWithoutSurvey
                        )

                        AuthDestination.QUESTION_BODY -> BodyMetricsScreen(
                            height = questionnaireHeight,
                            onHeightChange = { questionnaireHeight = it },
                            weight = questionnaireWeight,
                            onWeightChange = { questionnaireWeight = it },
                            progress = 1,
                            onBack = navigateBack,
                            onNext = { destination = AuthDestination.QUESTION_GOAL }
                        )

                        AuthDestination.QUESTION_GOAL -> SurveyGoalScreen(
                            goal = questionnaireGoal,
                            onGoalChange = { questionnaireGoal = it },
                            progress = 2,
                            onBack = navigateBack,
                            onNext = { destination = AuthDestination.QUESTION_TAGS; loadSurveyTags() },
                            onSkip = { questionnaireGoal = ""; destination = AuthDestination.QUESTION_TAGS; loadSurveyTags() }
                        )

                        AuthDestination.QUESTION_TAGS -> SurveyTagsScreen(
                            tags = surveyTagCatalog.toList(),
                            recommendedTagIds = recommendedTagIds,
                            excludedTagIds = excludedTagIds,
                            isLoading = surveyTagsLoading,
                            errorMessage = surveyTagsError,
                            progress = 3,
                            onBack = navigateBack,
                            onRetry = loadSurveyTags,
                            onToggleRecommended = { id ->
                                recommendedTagIds = if (id in recommendedTagIds) recommendedTagIds - id else recommendedTagIds + id
                                excludedTagIds = excludedTagIds - id
                            },
                            onToggleExcluded = { id ->
                                excludedTagIds = if (id in excludedTagIds) excludedTagIds - id else excludedTagIds + id
                                recommendedTagIds = recommendedTagIds - id
                            },
                            onNext = submitUserSurvey,
                            onSkip = submitUserSurvey,
                            isSubmitting = surveySubmitting
                        )

                        AuthDestination.AUTH_WELCOME -> AuthWelcomeScreen(
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            onRegisterEmail = {
                                registrationAttempted = false
                                serverRegistrationFieldErrors = emptyMap()
                                destination = AuthDestination.REGISTER
                            },
                            onLogin = { destination = AuthDestination.LOGIN },
                            onGuest = {
                                isGuestSession = true
                                currentAccountKey = "guest"
                                currentUserName = "Гость"
                                currentProfile = UserProfile()
                                activeWorkoutTitle = null
                                activeWorkoutSeconds = 0
                                activeWorkoutPaused = false
                                destination = AuthDestination.MAIN_APP
                            },
                            onProvider = { provider -> notice = "Регистрация через $provider пока не подключена к серверу." },
                            serverBaseUrl = serverBaseUrl,
                            onServerSettings = {
                                serverSettingsReturn = AuthDestination.AUTH_WELCOME
                                serverUrlDraft = serverBaseUrl
                                destination = AuthDestination.SERVER_SETTINGS
                            }
                        )

                        AuthDestination.LOGIN -> LoginScreen(
                            identifier = loginIdentifier,
                            onIdentifierChange = { loginIdentifier = it },
                            password = loginPassword,
                            onPasswordChange = { loginPassword = it },
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            onBack = { destination = AuthDestination.AUTH_WELCOME },
                            onForgotPassword = { destination = AuthDestination.RECOVERY },
                            onRegister = { destination = AuthDestination.REGISTER },
                            onLogin = submitLogin,
                            isSubmitting = loginSubmitting,
                            onSocialAuth = { provider ->
                                notice = "Вход через $provider пока не подключён к серверу."
                            }
                        )

                        AuthDestination.REGISTER -> RegistrationScreen(
                            username = registrationLogin,
                            onUsernameChange = {
                                registrationLogin = it
                                registrationLoginTouched = true
                                serverRegistrationFieldErrors = serverRegistrationFieldErrors - "login"
                            },
                            email = registrationEmail,
                            onEmailChange = {
                                registrationEmail = it
                                registrationEmailTouched = true
                                serverRegistrationFieldErrors = serverRegistrationFieldErrors - "email"
                            },
                            phone = registrationPhone,
                            onPhoneChange = {
                                registrationPhone = it
                                registrationPhoneTouched = true
                                serverRegistrationFieldErrors = serverRegistrationFieldErrors - "phone"
                            },
                            password = registrationPassword,
                            onPasswordChange = {
                                registrationPassword = it
                                registrationPasswordTouched = true
                                serverRegistrationFieldErrors = serverRegistrationFieldErrors - "password"
                            },
                            usernameError = serverRegistrationFieldErrors["login"]
                                ?: if (registrationLoginTouched || registrationAttempted) registrationUsernameError(registrationLogin) else null,
                            emailError = serverRegistrationFieldErrors["email"]
                                ?: if (registrationEmailTouched || registrationAttempted) registrationEmailError(registrationEmail) else null,
                            phoneError = serverRegistrationFieldErrors["phone"]
                                ?: if (registrationPhoneTouched || registrationAttempted) registrationPhoneError(registrationPhone) else null,
                            passwordError = serverRegistrationFieldErrors["password"]
                                ?: if (registrationPasswordTouched || registrationAttempted) passwordPolicyError(registrationPassword) else null,
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            onBack = { destination = AuthDestination.AUTH_WELCOME },
                            onLogin = { destination = AuthDestination.LOGIN },
                            onForgotPassword = { destination = AuthDestination.RECOVERY },
                            onRegister = submitRegistration,
                            onSocialAuth = { provider -> notice = "Регистрация через $provider пока не подключена к серверу." },
                            isSubmitting = registrationSubmitting
                        )

                        AuthDestination.REGISTER_CONTACT -> ContactConfirmationScreen(
                            method = registrationContactMethod,
                            onMethodChange = { method ->
                                registrationContactMethod = method
                                registrationContact = if (method == "Почта") registrationEmail else registrationPhone
                            },
                            contact = registrationContact,
                            onContactChange = {
                                registrationContact = it
                                if (registrationContactMethod == "Почта") registrationEmail = it else registrationPhone = it
                            },
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            onBack = { destination = AuthDestination.REGISTER },
                            onSendCode = {
                                val valid = if (registrationContactMethod == "Почта") registrationEmailError(registrationContact) == null else registrationPhoneError(registrationContact) == null && registrationContact.isNotBlank()
                                if (!valid) {
                                    notice = if (registrationContactMethod == "Почта") "Введите корректный адрес почты." else "Введите корректный номер с международным кодом страны."
                                } else {
                                    registrationVerificationCode = ""
                                    registrationResendKey += 1
                                    destination = AuthDestination.REGISTRATION_VERIFY_CODE
                                }
                            }
                        )

                        AuthDestination.REGISTRATION_VERIFY_CODE -> CodeConfirmationScreen(
                            title = "Подтверждение почты",
                            description = "Мы отправили шестизначный код подтверждения на\n${registrationEmail}",
                            code = registrationVerificationCode,
                            onCodeChange = { registrationVerificationCode = it },
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            resendResetKey = registrationResendKey,
                            isSubmitting = registrationSubmitting,
                            isResending = registrationCodeRequesting,
                            onResend = {
                                if (!registrationCodeRequesting && !registrationSubmitting) {
                                    registrationCodeRequesting = true
                                    coroutineScope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            AuthApi.requestEmailConfirmation(
                                                baseUrl = serverBaseUrl,
                                                login = registrationLogin,
                                                email = registrationEmail
                                            )
                                        }
                                        registrationCodeRequesting = false
                                        when (result) {
                                            is EmailConfirmationApiResult.Success -> {
                                                registrationVerificationCode = ""
                                                registrationResendKey += 1
                                                notice = null
                                            }
                                            is EmailConfirmationApiResult.Failure -> {
                                                notice = result.message
                                            }
                                        }
                                    }
                                }
                            },
                            onBack = {
                                registrationVerificationCode = ""
                                destination = AuthDestination.REGISTER
                            },
                            onConfirm = {
                                when {
                                    registrationVerificationCode.length != 6 -> notice = "Введите все 6 цифр кода из письма."
                                    registrationSubmitting || registrationCodeRequesting -> Unit
                                    else -> {
                                        notice = null
                                        registrationSubmitting = true
                                        coroutineScope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                AuthApi.register(
                                                    baseUrl = serverBaseUrl,
                                                    registration = RegisterRequest(
                                                        login = registrationLogin,
                                                        email = registrationEmail,
                                                        password = registrationPassword,
                                                        emailCode = registrationVerificationCode,
                                                        phone = registrationPhone.takeIf { it.isNotBlank() }
                                                            ?.let { formatPhoneForRegistrationApi(it) }
                                                    )
                                                )
                                            }
                                            registrationSubmitting = false
                                            when (result) {
                                                is RegisterApiResult.Success -> {
                                                    mainReturnToShop = false
                                                    TokenStore.saveTokens(context, result.jwt, result.refreshToken)
                                                    isGuestSession = false
                                                    currentAccountKey = jwtAccountIdentity(result.jwt, registrationEmail)
                                                    currentProfile = UserProfile(
                                                        login = registrationLogin.trim(),
                                                        email = registrationEmail.trim(),
                                                        phone = registrationPhone.takeIf { it.isNotBlank() }?.let { formatPhoneForRegistrationApi(it).orEmpty() }.orEmpty()
                                                    )
                                                    currentUserName = currentProfile.displayName
                                                    loadCurrentProfile()
                                                    preferences.edit()
                                                        .putString("active_account_identity", currentAccountKey)
                                                        .putString(accountAliasPreferenceKey(registrationLogin), currentAccountKey)
                                                        .putString(accountAliasPreferenceKey(registrationEmail), currentAccountKey)
                                                        .putString(accountAliasPreferenceKey(registrationPhone), currentAccountKey)
                                                        .putBoolean(questionnairePendingPreferenceKey(currentAccountKey), true)
                                                        .apply()
                                                    // A newly registered account must complete its survey.
                                                    resetQuestionnaireAnswers()
                                                    destination = AuthDestination.QUESTION_BODY
                                                    notice = null
                                                }
                                                is RegisterApiResult.Failure -> {
                                                    val mappedErrors = mapRegistrationFieldErrors(result.fieldErrors)
                                                    serverRegistrationFieldErrors = mappedErrors
                                                    val details = result.fieldErrors.values.flatten().distinct().joinToString("\n")
                                                    notice = if (details.isBlank()) result.message else "${result.message}\n$details"
                                                    if (result.accountCreated) {
                                                        // Do not submit registration a second time: the backend may already have created the account.
                                                        loginIdentifier = registrationEmail
                                                        loginPassword = registrationPassword
                                                        destination = AuthDestination.LOGIN
                                                    } else if (mappedErrors.keys.any { it !in setOf("code", "emailcode") }) {
                                                        destination = AuthDestination.REGISTER
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        )

                        AuthDestination.RECOVERY -> RecoveryScreen(
                            method = recoveryMethod,
                            onMethodChange = { recoveryMethod = it; recoveryContact = "" },
                            contact = recoveryContact,
                            onContactChange = { recoveryContact = it },
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            onBack = { destination = AuthDestination.LOGIN },
                            onSendCode = {
                                val kind = when (recoveryMethod) {
                                    "Почта" -> "email"
                                    "Телефон" -> "phone"
                                    else -> "login"
                                }
                                val locallyValid = when (kind) {
                                    "email" -> registrationEmailError(recoveryContact) == null
                                    "phone" -> recoveryContact.isNotBlank() && isCompleteInternationalPhone(recoveryContact)
                                    else -> recoveryContact.isNotBlank()
                                }
                                if (!locallyValid) {
                                    notice = when (kind) {
                                        "email" -> "Введите корректный адрес почты."
                                        "phone" -> "Введите корректный номер с международным кодом страны."
                                        else -> "Введите имя пользователя."
                                    }
                                } else if (!recoverySubmitting) {
                                    recoverySubmitting = true
                                    notice = null
                                    coroutineScope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            AuthApi.requestPasswordReset(
                                                baseUrl = serverBaseUrl,
                                                contactKind = kind,
                                                identifier = if (kind == "phone") {
                                                    formatPhoneForRegistrationApi(recoveryContact) ?: recoveryContact
                                                } else recoveryContact.trim()
                                            )
                                        }
                                        recoverySubmitting = false
                                        when (result) {
                                            is PasswordRecoveryApiResult.Success -> {
                                                if (result.codeToken.isNullOrBlank()) {
                                                    notice = "Сервер отправил ответ без codeToken. Проверь контракт forgot-password/request."
                                                } else {
                                                    recoveryCodeToken = result.codeToken
                                                    recoveryResetToken = ""
                                                    recoveryVerificationCode = ""
                                                    recoveryResendKey += 1
                                                    destination = AuthDestination.RECOVERY_VERIFY_CODE
                                                }
                                            }
                                            is PasswordRecoveryApiResult.Failure -> notice = result.message
                                        }
                                    }
                                }
                            }
                        )

                        AuthDestination.RECOVERY_VERIFY_CODE -> CodeConfirmationScreen(
                            title = "Восстановление пароля",
                            description = "Введите код подтверждения, отправленный на\n${if (recoveryMethod == "Телефон") formatInternationalPhone(recoveryContact) else recoveryContact}",
                            code = recoveryVerificationCode,
                            onCodeChange = { recoveryVerificationCode = it.filter(Char::isDigit).take(8) },
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            resendResetKey = recoveryResendKey,
                            isSubmitting = recoverySubmitting,
                            onResend = {
                                if (!recoverySubmitting) {
                                    recoverySubmitting = true
                                    coroutineScope.launch {
                                        val kind = when (recoveryMethod) {
                                            "Почта" -> "email"
                                            "Телефон" -> "phone"
                                            else -> "login"
                                        }
                                        val resendResult = withContext(Dispatchers.IO) {
                                            AuthApi.requestPasswordReset(
                                                baseUrl = serverBaseUrl,
                                                contactKind = kind,
                                                identifier = if (kind == "phone") formatPhoneForRegistrationApi(recoveryContact) ?: recoveryContact else recoveryContact.trim()
                                            )
                                        }
                                        recoverySubmitting = false
                                        when (resendResult) {
                                            is PasswordRecoveryApiResult.Success -> {
                                                if (!resendResult.codeToken.isNullOrBlank()) {
                                                    recoveryCodeToken = resendResult.codeToken
                                                    recoveryVerificationCode = ""
                                                    recoveryResendKey += 1
                                                    notice = null
                                                } else notice = "Сервер не вернул codeToken для повторной отправки."
                                            }
                                            is PasswordRecoveryApiResult.Failure -> notice = resendResult.message
                                        }
                                    }
                                }
                            },
                            onBack = { destination = AuthDestination.RECOVERY },
                            onConfirm = {
                                if (recoveryVerificationCode.length != 6) {
                                    notice = "Введите все 6 цифр кода подтверждения."
                                } else if (!recoverySubmitting) {
                                    recoverySubmitting = true
                                    coroutineScope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            AuthApi.verifyPasswordResetCode(
                                                baseUrl = serverBaseUrl,
                                                contactKind = when (recoveryMethod) {
                                                    "Почта" -> "email"
                                                    "Телефон" -> "phone"
                                                    else -> "login"
                                                },
                                                identifier = if (recoveryMethod == "Телефон") {
                                                    formatPhoneForRegistrationApi(recoveryContact) ?: recoveryContact
                                                } else recoveryContact.trim(),
                                                codeToken = recoveryCodeToken,
                                                emailCode = recoveryVerificationCode
                                            )
                                        }
                                        recoverySubmitting = false
                                        when (result) {
                                            is PasswordRecoveryApiResult.Success -> {
                                                recoveryResetToken = result.resetToken.orEmpty()
                                                destination = AuthDestination.RESET_PASSWORD
                                                notice = null
                                            }
                                            is PasswordRecoveryApiResult.Failure -> notice = result.message
                                        }
                                    }
                                }
                            }
                        )

                        AuthDestination.RESET_PASSWORD -> ResetPasswordScreen(
                            password = newPassword,
                            onPasswordChange = { newPassword = it },
                            confirmPassword = confirmPassword,
                            onConfirmPasswordChange = { confirmPassword = it },
                            darkTheme = activeDarkTheme,
                            onToggleTheme = toggleTheme,
                            onBack = { destination = AuthDestination.RECOVERY_VERIFY_CODE },
                            passwordValidationError = if (newPassword.isNotEmpty()) passwordPolicyError(newPassword) else null,
                            onReset = {
                                when {
                                    newPassword.isBlank() -> notice = "Введите новый пароль."
                                    passwordPolicyError(newPassword) != null -> notice = passwordPolicyError(newPassword)
                                    newPassword != confirmPassword -> notice = "Пароли не совпадают."
                                    recoverySubmitting -> Unit
                                    else -> {
                                        recoverySubmitting = true
                                        notice = null
                                        coroutineScope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                AuthApi.resetPassword(
                                                    baseUrl = serverBaseUrl,
                                                    contactKind = when (recoveryMethod) {
                                                        "Почта" -> "email"
                                                        "Телефон" -> "phone"
                                                        else -> "login"
                                                    },
                                                    identifier = if (recoveryMethod == "Телефон") {
                                                        formatPhoneForRegistrationApi(recoveryContact) ?: recoveryContact
                                                    } else recoveryContact.trim(),
                                                    resetPasswordToken = recoveryResetToken,
                                                    newPassword = newPassword
                                                )
                                            }
                                            recoverySubmitting = false
                                            when (result) {
                                                is AuthActionApiResult.Success -> {
                                                    destination = AuthDestination.LOGIN
                                                    loginPassword = ""
                                                    newPassword = ""
                                                    confirmPassword = ""
                                                    recoveryCodeToken = ""
                                                    recoveryResetToken = ""
                                                    recoveryVerificationCode = ""
                                                    notice = "Пароль успешно изменён. Теперь войдите с новым паролем."
                                                }
                                                is AuthActionApiResult.Failure -> notice = result.message
                                            }
                                        }
                                    }
                                }
                            }
                        )

                        AuthDestination.SERVER_SETTINGS -> ServerSettingsScreen(
                            darkTheme = activeDarkTheme,
                            baseUrl = serverUrlDraft,
                            onBaseUrlChange = { serverUrlDraft = it },
                            onBack = { destination = serverSettingsReturn },
                            onSave = {
                                val normalized = normalizeBaseUrl(serverUrlDraft)
                                if (normalized == null) {
                                    notice = "Введи полный адрес с http:// или https://, например http://10.0.2.2:5000."
                                } else {
                                    serverBaseUrl = normalized
                                    serverUrlDraft = normalized
                                    preferences.edit().putString("api_base_url", normalized).apply()
                                    destination = serverSettingsReturn
                                    notice = "Адрес сервера сохранён: $normalized"
                                }
                            }
                        )

                        AuthDestination.GUEST_HOME -> DemoGuestHome(
                            onBackToAuth = { destination = AuthDestination.AUTH_WELCOME }
                        )

                        AuthDestination.MAIN_APP -> {
                            val completedTaskSessions = userWorkoutHistory.filter { it.taskStatus == "COMPLETED" }
                            val estimatedCompletedMinutes = completedTaskSessions.sumOf { session ->
                                serverTaskCatalog.firstOrNull { it.id.equals(session.taskId, ignoreCase = true) }
                                    ?.estimatedDurationMinutes?.coerceAtLeast(0) ?: 0
                            }
                            MainAppScreen(
                            username = currentUserName,
                            profile = currentProfile,
                            profileTags = surveyTagCatalog.toList(),
                            recommendedTagIds = recommendedProfileTagIds,
                            excludedTagIds = excludedProfileTagIds,
                            exercises = exerciseCatalog.toList(),
                            workoutCatalogLoading = workoutCatalogLoading,
                            workoutCatalogError = workoutCatalogError,
                            favoriteExerciseIds = favoriteExerciseIds,
                            startOnShop = mainReturnToShop,
                            coinBalanceHistory = coinBalanceHistory,
                            workoutRewardEntries = workoutRewardEntries,
                            totalCompletedWorkoutCount = maxOf(currentProfile.totalWorkouts, completedTaskSessions.size),
                            totalCompletedWorkoutMinutes = if (currentProfile.totalMinutes > 0) currentProfile.totalMinutes else estimatedCompletedMinutes,
                            workoutMinutesAreEstimated = currentProfile.totalMinutes <= 0 && estimatedCompletedMinutes > 0,
                            boughtItems = boughtItems.toList(),
                            purchaseItemName = purchasedItemName,
                            purchaseClaimedAt = purchasedClaimedAt,
                            activeWorkoutTask = exerciseCatalog.firstOrNull { it.id == activeWorkoutTaskId },
                            activeWorkoutProgress = activeWorkoutProgress,
                            activeWorkoutTaskId = activeWorkoutTaskId,
                            activeWorkoutActionLoading = activeWorkoutActionLoading || activeWorkoutProgressLoading,
                            streakDays = streakDays,
                            shopProducts = shopProducts.toList(),
                            shopCategories = shopCategories.toList(),
                            partners = partnerCatalog.toList(),
                            shopLoading = shopLoading,
                            shopMessage = shopMessage,
                            buyingShopItemId = buyingShopItemId,
                            purchasedPromocode = purchasedPromocode,
                            activeWorkoutTitle = activeWorkoutTitle,
                            activeWorkoutSeconds = activeWorkoutSeconds,
                            activeWorkoutPaused = activeWorkoutPaused,
                            onToggleWorkoutPause = { activeWorkoutPaused = !activeWorkoutPaused },
                            onFinishWorkout = finishActiveWorkout,
                            onCancelWorkout = cancelActiveWorkout,
                            onUpdateExerciseStatus = updateActiveExerciseStatus,
                            isAdmin = jwtHasAdminRole(TokenStore.getAccessToken(context)),
                            roleLabel = jwtRoleLabel(TokenStore.getAccessToken(context)),
                            onOpenExercise = { id ->
                                selectedExerciseId = id
                                destination = AuthDestination.WORKOUT_DETAIL
                            },
                            onToggleFavorite = toggleFavorite,
                            onOpenAdmin = { destination = AuthDestination.ADMIN_LIST },
                            onOpenTagAdmin = {
                                if (jwtHasAdminRole(TokenStore.getAccessToken(context))) {
                                    tagAdminMessage = null
                                    destination = AuthDestination.ADMIN_TAG_LIST
                                    loadSurveyTags()
                                } else {
                                    notice = "Управление тегами доступно только пользователям с ролью ADMIN."
                                }
                            },
                            onOpenPartners = {
                                mainReturnToShop = true
                                partnerMessage = null
                                destination = AuthDestination.PARTNERS
                                loadPartners()
                            },
                            onAddPartner = {
                                mainReturnToShop = true
                                if (jwtHasAdminRole(TokenStore.getAccessToken(context))) {
                                    selectedPartner = null
                                    partnerMessage = null
                                    loadPartners()
                                    destination = AuthDestination.PARTNER_EDITOR
                                } else {
                                    notice = "Добавление партнёров доступно только пользователям с ролью ADMIN."
                                }
                            },
                            onOpenShop = {
                                shopMessage = null
                                loadPartners()
                                loadShopCatalog()
                            },
                            onConsumeStartOnShop = { mainReturnToShop = false },
                            onCreateShopProduct = { request ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для создания товаров требуется роль ADMIN."
                                } else {
                                    runShopMutation(
                                        { ShopApi.createItem(serverBaseUrl, request, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Товар создан.", loadShopCatalog
                                    )
                                }
                            },
                            onUpdateShopProduct = { itemId, request ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для изменения товаров требуется роль ADMIN."
                                } else {
                                    runShopMutation(
                                        { ShopApi.updateItem(serverBaseUrl, itemId, request, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Товар обновлён.", loadShopCatalog
                                    )
                                }
                            },
                            onDeleteShopProduct = { product ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для удаления товаров требуется роль ADMIN."
                                } else {
                                    runShopMutation(
                                        { ShopApi.deleteItem(serverBaseUrl, product.id, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Товар удалён.", loadShopCatalog
                                    )
                                }
                            },
                            onBuyShopProduct = buyShopProduct,
                            onDismissShopPurchase = {
                                purchasedPromocode = null
                                purchasedItemName = null
                                purchasedClaimedAt = null
                            },
                            onManageShopCategories = {
                                if (jwtHasAdminRole(TokenStore.getAccessToken(context))) {
                                    mainReturnToShop = true
                                    shopMessage = null
                                    destination = AuthDestination.ADMIN_SHOP_CATEGORIES
                                    loadShopCatalog()
                                } else shopMessage = "Управление категориями доступно только пользователям с ролью ADMIN."
                            },
                            onManageShopPromocodes = {
                                if (jwtHasAdminRole(TokenStore.getAccessToken(context))) {
                                    mainReturnToShop = true
                                    shopMessage = null
                                    destination = AuthDestination.ADMIN_SHOP_PROMOCODES
                                    loadShopCatalog()
                                    loadShopPromocodes()
                                } else shopMessage = "Управление промокодами доступно только пользователям с ролью ADMIN."
                            },
                            onRequestEmailCode = { newEmail, completed ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank()) {
                                    completed(false, "Сессия не найдена. Войди в аккаунт повторно.")
                                } else {
                                    coroutineScope.launch {
                                        when (val result = withContext(Dispatchers.IO) {
                                            AuthApi.requestCurrentUserEmailConfirmation(serverBaseUrl, jwt, refresh, newEmail)
                                        }) {
                                            is AuthActionApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                }
                                                completed(true, "Код отправлен. Он действует 15 минут.")
                                            }
                                            is AuthActionApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                }
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                                completed(false, result.message)
                                            }
                                        }
                                    }
                                }
                            },
                            onLogout = {
                                val accessToken = TokenStore.getAccessToken(context)
                                val refreshToken = TokenStore.getRefreshToken(context)
                                coroutineScope.launch {
                                    val remoteLogoutResult = if (!accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank()) {
                                        withContext(Dispatchers.IO) {
                                            AuthApi.logout(serverBaseUrl, accessToken, refreshToken)
                                        }
                                    } else {
                                        null
                                    }

                                    // Always clear the local session so the user can leave
                                    // the account even when the device is offline. The
                                    // message distinguishes remote logout success/failure.
                                    TokenStore.clear(context)
                                    isGuestSession = false
                                    currentAccountKey = ""
                                    mainReturnToShop = false
                                    currentProfile = UserProfile()
                                    currentUserName = ""
                                    activeWorkoutTitle = null
                                    activeWorkoutSeconds = 0
                                    activeWorkoutPaused = false
                                    preferences.edit().remove("active_account_identity").apply()
                                    destination = AuthDestination.AUTH_WELCOME

                                    notice = when (remoteLogoutResult) {
                                        is AuthActionApiResult.Success -> null
                                        is AuthActionApiResult.Failure -> "На устройстве выход выполнен, но сервер не подтвердил завершение сессии: ${remoteLogoutResult.message}"
                                        null -> "Локальная сессия очищена. Для серверного выхода не хватило токенов авторизации."
                                    }
                                }
                            },
                            onProfileSave = { update, recommendedIds, excludedIds, onCompleted ->
                                val tagsChanged = recommendedIds != recommendedProfileTagIds || excludedIds != excludedProfileTagIds
                                if (profileSaving) {
                                    onCompleted(false, "Сохранение уже выполняется.")
                                } else if (!update.hasChanges && !tagsChanged) {
                                    onCompleted(true, "Изменений нет.")
                                } else {
                                    profileSaving = true
                                    notice = null
                                    coroutineScope.launch {
                                        var saveSucceeded = true
                                        var saveMessage = "Профиль сохранён."
                                        val jwt = TokenStore.getAccessToken(context)
                                        var refresh = TokenStore.getRefreshToken(context)
                                        val suffix = accountPreferenceSuffix(currentAccountKey)
                                        if (jwt.isNullOrBlank()) {
                                            saveSucceeded = false
                                            saveMessage = "Сессия не найдена. Войди в аккаунт повторно."
                                        } else {
                                            fun storeRenewedTokens(access: String?, rotatedRefresh: String?) {
                                                if (!access.isNullOrBlank()) {
                                                    TokenStore.saveTokens(context, access, rotatedRefresh ?: refresh)
                                                    refresh = rotatedRefresh ?: refresh
                                                }
                                            }

                                            // Height and weight belong to the one-time survey endpoint.
                                            // They are saved locally per account because the 02.12 API
                                            // does not define a profile-edit endpoint for these values.
                                            val localEditor = preferences.edit()
                                            update.height?.let { localEditor.putString("survey_${suffix}_height", it.toString()) }
                                            update.weight?.let { localEditor.putString("survey_${suffix}_weight", it.toString()) }
                                            localEditor.apply()
                                            currentProfile = currentProfile.copy(
                                                height = update.height?.toString() ?: currentProfile.height,
                                                weight = update.weight?.toString() ?: currentProfile.weight
                                            )

                                            // The goal has its own PUT endpoint and must not be sent to /users/me.
                                            if (update.goal != null) {
                                                when (val result = withContext(Dispatchers.IO) {
                                                    AuthApi.updateUserGoal(serverBaseUrl, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh, update.goal)
                                                }) {
                                                    is SurveyApiResult.Success -> {
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        currentProfile = currentProfile.copy(goal = update.goal.orEmpty())
                                                        preferences.edit().putString("survey_${suffix}_goal", update.goal.orEmpty()).apply()
                                                    }
                                                    is SurveyApiResult.Failure -> {
                                                        saveSucceeded = false
                                                        saveMessage = result.message
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        if (result.httpStatus == 401) requireFreshLogin(result.message)
                                                    }
                                                }
                                            }

                                            // Only account identity/contact/password fields are sent to PUT /users/me.
                                            val accountUpdate = update.copy(weight = null, height = null, goal = null)
                                            if (saveSucceeded && accountUpdate.hasChanges) {
                                                when (val result = withContext(Dispatchers.IO) {
                                                    AuthApi.updateCurrentUserProfile(serverBaseUrl, TokenStore.getAccessToken(context) ?: jwt, accountUpdate, TokenStore.getRefreshToken(context) ?: refresh)
                                                }) {
                                                    is AuthActionApiResult.Success -> {
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        currentProfile = currentProfile.copy(
                                                            login = accountUpdate.newLogin ?: currentProfile.login,
                                                            nickname = accountUpdate.newNickname ?: currentProfile.nickname,
                                                            email = accountUpdate.newEmail ?: currentProfile.email,
                                                            phone = accountUpdate.newPhone ?: currentProfile.phone
                                                        )
                                                    }
                                                    is AuthActionApiResult.Failure -> {
                                                        saveSucceeded = false
                                                        saveMessage = result.message
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        if (result.httpStatus == 401) requireFreshLogin(result.message)
                                                    }
                                                }
                                            }

                                            // Save recommended and excluded tag selections to their dedicated endpoints.
                                            if (saveSucceeded && recommendedIds != recommendedProfileTagIds) {
                                                when (val result = withContext(Dispatchers.IO) {
                                                    AuthApi.updateRecommendedTags(serverBaseUrl, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh, recommendedIds.toList())
                                                }) {
                                                    is SurveyApiResult.Success -> {
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        recommendedProfileTagIds = recommendedIds
                                                        preferences.edit().putString("survey_${suffix}_recommended_tags", recommendedIds.sorted().joinToString(",")).apply()
                                                    }
                                                    is SurveyApiResult.Failure -> {
                                                        saveSucceeded = false
                                                        saveMessage = result.message
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        if (result.httpStatus == 401) requireFreshLogin(result.message)
                                                    }
                                                }
                                            }
                                            if (saveSucceeded && excludedIds != excludedProfileTagIds) {
                                                when (val result = withContext(Dispatchers.IO) {
                                                    AuthApi.updateExcludedTags(serverBaseUrl, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh, excludedIds.toList())
                                                }) {
                                                    is SurveyApiResult.Success -> {
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        excludedProfileTagIds = excludedIds
                                                        preferences.edit().putString("survey_${suffix}_excluded_tags", excludedIds.sorted().joinToString(",")).apply()
                                                    }
                                                    is SurveyApiResult.Failure -> {
                                                        saveSucceeded = false
                                                        saveMessage = result.message
                                                        storeRenewedTokens(result.renewedAccessToken, result.renewedRefreshToken)
                                                        if (result.httpStatus == 401) requireFreshLogin(result.message)
                                                    }
                                                }
                                            }
                                        }

                                        currentUserName = currentProfile.displayName
                                        notice = if (saveSucceeded) null else saveMessage
                                        profileSaving = false
                                        onCompleted(saveSucceeded, saveMessage)
                                    }
                                }
                            }
                            )
                        }

                        AuthDestination.WORKOUT_DETAIL -> {
                            val exercise = exerciseCatalog.firstOrNull { it.id == selectedExerciseId }
                            if (exercise == null) {
                                destination = AuthDestination.MAIN_APP
                            } else {
                                WorkoutDetailScreen(
                                    exercise = exercise,
                                    isFavorite = exercise.id in favoriteExerciseIds,
                                    onToggleFavorite = { toggleFavorite(exercise.id) },
                                    onBack = { destination = AuthDestination.MAIN_APP },
                                    onStart = { startWorkout(exercise) }
                                )
                            }
                        }

                        AuthDestination.ADMIN_LIST -> AdminTasksScreen(
                            tasks = serverTaskCatalog.toList(),
                            isLoading = workoutCatalogLoading,
                            message = adminCatalogMessage ?: workoutCatalogError,
                            onBack = { destination = AuthDestination.MAIN_APP },
                            onRefresh = loadWorkoutCatalog,
                            onOpenExercises = { adminCatalogMessage = null; destination = AuthDestination.ADMIN_EXERCISES },
                            onAdd = { selectedAdminTask = null; adminCatalogMessage = null; destination = AuthDestination.ADMIN_EDITOR },
                            onEdit = { task -> selectedAdminTask = task; adminCatalogMessage = null; destination = AuthDestination.ADMIN_EDITOR },
                            onComposition = { task -> selectedAdminTask = task; adminCatalogMessage = null; destination = AuthDestination.ADMIN_COMPOSITION },
                            onDelete = { task ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    adminCatalogMessage = "Для удаления заданий требуется роль ADMIN."
                                } else if (!adminCatalogSaving) {
                                    adminCatalogSaving = true
                                    coroutineScope.launch {
                                        when (val result = withContext(Dispatchers.IO) { AuthApi.deleteTask(serverBaseUrl, jwt, refresh, task.id) }) {
                                            is CatalogMutationApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = null
                                                loadWorkoutCatalog()
                                            }
                                            is CatalogMutationApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                        adminCatalogSaving = false
                                    }
                                }
                            }
                        )

                        AuthDestination.ADMIN_EDITOR -> AdminTaskEditorScreen(
                            initial = selectedAdminTask,
                            saving = adminCatalogSaving,
                            message = adminCatalogMessage,
                            onCancel = { destination = AuthDestination.ADMIN_LIST },
                            onSave = { request ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    adminCatalogMessage = "Для управления заданиями требуется роль ADMIN."
                                } else if (!adminCatalogSaving) {
                                    adminCatalogSaving = true
                                    adminCatalogMessage = null
                                    coroutineScope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            selectedAdminTask?.let { AuthApi.updateTask(serverBaseUrl, jwt, refresh, it.id, request) }
                                                ?: AuthApi.createTask(serverBaseUrl, jwt, refresh, request)
                                        }
                                        when (result) {
                                            is CatalogMutationApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = null
                                                destination = AuthDestination.ADMIN_LIST
                                                loadWorkoutCatalog()
                                            }
                                            is CatalogMutationApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                        adminCatalogSaving = false
                                    }
                                }
                            }
                        )

                        AuthDestination.ADMIN_EXERCISES -> AdminExercisesScreen(
                            exercises = serverExerciseCatalog.toList(),
                            isLoading = workoutCatalogLoading,
                            message = adminCatalogMessage ?: workoutCatalogError,
                            onBack = { destination = AuthDestination.ADMIN_LIST },
                            onRefresh = loadWorkoutCatalog,
                            onAdd = { selectedServerExercise = null; adminCatalogMessage = null; destination = AuthDestination.ADMIN_EXERCISE_EDITOR },
                            onEdit = { exercise -> selectedServerExercise = exercise; adminCatalogMessage = null; destination = AuthDestination.ADMIN_EXERCISE_EDITOR },
                            onDelete = { exercise ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    adminCatalogMessage = "Для удаления упражнений требуется роль ADMIN."
                                } else if (!adminCatalogSaving) {
                                    adminCatalogSaving = true
                                    coroutineScope.launch {
                                        when (val result = withContext(Dispatchers.IO) { AuthApi.deleteExercise(serverBaseUrl, jwt, refresh, exercise.id) }) {
                                            is CatalogMutationApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = null
                                                loadWorkoutCatalog()
                                            }
                                            is CatalogMutationApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                        adminCatalogSaving = false
                                    }
                                }
                            }
                        )

                        AuthDestination.ADMIN_EXERCISE_EDITOR -> AdminServerExerciseEditorScreen(
                            initial = selectedServerExercise,
                            saving = adminCatalogSaving,
                            message = adminCatalogMessage,
                            onCancel = { destination = AuthDestination.ADMIN_EXERCISES },
                            onSave = { request ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    adminCatalogMessage = "Для управления упражнениями требуется роль ADMIN."
                                } else if (!adminCatalogSaving) {
                                    adminCatalogSaving = true
                                    adminCatalogMessage = null
                                    coroutineScope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            selectedServerExercise?.let { AuthApi.updateExercise(serverBaseUrl, jwt, refresh, it.id, request) }
                                                ?: AuthApi.createExercise(serverBaseUrl, jwt, refresh, request)
                                        }
                                        when (result) {
                                            is CatalogMutationApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = null
                                                destination = AuthDestination.ADMIN_EXERCISES
                                                loadWorkoutCatalog()
                                            }
                                            is CatalogMutationApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                adminCatalogMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                        adminCatalogSaving = false
                                    }
                                }
                            }
                        )

                        AuthDestination.ADMIN_COMPOSITION -> {
                            val task = selectedAdminTask
                            if (task == null) {
                                destination = AuthDestination.ADMIN_LIST
                            } else {
                                AdminTaskCompositionScreen(
                                    task = task,
                                    exercises = serverExerciseCatalog.toList(),
                                    tags = surveyTagCatalog.toList(),
                                    saving = adminCatalogSaving,
                                    message = adminCatalogMessage,
                                    onBack = { destination = AuthDestination.ADMIN_LIST },
                                    onSave = { links, tagIds ->
                                        val jwt = TokenStore.getAccessToken(context)
                                        val refresh = TokenStore.getRefreshToken(context)
                                        if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                            adminCatalogMessage = "Для изменения состава задания требуется роль ADMIN."
                                        } else if (!adminCatalogSaving) {
                                            adminCatalogSaving = true
                                            adminCatalogMessage = null
                                            coroutineScope.launch {
                                                var failure: String? = null
                                                val first = withContext(Dispatchers.IO) { AuthApi.updateTaskExercises(serverBaseUrl, jwt, refresh, task.id, links) }
                                                when (first) {
                                                    is CatalogMutationApiResult.Success -> {
                                                        if (!first.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, first.renewedAccessToken, first.renewedRefreshToken ?: refresh)
                                                        val activeJwt = TokenStore.getAccessToken(context) ?: jwt
                                                        val activeRefresh = TokenStore.getRefreshToken(context) ?: refresh
                                                        when (val second = withContext(Dispatchers.IO) { AuthApi.updateTaskTags(serverBaseUrl, activeJwt, activeRefresh, task.id, tagIds) }) {
                                                            is CatalogMutationApiResult.Success -> {
                                                                if (!second.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, second.renewedAccessToken, second.renewedRefreshToken ?: activeRefresh)
                                                                destination = AuthDestination.ADMIN_LIST
                                                                adminCatalogMessage = null
                                                                loadWorkoutCatalog()
                                                            }
                                                            is CatalogMutationApiResult.Failure -> {
                                                                failure = second.message
                                                                if (!second.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, second.renewedAccessToken, second.renewedRefreshToken ?: activeRefresh)
                                                                if (second.httpStatus == 401) requireFreshLogin(second.message)
                                                            }
                                                        }
                                                    }
                                                    is CatalogMutationApiResult.Failure -> {
                                                        failure = first.message
                                                        if (!first.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, first.renewedAccessToken, first.renewedRefreshToken ?: refresh)
                                                        if (first.httpStatus == 401) requireFreshLogin(first.message)
                                                    }
                                                }
                                                if (failure != null) adminCatalogMessage = failure
                                                adminCatalogSaving = false
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        AuthDestination.ADMIN_TAG_LIST -> AdminTagListScreen(
                            tags = surveyTagCatalog.toList(),
                            isLoading = surveyTagsLoading,
                            errorMessage = surveyTagsError ?: tagAdminMessage,
                            onBack = { destination = AuthDestination.MAIN_APP },
                            onRefresh = loadSurveyTags,
                            onAdd = {
                                selectedAdminTag = null
                                tagAdminMessage = null
                                destination = AuthDestination.ADMIN_TAG_EDITOR
                            },
                            onEdit = { tag ->
                                selectedAdminTag = tag
                                tagAdminMessage = null
                                destination = AuthDestination.ADMIN_TAG_EDITOR
                            },
                            onDelete = { tag ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    tagAdminMessage = "Для удаления тегов требуется роль ADMIN."
                                } else if (!tagAdminSaving) {
                                    tagAdminSaving = true
                                    coroutineScope.launch {
                                        when (val result = withContext(Dispatchers.IO) {
                                            AuthApi.deleteTag(serverBaseUrl, jwt, refresh, tag.id)
                                        }) {
                                            is TagMutationApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                surveyTagCatalog.removeAll { it.id == tag.id }
                                                tagAdminMessage = null
                                                loadWorkoutCatalog()
                                            }
                                            is TagMutationApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                tagAdminMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                        tagAdminSaving = false
                                    }
                                }
                            }
                        )

                        AuthDestination.ADMIN_TAG_EDITOR -> AdminTagEditorScreen(
                            initial = selectedAdminTag,
                            isSaving = tagAdminSaving,
                            message = tagAdminMessage,
                            onCancel = { destination = AuthDestination.ADMIN_TAG_LIST },
                            onSave = { code, name ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    tagAdminMessage = "Для управления тегами требуется роль ADMIN."
                                } else if (!tagAdminSaving) {
                                    tagAdminSaving = true
                                    tagAdminMessage = null
                                    coroutineScope.launch {
                                        val request = TagUpsertRequest(code = code, name = name)
                                        val result = withContext(Dispatchers.IO) {
                                            if (selectedAdminTag == null) AuthApi.createTag(serverBaseUrl, jwt, refresh, request)
                                            else AuthApi.updateTag(serverBaseUrl, jwt, refresh, selectedAdminTag!!.id, request)
                                        }
                                        when (result) {
                                            is TagMutationApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                tagAdminMessage = null
                                                destination = AuthDestination.ADMIN_TAG_LIST
                                                loadWorkoutCatalog()
                                            }
                                            is TagMutationApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                tagAdminMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                        tagAdminSaving = false
                                    }
                                }
                            }
                        )

                        AuthDestination.ADMIN_SHOP_CATEGORIES -> AdminShopCategoriesScreen(
                            categories = shopCategories.toList(),
                            isLoading = shopLoading || shopSaving,
                            message = shopMessage,
                            onBack = { mainReturnToShop = true; destination = AuthDestination.MAIN_APP },
                            onRefresh = loadShopCatalog,
                            onSave = { categoryId, request ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для управления категориями требуется роль ADMIN."
                                } else if (categoryId == null) {
                                    runShopMutation(
                                        { ShopApi.createCategory(serverBaseUrl, request, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Категория создана.", loadShopCatalog
                                    )
                                } else {
                                    runShopMutation(
                                        { ShopApi.updateCategory(serverBaseUrl, categoryId, request, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Категория обновлена.", loadShopCatalog
                                    )
                                }
                            },
                            onDelete = { category ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для удаления категорий требуется роль ADMIN."
                                } else {
                                    runShopMutation(
                                        { ShopApi.deleteCategory(serverBaseUrl, category.id, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Категория удалена.", loadShopCatalog
                                    )
                                }
                            }
                        )

                        AuthDestination.ADMIN_SHOP_PROMOCODES -> AdminShopPromocodesScreen(
                            promocodes = shopPromocodes.toList(),
                            shopItems = shopProducts.toList(),
                            isLoading = shopPromocodesLoading || shopSaving,
                            message = shopMessage,
                            onBack = { mainReturnToShop = true; destination = AuthDestination.MAIN_APP },
                            onRefresh = loadShopPromocodes,
                            onCreate = { request ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для создания промокодов требуется роль ADMIN."
                                } else {
                                    runShopMutation(
                                        { ShopApi.createPromocode(serverBaseUrl, request, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Промокод создан.", loadShopPromocodes
                                    )
                                }
                            },
                            onRevoke = { promo ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для отзыва промокодов требуется роль ADMIN."
                                } else {
                                    runShopMutation(
                                        { ShopApi.revokePromocode(serverBaseUrl, promo.id, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Промокод отозван.", loadShopPromocodes
                                    )
                                }
                            },
                            onRestore = { promo ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    shopMessage = "Для восстановления промокодов требуется роль ADMIN."
                                } else {
                                    runShopMutation(
                                        { ShopApi.restorePromocode(serverBaseUrl, promo.id, TokenStore.getAccessToken(context) ?: jwt, TokenStore.getRefreshToken(context) ?: refresh) },
                                        "Промокод восстановлен.", loadShopPromocodes
                                    )
                                }
                            }
                        )

                        AuthDestination.PARTNERS -> PartnersListScreen(
                            partners = partnerCatalog.toList(),
                            isLoading = partnerLoading,
                            message = partnerMessage,
                            isAdmin = jwtHasAdminRole(TokenStore.getAccessToken(context)),
                            onBack = { destination = AuthDestination.MAIN_APP },
                            onRefresh = loadPartners,
                            onOpen = { id ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank()) {
                                    partnerMessage = "Сессия не найдена. Войди в аккаунт повторно."
                                } else {
                                    coroutineScope.launch {
                                        when (val result = withContext(Dispatchers.IO) {
                                            AuthApi.getPartnerById(serverBaseUrl, jwt, refresh, id)
                                        }) {
                                            is PartnerDetailsApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                }
                                                selectedPartner = result.partner
                                                partnerMessage = null
                                                destination = AuthDestination.PARTNER_DETAILS
                                            }
                                            is PartnerDetailsApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                }
                                                partnerMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                    }
                                }
                            },
                            onAdd = {
                                if (jwtHasAdminRole(TokenStore.getAccessToken(context))) {
                                    selectedPartner = null
                                    partnerMessage = null
                                    destination = AuthDestination.PARTNER_EDITOR
                                } else partnerMessage = "Для создания партнёров требуется роль ADMIN."
                            },
                            onEdit = { partner ->
                                if (jwtHasAdminRole(TokenStore.getAccessToken(context))) {
                                    selectedPartner = partner
                                    partnerMessage = null
                                    destination = AuthDestination.PARTNER_EDITOR
                                } else partnerMessage = "Для изменения партнёров требуется роль ADMIN."
                            },
                            onDelete = { partner ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                when {
                                    shopProducts.any { it.partnerId == partner.id } -> {
                                        partnerMessage = "Нельзя удалить партнёра: к нему привязаны товары. Сначала переназначьте или удалите эти товары."
                                    }
                                    jwt.isNullOrBlank() || !jwtHasAdminRole(jwt) -> {
                                        partnerMessage = "Для удаления партнёров требуется роль ADMIN."
                                    }
                                    else -> {
                                        coroutineScope.launch {
                                            when (val result = withContext(Dispatchers.IO) {
                                                AuthApi.deletePartner(serverBaseUrl, jwt, refresh, partner.id)
                                            }) {
                                                is PartnerMutationApiResult.Success -> {
                                                    if (!result.renewedAccessToken.isNullOrBlank()) {
                                                        TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                    }
                                                    partnerCatalog.removeAll { it.id == partner.id }
                                                    partnerMessage = null
                                                }
                                                is PartnerMutationApiResult.Failure -> {
                                                    if (!result.renewedAccessToken.isNullOrBlank()) {
                                                        TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                    }
                                                    partnerMessage = result.message
                                                    if (result.httpStatus == 401) requireFreshLogin(result.message)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        )

                        AuthDestination.PARTNER_DETAILS -> {
                            val partner = selectedPartner
                            if (partner == null) {
                                destination = AuthDestination.PARTNERS
                            } else {
                                PartnerDetailsScreen(
                                    partner = partner,
                                    isAdmin = jwtHasAdminRole(TokenStore.getAccessToken(context)),
                                    onBack = { destination = AuthDestination.PARTNERS },
                                    onEdit = {
                                        selectedPartner = partner
                                        partnerMessage = null
                                        destination = AuthDestination.PARTNER_EDITOR
                                    }
                                )
                            }
                        }

                        AuthDestination.PARTNER_EDITOR -> PartnerEditorScreen(
                            initial = selectedPartner,
                            saving = partnerSaving,
                            errorMessage = partnerMessage,
                            onCancel = {
                                partnerMessage = null
                                destination = AuthDestination.PARTNERS
                            },
                            onSave = { partnerRequest ->
                                val jwt = TokenStore.getAccessToken(context)
                                val refresh = TokenStore.getRefreshToken(context)
                                if (jwt.isNullOrBlank() || !jwtHasAdminRole(jwt)) {
                                    partnerMessage = "Для управления партнёрами требуется роль ADMIN."
                                } else if (!partnerSaving) {
                                    partnerSaving = true
                                    partnerMessage = null
                                    coroutineScope.launch {
                                        val editing = selectedPartner
                                        val result = withContext(Dispatchers.IO) {
                                            if (editing == null) {
                                                AuthApi.createPartner(serverBaseUrl, jwt, refresh, partnerRequest)
                                            } else {
                                                AuthApi.updatePartner(serverBaseUrl, jwt, refresh, editing.id, partnerRequest)
                                            }
                                        }
                                        partnerSaving = false
                                        when (result) {
                                            is PartnerMutationApiResult.Success -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                }
                                                selectedPartner = null
                                                destination = AuthDestination.PARTNERS
                                                partnerMessage = null
                                                loadPartners()
                                            }
                                            is PartnerMutationApiResult.Failure -> {
                                                if (!result.renewedAccessToken.isNullOrBlank()) {
                                                    TokenStore.saveTokens(context, result.renewedAccessToken, result.renewedRefreshToken ?: refresh)
                                                }
                                                partnerMessage = result.message
                                                if (result.httpStatus == 401) requireFreshLogin(result.message)
                                            }
                                        }
                                    }
                                }
                            }
                        )

                        AuthDestination.SERVER_HELLO -> ServerHelloScreen(
                            baseUrl = serverBaseUrl,
                            onBackToAuth = { destination = AuthDestination.AUTH_WELCOME }
                        )
                }

                notice?.let { message ->
                    AlertDialog(
                        onDismissRequest = { notice = null },
                        title = { DarkText("Спортакус", color = sportakusTextColor()) },
                        text = { DarkText(message, color = sportakusTextColor()) },
                        confirmButton = {
                            TextButton(onClick = { notice = null }) { DarkText("Понятно", color = sportakusTextColor()) }
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = sportakusTextColor(),
                        textContentColor = sportakusTextColor()
                    )
                }
                }
            }
        }
    }
}

private fun accountPreferenceSuffix(identity: String): String {
    val normalized = identity.trim().lowercase().ifBlank { "guest" }
    return Base64.encodeToString(
        normalized.toByteArray(Charsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )
}

private fun questionnaireCompletedPreferenceKey(identity: String): String =
    "questionnaire_completed_${accountPreferenceSuffix(identity)}"

/** True only between successful registration and successful/previous survey completion. */
private fun questionnairePendingPreferenceKey(identity: String): String =
    "questionnaire_pending_${accountPreferenceSuffix(identity)}"

private fun accountAliasPreferenceKey(identifier: String): String =
    "account_identity_alias_${accountPreferenceSuffix(identifier)}"

/** Local-only full name, scoped to the authenticated account. */
/** Prefer a stable server identity claim; fall back to the login/email entered by the user. */
private fun jwtAccountIdentity(token: String?, fallback: String): String {
    if (!token.isNullOrBlank()) {
        try {
            val parts = token.split('.')
            if (parts.size >= 2) {
                val payloadBytes = Base64.decode(
                    parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
                )
                val payload = JSONObject(String(payloadBytes, Charsets.UTF_8))
                val allKeys = mutableListOf<String>()
                val iterator = payload.keys()
                while (iterator.hasNext()) allKeys += iterator.next()
                val preferred = listOf("email", "sub", "nameidentifier", "preferred_username", "unique_name")
                for (claim in preferred) {
                    val key = allKeys.firstOrNull {
                        it.equals(claim, ignoreCase = true) || it.endsWith("/$claim", ignoreCase = true)
                    } ?: if (claim == "nameidentifier") allKeys.firstOrNull {
                        it.contains("nameidentifier", ignoreCase = true)
                    } else null
                    if (key != null) {
                        val value = payload.optString(key).trim()
                        if (value.isNotBlank() && !value.equals("null", ignoreCase = true)) {
                            return value.lowercase()
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Invalid or opaque token: use the user-entered identifier below.
        }
    }
    return fallback.trim().lowercase().ifBlank { "guest" }
}

private fun encodeWorkoutExercises(exercises: List<WorkoutExercise>): String {
    val json = JSONArray()
    exercises.forEach { exercise ->
        json.put(
            JSONObject()
                .put("id", exercise.id)
                .put("title", exercise.title)
                .put("shortDescription", exercise.shortDescription)
                .put("description", exercise.description)
                .put("durationMinutes", exercise.durationMinutes)
                .put("distance", exercise.distance)
                .put("calories", exercise.calories)
                .put("coins", exercise.coins)
                .put("contraindications", exercise.contraindications)
                .put("tips", exercise.tips)
                .put("steps", exercise.steps)
                .put("published", exercise.published)
                .put("intensity", exercise.intensity)
                .put("category", exercise.category)
                .put("tags", JSONArray().apply { exercise.tags.forEach { put(it) } })
                .put("coverImage", exercise.coverImage)
        )
    }
    return json.toString()
}

private fun decodeWorkoutExercises(raw: String): List<WorkoutExercise>? = try {
    val json = JSONArray(raw)
    buildList {
        for (index in 0 until json.length()) {
            val item = json.optJSONObject(index) ?: continue
            add(
                WorkoutExercise(
                    id = item.optString("id").ifBlank { "local-$index" },
                    title = item.optString("title"),
                    shortDescription = item.optString("shortDescription"),
                    description = item.optString("description"),
                    durationMinutes = item.optInt("durationMinutes", 0),
                    distance = item.optString("distance", "—"),
                    calories = item.optInt("calories", 0),
                    coins = item.optInt("coins", 0),
                    contraindications = item.optString("contraindications"),
                    tips = item.optString("tips"),
                    steps = item.optString("steps"),
                    published = item.optBoolean("published", false),
                    intensity = item.optString("intensity", ""),
                    category = item.optString("category", "Другое"),
                    tags = item.optJSONArray("tags")?.let { tagArray ->
                        buildList { for (tagIndex in 0 until tagArray.length()) tagArray.optString(tagIndex).takeIf { it.isNotBlank() }?.let(::add) }
                    }.orEmpty(),
                    coverImage = item.optString("coverImage", "")
                )
            )
        }
    }
} catch (_: Exception) {
    null
}

private fun mapRegistrationFieldErrors(errors: Map<String, List<String>>): Map<String, String> =
    errors.entries.associate { (key, messages) ->
        val normalizedKey = when (key.lowercase()) {
            "username", "login" -> "login"
            "email", "mail" -> "email"
            "password" -> "password"
            "phone", "phonenumber", "phone_number" -> "phone"
            "code", "emailcode", "email_code", "confirmcode", "confirmationcode", "verificationcode" -> "code"
            else -> key.lowercase()
        }
        normalizedKey to messages.joinToString("\n")
    }

private fun normalizeBaseUrl(raw: String): String? {
    val value = raw.trim().trimEnd('/')
    if (!value.startsWith("http://", ignoreCase = true) && !value.startsWith("https://", ignoreCase = true)) return null
    val uri = android.net.Uri.parse(value)
    if (uri.host.isNullOrBlank()) return null
    if (uri.encodedPath.orEmpty().isNotEmpty() && uri.encodedPath != "/") return null
    return value
}

/** Client-side checks mirror the login/password rules provided by the backend. */
private const val PASSWORD_SPECIAL_CHARACTERS = "!\"#\$%&'()*+,-./:;<=>?@[]^{|}~"
private val PASSWORD_ALLOWED_CHARACTERS: Set<Char> = (
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789" + PASSWORD_SPECIAL_CHARACTERS
).toSet()

private fun loginIdentifierError(value: String): String? {
    val identifier = value.trim()
    if (identifier.isEmpty()) return "Введите логин, почту или телефон."
    if (identifier.contains('@')) return registrationEmailError(identifier)

    val phoneCandidate = identifier.any(Char::isDigit) &&
        identifier.all { it.isDigit() || it in "+ ()-" }
    if (phoneCandidate) {
        return if (isCompleteInternationalPhone(identifier)) null
        else "Введите корректный номер телефона с кодом страны."
    }
    return registrationUsernameError(identifier)
}

private fun registrationUsernameError(value: String): String? {
    if (value.isEmpty()) return "Логин обязателен"
    if (value.length > 50) return "Логин не должен превышать 50 символов"
    if (value.first() !in 'A'..'Z' && value.first() !in 'a'..'z' && value.first() != '_') {
        return "Логин должен начинаться с латинской буквы или символа _"
    }
    if (value.any { it !in 'A'..'Z' && it !in 'a'..'z' && it !in '0'..'9' && it != '_' }) {
        return "Логин может содержать только латинские буквы, цифры и символ _"
    }
    return null
}

private fun passwordPolicyError(value: String): String? {
    if (value.isEmpty()) return "Пароль обязателен"
    val issues = mutableListOf<String>()
    if (value.length < 8) issues += "не менее 8 символов"
    if (value.any { it !in PASSWORD_ALLOWED_CHARACTERS }) {
        issues += "только латинские буквы, цифры и разрешённые спецсимволы"
    }
    if (value.none { it in 'A'..'Z' }) issues += "хотя бы одну заглавную букву"
    if (value.none { it in 'a'..'z' }) issues += "хотя бы одну строчную букву"
    if (value.none { it in '0'..'9' }) issues += "хотя бы одну цифру"
    if (value.none { it in PASSWORD_SPECIAL_CHARACTERS }) issues += "хотя бы один специальный символ"
    return if (issues.isEmpty()) null else "Пароль должен содержать: ${issues.joinToString(", ")}."
}

private fun registrationEmailError(value: String): String? {
    if (value.isBlank()) return "Почта обязательна"
    val atIndex = value.lastIndexOf('@')
    val dotIndex = value.lastIndexOf('.')
    val valid = value.contains('@') && value.contains('.') && atIndex >= 0 && dotIndex >= 0 &&
        atIndex <= dotIndex && dotIndex - atIndex >= 2 && value.length - dotIndex >= 2
    return if (valid) null else "Почта должна быть вида example@example.ru"
}

private fun registrationPhoneError(value: String): String? {
    if (value.isBlank()) return null
    return if (isCompleteInternationalPhone(value)) null else "Введите корректный номер с международным кодом страны."
}

/** Role claims are read from the access-token payload only to tailor UI visibility.
 * The backend must still enforce every administrative operation and may return 403.
 */
private fun jwtRoleNames(token: String?): List<String> {
    if (token.isNullOrBlank()) return emptyList()
    return try {
        val parts = token.split('.')
        if (parts.size < 2) return emptyList()
        val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        val payload = JSONObject(String(payloadBytes, Charsets.UTF_8))
        val roles = linkedSetOf<String>()

        fun collect(value: Any?) {
            when (value) {
                is String -> value.split(',', ';').map { it.trim() }.filter { it.isNotBlank() }.forEach { roles.add(it) }
                is org.json.JSONArray -> for (index in 0 until value.length()) collect(value.opt(index))
                is JSONObject -> {
                    val keys = value.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        if (key.contains("role", ignoreCase = true) || key.equals("name", ignoreCase = true) || key.equals("value", ignoreCase = true)) {
                            collect(value.opt(key))
                        }
                    }
                }
                else -> Unit
            }
        }

        val keys = payload.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = payload.opt(key)
            if (key.contains("role", ignoreCase = true)) collect(value)
            if ((key.equals("isadmin", ignoreCase = true) || key.equals("is_admin", ignoreCase = true)) && value == true) {
                roles.add("ADMIN")
            }
        }
        roles.toList()
    } catch (_: Exception) {
        emptyList()
    }
}

private fun jwtRoleLabel(token: String?): String = jwtRoleNames(token).joinToString(", ")

private fun jwtHasAdminRole(token: String?): Boolean = jwtRoleNames(token).any { role ->
    role.trim().uppercase().removePrefix("ROLE_") in setOf("ADMIN", "ADMINISTRATOR")
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun accountScopedKey(prefix: String, accountKey: String): String =
    "${prefix}_${accountPreferenceSuffix(accountKey.ifBlank { "guest" })}"

private fun favoritesPreferenceKey(accountKey: String) = accountScopedKey("favorite_exercise_ids", accountKey)
private fun shopPurchaseIdempotencyPreferenceKey(accountKey: String, itemId: String): String =
    "shop_purchase_idempotency_${accountPreferenceSuffix(accountKey.ifBlank { "guest" })}_${itemId.replace(Regex("[^A-Za-z0-9_-]"), "_")}"

private fun finishTaskIdempotencyPreferenceKey(accountKey: String, taskId: String): String =
    "task_finish_idempotency_${accountPreferenceSuffix(accountKey.ifBlank { "guest" })}_${taskId.replace(Regex("[^A-Za-z0-9_-]"), "_")}"
private fun coinHistoryPreferenceKey(accountKey: String) = accountScopedKey("coin_balance_history", accountKey)
private fun workoutStreakPreferenceKey(accountKey: String) = accountScopedKey("workout_streak_days", accountKey)
private fun lastWorkoutDatePreferenceKey(accountKey: String) = accountScopedKey("last_workout_date", accountKey)

private fun encodeFavoriteIds(ids: Set<String>): String = JSONArray().apply { ids.sorted().forEach { put(it) } }.toString()

private fun readFavoriteExerciseIds(preferences: android.content.SharedPreferences, accountKey: String): Set<String> = try {
    val array = JSONArray(preferences.getString(favoritesPreferenceKey(accountKey), "[]") ?: "[]")
    buildSet { for (index in 0 until array.length()) array.optString(index).takeIf { it.isNotBlank() }?.let(::add) }
} catch (_: Exception) { emptySet() }

private fun readCoinBalanceHistory(preferences: android.content.SharedPreferences, accountKey: String): List<Int> = try {
    val array = JSONArray(preferences.getString(coinHistoryPreferenceKey(accountKey), "[]") ?: "[]")
    buildList { for (index in 0 until array.length()) add(array.optJSONObject(index)?.optInt("balance", 0)?.coerceAtLeast(0) ?: 0) }
} catch (_: Exception) { emptyList() }

private fun saveCoinBalanceSnapshot(
    preferences: android.content.SharedPreferences,
    accountKey: String,
    balance: Int
): List<Int> {
    val key = coinHistoryPreferenceKey(accountKey)
    val records = try {
        val array = JSONArray(preferences.getString(key, "[]") ?: "[]")
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val storedTimestamp = item.optLong("timestamp", 0L)
                val legacyDate = item.optString("date")
                val timestamp = when {
                    storedTimestamp > 0L -> storedTimestamp
                    legacyDate.isNotBlank() -> runCatching {
                        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(legacyDate)?.time
                    }.getOrNull() ?: (index.toLong() + 1L)
                    else -> index.toLong() + 1L
                }
                add(timestamp to item.optInt("balance", 0).coerceAtLeast(0))
            }
        }.sortedBy { it.first }.toMutableList()
    } catch (_: Exception) { mutableListOf() }

    val currentBalance = balance.coerceAtLeast(0)
    // Record a point only when the server-reported net balance actually changes.
    // This captures both earnings and purchases; repeated profile refreshes do not add noise.
    if (records.lastOrNull()?.second != currentBalance) {
        records += System.currentTimeMillis() to currentBalance
    }

    val recent = records.takeLast(30)
    val array = JSONArray().apply {
        recent.forEach { (timestamp, value) ->
            put(JSONObject().put("timestamp", timestamp).put("balance", value))
        }
    }
    preferences.edit().putString(key, array.toString()).apply()
    return recent.map { it.second }
}

private fun readWorkoutStreak(preferences: android.content.SharedPreferences, accountKey: String): Int {
    val lastDate = preferences.getString(lastWorkoutDatePreferenceKey(accountKey), null)
        ?: return 0
    val today = Calendar.getInstance()
    val todayString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(today.time)
    val yesterdayString = (today.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, -1)
    }.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it.time) }
    return if (lastDate == todayString || lastDate == yesterdayString) {
        preferences.getInt(workoutStreakPreferenceKey(accountKey), 0).coerceAtLeast(0)
    } else {
        0
    }
}

private fun recordCompletedWorkout(preferences: android.content.SharedPreferences, accountKey: String): Int {
    val today = Calendar.getInstance()
    val todayString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(today.time)
    val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterdayString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(yesterday.time)
    val lastDate = preferences.getString(lastWorkoutDatePreferenceKey(accountKey), null)
    val previousStreak = readWorkoutStreak(preferences, accountKey)
    val nextStreak = when (lastDate) {
        todayString -> previousStreak.coerceAtLeast(1)
        yesterdayString -> previousStreak + 1
        else -> 1
    }
    preferences.edit()
        .putInt(workoutStreakPreferenceKey(accountKey), nextStreak)
        .putString(lastWorkoutDatePreferenceKey(accountKey), todayString)
        .apply()
    return nextStreak
}

