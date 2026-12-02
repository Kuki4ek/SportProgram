package com.sportakus.auth.ui

import com.sportakus.auth.ui.theme.sportakusTextColor
import com.sportakus.auth.ui.theme.sportakusSecondaryTextColor
import com.sportakus.auth.ui.theme.sportakusSelectedOptionBackground
import com.sportakus.auth.ui.theme.sportakusSelectedOptionTextColor
import com.sportakus.auth.ui.theme.sportakusInputTextColor
import com.sportakus.auth.ui.theme.sportakusInputBackground

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sportakus.auth.R
import com.sportakus.auth.ui.theme.SportakusActionGreen
import com.sportakus.auth.data.api.WorkoutTag
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs


private val SportakusBrand = Color(0xFF507A12)

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SportakusActionGreen)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Replace res/drawable-nodpi/spk_logo.png with the designer's logo.
            // The Kotlin reference (R.drawable.spk_logo) can stay unchanged.
            Image(
                painter = painterResource(id = R.drawable.spk_logo),
                contentDescription = "Логотип СПК",
                modifier = Modifier.size(96.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(14.dp))
            DarkText("Добро пожаловать в", color = MaterialTheme.colorScheme.onPrimary, fontSize = 17.sp)
            DarkText("Спортакус", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        }
    }
}

@Composable
fun SafetyNoteScreen(darkTheme: Boolean, onAcknowledge: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(60.dp))
        DarkText("Памятка", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = sportakusTextColor())
        Spacer(Modifier.height(28.dp))
        SafetyParagraph("Приложение не является медицинским обследованием и не определяет, безопасны ли физические нагрузки при конкретных заболеваниях.")
        Spacer(Modifier.height(24.dp))
        SafetyParagraph("Если медицинский специалист назначил вам ограничения, необходимо следовать его рекомендациям.")
        Spacer(Modifier.height(24.dp))
        SafetyParagraph("Не выполняйте задания через боль, выраженную усталость или ухудшение самочувствия. Вы можете остановить задание в любой момент без штрафа.")
        Spacer(Modifier.weight(1f))
        PrimaryGreenButton("Запомнил", onClick = onAcknowledge)
    }
}

@Composable
private fun SafetyParagraph(text: String) {
    DarkText(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        color = sportakusTextColor(),
        textAlign = TextAlign.Center,
        fontSize = 16.sp,
        lineHeight = 23.sp
    )
}

@Composable
fun IntroScreen(onStart: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1.1f).height(44.dp).clickable(onClick = onSkip),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DarkText("Пропустить", color = MaterialTheme.colorScheme.primary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            IntroProgressBars(active = 1, modifier = Modifier.weight(1.45f))
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(Modifier.height(24.dp))
            IntroTaskCard(
                title = "Бег",
                description = "Маленькое описание",
                reward = "+ 10 ✦",
                height = 96.dp,
                horizontalInset = 24.dp
            )
            Spacer(Modifier.height(10.dp))
            IntroTaskCard(
                title = "Планка",
                description = "Маленькое описание",
                reward = "+33 ✦",
                height = 148.dp,
                horizontalInset = 0.dp
            )
            Spacer(Modifier.height(10.dp))
            IntroTaskCard(
                title = "Планка",
                description = "Маленькое описание",
                reward = "+33 ✦",
                height = 96.dp,
                horizontalInset = 24.dp
            )
            Spacer(Modifier.height(24.dp))
            DarkText(
                text = "Твой спорт — твоя\nигра.",
                fontSize = 29.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                color = sportakusTextColor(),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            DarkText(
                text = "Мы помогаем отслеживать физическую активность и выполнять игровые задания.",
                fontSize = 16.sp,
                lineHeight = 23.sp,
                textAlign = TextAlign.Center,
                color = sportakusTextColor(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }
        PrimaryGreenButton("Начнем", onClick = onStart)
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun IntroProgressBars(active: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(5) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(if (index == active - 1) SportakusBrand else MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
private fun IntroTaskCard(
    title: String,
    description: String,
    reward: String,
    height: androidx.compose.ui.unit.Dp,
    horizontalInset: androidx.compose.ui.unit.Dp
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalInset),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 5.dp,
        tonalElevation = 1.dp
    ) {
        Box(Modifier.fillMaxWidth().height(height).padding(horizontal = 20.dp, vertical = 15.dp)) {
            Column(Modifier.align(Alignment.BottomStart).padding(end = 108.dp)) {
                DarkText(title, color = sportakusTextColor(), fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                DarkText(description, color = sportakusTextColor(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Box(
                Modifier.align(Alignment.BottomEnd).clip(RoundedCornerShape(100.dp)).background(SportakusBrand)
                    .padding(horizontal = 15.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                DarkText(reward, color = MaterialTheme.colorScheme.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyMetricsScreen(
    height: String,
    onHeightChange: (String) -> Unit,
    weight: String,
    onWeightChange: (String) -> Unit,
    progress: Int = 1,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val parsedHeight = height.toIntOrNull()
    val parsedWeight = weight.toIntOrNull()
    val heightValid = parsedHeight != null && parsedHeight in 0..300
    val weightValid = parsedWeight != null && parsedWeight in 0..700
    val canContinue = heightValid && weightValid

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        QuestionnaireHeader(progress = progress, onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.Top
        ) {
            DarkText(
                "Укажите рост и вес",
                color = sportakusTextColor(), fontSize = 23.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            DarkText(
                "Эти данные нужны для настройки тренировок и расчёта показателей. Заполните оба поля.",
                color = sportakusSecondaryTextColor(), fontSize = 15.sp, lineHeight = 22.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(28.dp))
            DarkText("Рост, см *", color = sportakusTextColor(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(7.dp))
            SportInputField(
                value = height,
                onValueChange = { onHeightChange(it.filter(Char::isDigit).take(3)) },
                placeholder = "Например, 185",
                keyboardType = KeyboardType.Number
            )
            if (height.isNotBlank() && !heightValid) {
                Spacer(Modifier.height(4.dp))
                DarkText("Введите целое число от 0 до 300.", color = Color(0xFFD84C4C), fontSize = 12.sp)
            }
            Spacer(Modifier.height(17.dp))
            DarkText("Вес, кг *", color = sportakusTextColor(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(7.dp))
            SportInputField(
                value = weight,
                onValueChange = { onWeightChange(it.filter(Char::isDigit).take(3)) },
                placeholder = "Например, 85",
                keyboardType = KeyboardType.Number
            )
            if (weight.isNotBlank() && !weightValid) {
                Spacer(Modifier.height(4.dp))
                DarkText("Введите целое число от 0 до 700.", color = Color(0xFFD84C4C), fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            DarkText("Поля обязательны по требованиям сервера.", color = sportakusSecondaryTextColor(), fontSize = 12.sp)
        }
        Button(
            onClick = onNext,
            enabled = canContinue,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SportakusActionGreen,
                contentColor = Color.White,
                disabledContainerColor = SportakusActionGreen.copy(alpha = .38f),
                disabledContentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            DarkText("Следующее", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SurveyGoalScreen(
    goal: String,
    onGoalChange: (String) -> Unit,
    progress: Int = 2,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val suggestions = listOf(
        "Больше двигаться",
        "Поддержать себя в форме",
        "Сформировать регулярную привычку",
        "Улучшить выносливость",
        "Стать сильнее",
        "Получать СпортКоины"
    )
    QuestionnaireShell(progress = progress, onBack = onBack, onNext = onNext, onSkip = onSkip) {
        DarkText(
            "Какую цель вы хотите поставить перед собой?",
            color = sportakusTextColor(), fontSize = 22.sp, lineHeight = 29.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DarkText(
            "Выберите один вариант или напишите свой. Поле можно оставить пустым.",
            color = sportakusSecondaryTextColor(), fontSize = 14.sp, lineHeight = 21.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { suggestion ->
                val active = goal == suggestion
                Box(
                    Modifier.clip(RoundedCornerShape(11.dp))
                        .background(if (active) sportakusSelectedOptionBackground() else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, if (active) SportakusBrand else MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
                        .clickable { onGoalChange(suggestion) }
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    DarkText(
                        suggestion,
                        color = if (active) sportakusSelectedOptionTextColor() else sportakusTextColor(),
                        fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        DarkText("Или своя цель", color = sportakusTextColor(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        SportInputField(
            value = goal.takeUnless { it in suggestions }.orEmpty(),
            onValueChange = onGoalChange,
            placeholder = "Например, подготовиться к забегу"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SurveyTagsScreen(
    tags: List<WorkoutTag>,
    recommendedTagIds: Set<Int>,
    excludedTagIds: Set<Int>,
    isLoading: Boolean,
    errorMessage: String?,
    progress: Int = 3,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleRecommended: (Int) -> Unit,
    onToggleExcluded: (Int) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    isSubmitting: Boolean = false
) {
    QuestionnaireShell(
        progress = progress,
        onBack = onBack,
        onNext = onNext,
        onSkip = onSkip,
        nextEnabled = !isSubmitting,
        skipEnabled = !isSubmitting,
        nextLabel = if (isSubmitting) "Сохраняем…" else "Завершить"
    ) {
        DarkText(
            "Настройте рекомендации",
            color = sportakusTextColor(), fontSize = 22.sp, lineHeight = 29.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DarkText(
            "Отметьте темы, которые хотите видеть чаще или реже. Это необязательный шаг.",
            color = sportakusSecondaryTextColor(), fontSize = 14.sp, lineHeight = 21.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))

        if (isLoading) {
            Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = SportakusBrand)
            }
        } else if (errorMessage != null && tags.isEmpty()) {
            Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DarkText(errorMessage, color = sportakusTextColor(), fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onRetry) { DarkText("Повторить", color = SportakusBrand, fontWeight = FontWeight.SemiBold) }
                }
            }
        } else if (tags.isEmpty()) {
            DarkText("Сейчас сервер не предложил теги. Можно продолжить без выбора.", color = sportakusSecondaryTextColor(), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onRetry, modifier = Modifier.align(Alignment.CenterHorizontally)) { DarkText("Обновить список", color = SportakusBrand) }
        } else {
            DarkText("Хочу видеть чаще", color = sportakusTextColor(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            DarkText("Рекомендуемые теги", color = sportakusSecondaryTextColor(), fontSize = 12.sp)
            Spacer(Modifier.height(9.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { tag ->
                    val selected = tag.id in recommendedTagIds
                    SurveyTagTile(tag.name, selected) { onToggleRecommended(tag.id) }
                }
            }
            Spacer(Modifier.height(23.dp))
            DarkText("Хочу видеть реже", color = sportakusTextColor(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            DarkText("Исключаемые теги", color = sportakusSecondaryTextColor(), fontSize = 12.sp)
            Spacer(Modifier.height(9.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { tag ->
                    val selected = tag.id in excludedTagIds
                    SurveyTagTile(tag.name, selected) { onToggleExcluded(tag.id) }
                }
            }
            if (errorMessage != null) {
                Spacer(Modifier.height(9.dp))
                DarkText(errorMessage, color = Color(0xFFD84C4C), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SurveyTagTile(name: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) sportakusSelectedOptionBackground() else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (selected) SportakusBrand else MaterialTheme.colorScheme.outline)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            DarkText(name, color = if (selected) sportakusSelectedOptionTextColor() else sportakusTextColor(), fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            Spacer(Modifier.width(6.dp))
            DarkText(if (selected) "✓" else "+", color = if (selected) sportakusSelectedOptionTextColor() else SportakusBrand, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AuthWelcomeScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onRegisterEmail: () -> Unit,
    onLogin: () -> Unit,
    onGuest: () -> Unit,
    onProvider: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") serverBaseUrl: String,
    onServerSettings: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()
    ) {
        val logoSize = minOf(maxWidth - 48.dp, 350.dp).coerceAtLeast(180.dp)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(logoSize),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(logoSize * 0.075f, SportakusActionGreen)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.spk_logo),
                        contentDescription = "Логотип СПК",
                        modifier = Modifier.size(logoSize * 0.84f),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            DarkText("Спортакус", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = sportakusTextColor())
            Spacer(Modifier.height(5.dp))
            DarkText("Двигайся и зарабатывай", fontSize = 16.sp, color = sportakusTextColor())
            Spacer(Modifier.height(16.dp))
            WelcomeProviderButton("Регистрация через Google", onClick = { onProvider("Google") })
            Spacer(Modifier.height(8.dp))
            WelcomeProviderButton("Регистрация через Яндекс", onClick = { onProvider("Яндекс") })
            Spacer(Modifier.height(8.dp))
            WelcomeProviderButton("Регистрация через почту", onClick = onRegisterEmail)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onGuest,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SportakusActionGreen, contentColor = Color.White, disabledContentColor = Color.White),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                DarkText("Войти как Гость", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DarkText("Уже есть аккаунт?", color = sportakusTextColor(), fontSize = 14.sp)
                TextButton(onClick = onLogin) { DarkText("Войти", color = SportakusActionGreen, fontWeight = FontWeight.SemiBold) }
            }
            if (com.sportakus.auth.BuildConfig.DEBUG) {
                TextButton(
                    onClick = onServerSettings,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    DarkText("Адрес сервера", color = sportakusSecondaryTextColor(), fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun WelcomeProviderButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(58.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SportakusActionGreen,
            contentColor = Color.White,
            disabledContentColor = Color.White
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        DarkText(
            text = text,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ContactConfirmationScreen(
    method: String,
    onMethodChange: (String) -> Unit,
    contact: String,
    onContactChange: (String) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    title: String = "Подтверждение",
    description: String? = null,
    onBack: () -> Unit,
    onSendCode: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = sportakusTextColor()) }
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(15.dp))
        DarkText(title, modifier = Modifier.fillMaxWidth(), color = sportakusTextColor(), fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        DarkText(description ?: "Мы отправим на указанную почту или телефон код подтверждения.", modifier = Modifier.fillMaxWidth(), color = sportakusTextColor(), fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(30.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp)) {
            listOf("Почта", "Телефон").forEach { option ->
                val active = option == method
                Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).clickable { onMethodChange(option) }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    DarkText(option, color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else sportakusTextColor(), fontSize = 14.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        SportInputField(
            value = contact,
            onValueChange = onContactChange,
            placeholder = if (method == "Почта") "Почта" else "Номер телефона",
            keyboardType = if (method == "Почта") KeyboardType.Email else KeyboardType.Phone,
            leading = if (method == "Почта") Icons.Filled.MailOutline else Icons.Filled.PhoneAndroid
        )
        Spacer(Modifier.height(56.dp))
        PrimaryGreenButton("Отправить код", onClick = onSendCode)
    }
}

@Composable
fun CodeConfirmationScreen(
    title: String,
    description: String,
    code: String,
    onCodeChange: (String) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    resendResetKey: Int,
    onResend: () -> Unit,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
    isSubmitting: Boolean = false,
    isResending: Boolean = false
) {
    var secondsLeft by rememberSaveable(title) { mutableStateOf(40) }
    LaunchedEffect(title, resendResetKey) {
        secondsLeft = 40
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft -= 1
        }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = sportakusTextColor()) }
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(34.dp))
        DarkText(title, color = sportakusTextColor(), fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        DarkText(description, color = sportakusTextColor(), fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(34.dp))
        BasicTextField(
            value = code,
            onValueChange = { onCodeChange(it.filter(Char::isDigit).take(6)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            // The actual code is drawn in six visible boxes below; keep the input layer invisible.
            textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
            cursorBrush = SolidColor(Color.Transparent),
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(6) { index ->
                            Surface(
                                modifier = Modifier.weight(1f).height(58.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (index == code.length) SportakusBrand else MaterialTheme.colorScheme.outline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    DarkText(code.getOrNull(index)?.toString() ?: "", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = sportakusTextColor())
                                }
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(58.dp)) { innerTextField() }
                }
            }
        )
        Spacer(Modifier.height(18.dp))
        DarkText("Код истекает через 00:${secondsLeft.toString().padStart(2, '0')}", color = sportakusTextColor(), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            DarkText("Не пришёл код? ", color = sportakusTextColor(), fontSize = 13.sp)
            TextButton(onClick = onResend, enabled = secondsLeft == 0 && !isResending && !isSubmitting) {
                DarkText(
                    if (isResending) "Отправка..." else if (secondsLeft == 0) "Повторить" else "Повторить позже",
                    color = sportakusTextColor(),
                    fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(45.dp))
        PrimaryGreenButton(
            text = if (isSubmitting) {
                if (title.contains("регистрац", ignoreCase = true)) "Создание аккаунта..." else "Проверка кода..."
            } else "Подтвердить",
            onClick = onConfirm,
            enabled = !isSubmitting && !isResending
        )
    }
}

@Composable
fun DemoGuestHome(onBackToAuth: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(22.dp)) {
        DarkText("Спортакус", modifier = Modifier.fillMaxWidth(), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = sportakusTextColor())
        DarkText("Твой спорт — твоя игра.", color = sportakusTextColor(), fontSize = 15.sp)
        Spacer(Modifier.height(24.dp))
        DarkText("Задания на сегодня", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = sportakusTextColor())
        Spacer(Modifier.height(12.dp))
        listOf("Бег" to "+10 ✦", "Планка" to "+33 ✦", "Прогулка" to "+20 ✦").forEach { item ->
            Surface(Modifier.fillMaxWidth().padding(vertical = 6.dp), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, null, tint = SportakusBrand, modifier = Modifier.size(30.dp))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        DarkText(item.first, color = sportakusTextColor(), fontWeight = FontWeight.SemiBold)
                        DarkText("Маленькое описание", color = sportakusTextColor(), fontSize = 12.sp)
                    }
                    DarkText(item.second, color = sportakusTextColor(), fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        PrimaryGreenButton("Вернуться к авторизации", onClick = onBackToAuth)
    }
}

@Composable
private fun QuestionnaireHeader(progress: Int, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = sportakusTextColor(), modifier = Modifier.size(27.dp))
            }
            Spacer(Modifier.width(7.dp))
            DarkText("Давай узнаем друг друга получше", color = sportakusTextColor(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth().padding(start = 55.dp, end = 52.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            repeat(3) { index ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(100.dp))
                        .background(if (index == progress.coerceIn(1, 3) - 1) SportakusBrand else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
    }
}

@Composable
private fun QuestionnaireShell(
    progress: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: (() -> Unit)? = null,
    nextEnabled: Boolean = true,
    skipEnabled: Boolean = true,
    nextLabel: String = "Следующее",
    skipLabel: String = "Пропустить",
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        QuestionnaireHeader(progress = progress, onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(top = 23.dp, bottom = 14.dp), content = content)
        if (onSkip != null) {
            Button(
                onClick = onSkip,
                enabled = skipEnabled,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SportakusActionGreen, contentColor = Color.White, disabledContentColor = Color.White),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) { DarkText(skipLabel, color = MaterialTheme.colorScheme.onPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = onNext,
            enabled = nextEnabled,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SportakusActionGreen, contentColor = Color.White, disabledContentColor = Color.White),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) { DarkText(nextLabel, color = MaterialTheme.colorScheme.onPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SportInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    leading: androidx.compose.ui.graphics.vector.ImageVector? = null,
    highlighted: Boolean = false
) {
    // Explicit ink color avoids inherited theme/text-style colors hiding typed characters.
    val isPhoneField = keyboardType == KeyboardType.Phone
    val fieldValue = if (isPhoneField) normalizeInternationalPhoneDigits(value) else value
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val inputInk = sportakusInputTextColor()
    val inputSurface = sportakusInputBackground()
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(inputSurface).border(1.dp, if (highlighted) SportakusBrand else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)).padding(horizontal = 13.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Icon(leading, contentDescription = null, tint = sportakusSecondaryTextColor(), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.weight(1f)) {
            if (fieldValue.isEmpty() && (!isPhoneField || !focused)) DarkText(placeholder, color = inputInk, fontSize = 15.sp)
            CompositionLocalProvider(
                LocalContentColor provides inputInk,
                LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(
                    color = inputInk,
                    fontSize = 16.sp
                )
            ) {
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { editedValue ->
                        onValueChange(if (isPhoneField) normalizeInternationalPhoneDigits(editedValue) else editedValue)
                    },
                    singleLine = true,
                    interactionSource = interactionSource,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(color = inputInk, fontSize = 16.sp),
                    cursorBrush = SolidColor(inputInk),
                    visualTransformation = if (isPhoneField && (focused || fieldValue.isNotBlank())) InternationalPhoneVisualTransformation else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
            }
        }
    }
}


@Composable
private fun PrimaryGreenButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SportakusActionGreen, contentColor = Color.White, disabledContentColor = Color.White),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) { DarkText(text, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
}
