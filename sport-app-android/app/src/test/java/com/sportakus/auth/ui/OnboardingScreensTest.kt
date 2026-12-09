package com.sportakus.auth.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.sportakus.auth.data.api.WorkoutTag
import com.sportakus.auth.ui.theme.SportakusTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * UI-тесты онбординг-экранов.
 *
 * После фичи тегов (PR #29) опросник переработан: вместо QuestionnaireOptionsScreen
 * и BirthDateScreen появились SurveyGoalScreen (готовые чипы цели или свой текст)
 * и SurveyTagsScreen (рекомендуемые/исключаемые теги), а BodyMetricsScreen стал
 * парой текстовых полей с валидацией диапазонов. Тесты обновлены под этот API.
 *
 * Кнопки в нижней части экрана нажимаются семантическим действием
 * (performSemanticsAction(SemanticsActions.OnClick)): окно Robolectric
 * по умолчанию маленькое, и узлы ниже вьюпорта не получают синтезированное
 * касание из performClick().
 *
 * Требуемые зависимости — см. FOR_LEAD_DEVELOPER.md.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    // ------------------------------------------------------------------
    // SafetyNoteScreen
    // ------------------------------------------------------------------

    @Test
    fun safetyNoteScreenShowsMemoAndAcknowledges() {
        var acknowledged = false

        composeRule.setContent {
            SportakusTheme {
                SafetyNoteScreen(
                    darkTheme = false,
                    onAcknowledge = { acknowledged = true }
                )
            }
        }

        composeRule.onNodeWithText("Памятка").assertExists()
        composeRule.onNodeWithText("Запомнил").performClick()
        composeRule.runOnIdle { assertTrue(acknowledged) }
    }

    // ------------------------------------------------------------------
    // IntroScreen
    // ------------------------------------------------------------------

    @Test
    fun introScreenButtonsTriggerCallbacks() {
        var started = false
        var skipped = false

        composeRule.setContent {
            SportakusTheme {
                IntroScreen(
                    onStart = { started = true },
                    onSkip = { skipped = true }
                )
            }
        }

        composeRule.onNodeWithText("Мы помогаем отслеживать физическую активность и выполнять игровые задания.").assertExists()
        composeRule.onNodeWithText("Пропустить").performClick()
        composeRule.onNodeWithText("Начнем").performClick()
        composeRule.runOnIdle {
            assertTrue("Кнопка «Пропустить» должна вызывать onSkip", skipped)
            assertTrue("Кнопка «Начнем» должна вызывать onStart", started)
        }
    }

    // ------------------------------------------------------------------
    // SurveyGoalScreen
    // ------------------------------------------------------------------

    @Test
    fun surveyGoalScreenSelectionAndCustomInputInvokeCallback() {
        var goal by mutableStateOf("")
        var nextClicked = false
        var skipClicked = false

        composeRule.setContent {
            SportakusTheme {
                SurveyGoalScreen(
                    goal = goal,
                    onGoalChange = { goal = it },
                    onBack = {},
                    onNext = { nextClicked = true },
                    onSkip = { skipClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Какую цель вы хотите поставить перед собой?").assertExists()

        // Клик по чипу подставляет готовую формулировку цели.
        composeRule.onNodeWithText("Стать сильнее").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertEquals("Стать сильнее", goal) }

        // Пока цель совпадает с чипом, поле своей цели пустое; ввод идёт с нуля.
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("Подготовиться к забегу")
        composeRule.runOnIdle { assertEquals("Подготовиться к забегу", goal) }

        composeRule.onNodeWithText("Следующее").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Пропустить").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle {
            assertTrue("Кнопка «Следующее» должна вызывать onNext", nextClicked)
            assertTrue("Кнопка «Пропустить» должна вызывать onSkip", skipClicked)
        }
    }

    // ------------------------------------------------------------------
    // SurveyTagsScreen
    // ------------------------------------------------------------------

    @Test
    fun surveyTagsScreenTogglesSelectionsAndSubmits() {
        val recommendedToggles = mutableListOf<Int>()
        val excludedToggles = mutableListOf<Int>()
        var nextClicked = false
        var skipClicked = false

        composeRule.setContent {
            SportakusTheme {
                SurveyTagsScreen(
                    tags = listOf(
                        WorkoutTag(id = 1, name = "Кардио"),
                        WorkoutTag(id = 2, name = "Силовые"),
                        WorkoutTag(id = 3, name = "Растяжка")
                    ),
                    recommendedTagIds = setOf(2),
                    excludedTagIds = emptySet(),
                    isLoading = false,
                    errorMessage = null,
                    onBack = {},
                    onRetry = {},
                    onToggleRecommended = { recommendedToggles.add(it) },
                    onToggleExcluded = { excludedToggles.add(it) },
                    onNext = { nextClicked = true },
                    onSkip = { skipClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Настройте рекомендации").assertExists()
        composeRule.onNodeWithText("Хочу видеть чаще").assertExists()
        composeRule.onNodeWithText("Хочу видеть реже").assertExists()

        // Каждый тег отрисован дважды: [0] — тайл в блоке «чаще», [1] — в блоке «реже».
        val cardioTiles = composeRule.onAllNodesWithText("Кардио")
        cardioTiles[0].performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertEquals(listOf(1), recommendedToggles) }

        cardioTiles[1].performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertEquals(listOf(1), excludedToggles) }

        composeRule.onNodeWithText("Завершить").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Пропустить").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle {
            assertTrue("Кнопка «Завершить» должна вызывать onNext", nextClicked)
            assertTrue("Кнопка «Пропустить» должна вызывать onSkip", skipClicked)
        }
    }

    @Test
    fun surveyTagsScreenShowsErrorAndRetryWhenTagsMissing() {
        var retryClicked = false

        composeRule.setContent {
            SportakusTheme {
                SurveyTagsScreen(
                    tags = emptyList(),
                    recommendedTagIds = emptySet(),
                    excludedTagIds = emptySet(),
                    isLoading = false,
                    errorMessage = "Сервер недоступен",
                    onBack = {},
                    onRetry = { retryClicked = true },
                    onToggleRecommended = {},
                    onToggleExcluded = {},
                    onNext = {},
                    onSkip = {}
                )
            }
        }

        composeRule.onNodeWithText("Сервер недоступен").assertExists()
        composeRule.onNodeWithText("Повторить").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertTrue(retryClicked) }
    }

    // ------------------------------------------------------------------
    // BodyMetricsScreen
    // ------------------------------------------------------------------

    @Test
    fun bodyMetricsScreenShowsLabelsAndDisabledNextWhenBlank() {
        composeRule.setContent {
            SportakusTheme {
                BodyMetricsScreen(
                    height = "",
                    onHeightChange = {},
                    weight = "",
                    onWeightChange = {},
                    onBack = {},
                    onNext = {}
                )
            }
        }

        composeRule.onNodeWithText("Укажите рост и вес").assertExists()
        composeRule.onNodeWithText("Рост, см *").assertExists()
        composeRule.onNodeWithText("Вес, кг *").assertExists()
        composeRule.onNodeWithText("Например, 185").assertExists()
        composeRule.onNodeWithText("Например, 85").assertExists()
        composeRule.onNodeWithText("Поля обязательны по требованиям сервера.").assertExists()

        // Без заполненных полей кнопка «Следующее» неактивна.
        composeRule.onNodeWithText("Следующее").assertExists().assertIsNotEnabled()
    }

    @Test
    fun bodyMetricsScreenTypingFeedsStateAndEnablesNext() {
        var height by mutableStateOf("")
        var weight by mutableStateOf("")
        var nextClicked = false

        composeRule.setContent {
            SportakusTheme {
                BodyMetricsScreen(
                    height = height,
                    onHeightChange = { height = it },
                    weight = weight,
                    onWeightChange = { weight = it },
                    onBack = {},
                    onNext = { nextClicked = true }
                )
            }
        }

        // Поля идут в порядке отрисовки: [0] — рост, [1] — вес.
        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("185")
        fields[1].performTextInput("85")

        composeRule.runOnIdle {
            assertEquals("Ввод роста должен попадать в onHeightChange", "185", height)
            assertEquals("Ввод веса должен попадать в onWeightChange", "85", weight)
        }

        composeRule.onNodeWithText("Следующее").assertIsEnabled()
        composeRule.onNodeWithText("Следующее").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertTrue(nextClicked) }
    }

    @Test
    fun bodyMetricsScreenShowsRangeValidationForInvalidValues() {
        composeRule.setContent {
            SportakusTheme {
                BodyMetricsScreen(
                    height = "999",
                    onHeightChange = {},
                    weight = "85",
                    onWeightChange = {},
                    onBack = {},
                    onNext = {}
                )
            }
        }

        composeRule.onNodeWithText("Введите целое число от 0 до 300.").assertExists()
        // Рост вне диапазона: продолжение недоступно, пока значение не исправлено.
        composeRule.onNodeWithText("Следующее").assertExists().assertIsNotEnabled()
    }

    // ------------------------------------------------------------------
    // DemoGuestHome
    // ------------------------------------------------------------------

    @Test
    fun demoGuestHomeShowsTasksAndReturnsToAuth() {
        var backToAuth = false

        composeRule.setContent {
            SportakusTheme {
                DemoGuestHome(onBackToAuth = { backToAuth = true })
            }
        }

        composeRule.onNodeWithText("Твой спорт — твоя игра.").assertExists()
        composeRule.onNodeWithText("Задания на сегодня").assertExists()
        composeRule.onNodeWithText("Бег").assertExists()
        composeRule.onNodeWithText("Планка").assertExists()
        composeRule.onNodeWithText("Прогулка").assertExists()

        // Клик по семантическому действию: кнопка ниже вьюпорта Robolectric-окна.
        composeRule.onNodeWithText("Вернуться к авторизации").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertTrue(backToAuth) }
    }
}
