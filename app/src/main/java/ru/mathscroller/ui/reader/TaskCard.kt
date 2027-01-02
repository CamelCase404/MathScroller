package ru.mathscroller.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import kotlinx.coroutines.delay
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.AnswerType
import ru.mathscroller.domain.model.Task
import ru.mathscroller.ui.motion.MotionTokens
import ru.mathscroller.ui.reader.components.KatexView
import ru.mathscroller.ui.settings.AppSettings
import ru.mathscroller.ui.theme.AnswerTypography

/** Пилюля для чипов вариантов и номеров шагов — вместо несуществующего shapes.full. */
private val PillShape = RoundedCornerShape(percent = 50)

/**
 * Карточка задания: Large shape, отступы по сетке 4/8dp, без «пузырьковых» теней.
 *
 * Физика: подсказки — прогрессивные, три ступени ([HintSection]); появление
 * результата проверки — AnimatedVisibility с expandVertically на expressive
 * spring. Никаких таймеров и delay() (исключение — stagger шагов решения).
 */
@Composable
fun TaskCard(
    card: TaskCardUi,
    settings: AppSettings,
    onEvent: (ReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val task = card.task
    val state = card.state
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = shapes.extraLarge,
        color = colorScheme.surfaceVariant,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetaChip(
                    text = "КЭС ${task.kesCode}",
                    containerColor = colorScheme.surface,
                    contentColor = colorScheme.onSurfaceVariant,
                )
                MetaChip(
                    text = "Банк ФИПИ",
                    containerColor = colorScheme.surface,
                    contentColor = colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Условие и картинка — в.weight(1f)-контейнере: при открытой
            // клавиатуре сжимается первой, а поле ответа остаётся видимым.
            Box(modifier = Modifier.weight(1f)) {
                Column {
                    KatexView(
                        content = task.condition,
                        textColor = colorScheme.onSurface,
                        fontSizePx = settings.textScale.fontPx,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    task.conditionImage?.let { imageName ->
                        Spacer(Modifier.height(12.dp))
                        ConditionImage(
                            imageName = imageName,
                            taskNumber = task.number,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            AnswerArea(task = task, state = state, settings = settings, onEvent = onEvent)

            AnimatedVisibility(
                visible = state.checkState is CheckState.Verified,
                enter = expandVertically(MotionTokens.revealSize) + fadeIn(MotionTokens.effects),
                exit = shrinkVertically(MotionTokens.revealSize) + fadeOut(MotionTokens.effects),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val verified = state.checkState as? CheckState.Verified
                if (verified != null) {
                    CheckResultBanner(result = verified.result)
                }
            }

            Spacer(Modifier.height(8.dp))

            HintSection(task = task)
        }
    }
}

/**
 * Изображение условия с явными состояниями: Coil-загрузка показывается спиннером,
 * ошибка — плашкой (раньше при сбое оставалось пустое место, и было непонятно,
 * загрузилась картинка или нет).
 */
@Composable
private fun ConditionImage(
    imageName: String,
    taskNumber: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val painter = rememberAsyncImagePainter(model = "file:///android_asset/images/$imageName")
    // painter.state — StateFlow<AsyncImagePainter.State>, подписываемся через collectAsState.
    val state by painter.state.collectAsState()

    when (state) {
        is AsyncImagePainter.State.Error -> {
            Surface(
                modifier = modifier.height(96.dp),
                shape = shapes.medium,
                color = colorScheme.errorContainer,
                contentColor = colorScheme.onErrorContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Error,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = colorScheme.onErrorContainer,
                    )
                    Text(
                        text = "Изображение к заданию $taskNumber не загрузилось",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        is AsyncImagePainter.State.Empty,
        is AsyncImagePainter.State.Loading,
        -> {
            Box(
                modifier = modifier
                    .height(160.dp)
                    .clip(shapes.medium),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = colorScheme.onSurfaceVariant,
                    strokeWidth = 2.dp,
                )
            }
        }

        else -> {
            Image(
                painter = painter,
                contentDescription = "Изображение к заданию $taskNumber",
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .heightIn(max = 220.dp)
                    .clip(shapes.medium),
            )
        }
    }
}

/**
 * Область ответа.
 *
 * Текст ввода живёт в локальном rememberSaveable, а не в StateFlow ViewModel:
 * раньше каждое нажатие клавиши роняло состояние экрана и вызывало перерисовку
 * карточек — набор дроби «1/2» лагал. В ViewModel ответ уходит одним событием
 * при нажатии «Проверить».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnswerArea(
    task: Task,
    state: TaskCardState,
    settings: AppSettings,
    onEvent: (ReaderEvent) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val isChecking = state.checkState is CheckState.Checking
    var answerInput by rememberSaveable(task.id) { mutableStateOf("") }
    val hasAnswer = (state.selectedChoiceId ?: answerInput).isNotBlank()
    val haptic = LocalHapticFeedback.current

    fun feedback() {
        if (settings.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    when (task.answerType) {
        AnswerType.SHORT -> OutlinedTextField(
            value = answerInput,
            onValueChange = { answerInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ответ") },
            supportingText = {
                Text("Дробь — 1/2 · смешанное число — 1 1/2 · десятичная — 0,5")
            },
            textStyle = AnswerTypography,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                // Полная клавиатура: на цифровой нет удобного «/» и пробела для дробей.
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    // Автопроверка по Done (настройка «Автопроверка по Done»).
                    if (settings.autoCheck && hasAnswer) {
                        onEvent(ReaderEvent.CheckClicked(task.id, answerInput))
                    }
                },
            ),
        )

        AnswerType.MULTIPLE -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Выберите вариант ответа",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                task.choices.forEach { choice ->
                    val selected = state.selectedChoiceId == choice.id
                    // Плавное перетекание цвета выбора (spring по умолчанию).
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) colorScheme.secondaryContainer else Color.Transparent,
                        label = "choice-color",
                    )
                    val choiceContentColor by animateColorAsState(
                        targetValue = if (selected) {
                            colorScheme.onSecondaryContainer
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        label = "choice-content-color",
                    )
                    Surface(
                        onClick = {
                            feedback()
                            onEvent(ReaderEvent.ChoiceSelected(task.id, choice.id))
                        },
                        shape = PillShape,
                        color = containerColor,
                        contentColor = choiceContentColor,
                        border = if (selected) null else BorderStroke(1.dp, colorScheme.outline),
                    ) {
                        Text(
                            text = choice.label,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    // Единственное место с primary: акцентное действие «Проверить».
    Box(contentAlignment = Alignment.Center) {
        Button(
            onClick = {
                feedback()
                onEvent(ReaderEvent.CheckClicked(task.id, answerInput))
            },
            enabled = hasAnswer && !isChecking,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Проверить")
        }
        AnimatedVisibility(
            visible = isChecking,
            enter = fadeIn(MotionTokens.effects) +
                scaleIn(initialScale = 0.8f, animationSpec = MotionTokens.effects),
            exit = fadeOut(MotionTokens.effects) +
                scaleOut(targetScale = 0.8f, animationSpec = MotionTokens.effects),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        }
    }
}

/** Ступени прогрессивной подсказки: три уровня с эскалацией, финал — in-place. */
private enum class HintStage { NONE, START, FORMULA, SOLUTION }

private fun hintStageIcon(stage: HintStage): ImageVector = when (stage) {
    HintStage.NONE, HintStage.START -> Icons.Outlined.Lightbulb
    HintStage.FORMULA -> Icons.Outlined.Functions
    HintStage.SOLUTION -> Icons.Outlined.MenuBook
}

private fun hintButtonLabel(stage: HintStage): String = when (stage) {
    HintStage.NONE -> "Подсказка 1/3"
    HintStage.START -> "Подсказка 2/3"
    HintStage.FORMULA -> "Полное решение"
    HintStage.SOLUTION -> "Скрыть решение"
}

/**
 * Прогрессивные подсказки трёх ступеней:
 * 1. «С чего начать» — ModalBottomSheet;
 * 2. формула/теорема — второй лист;
 * 3. полное решение — раскрывается in-place, шаги со stagger-появлением.
 *
 * Если в источнике нет [Task.explanation], откат на один лист с пояснением
 * темы (старый формат).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HintSection(task: Task) {
    val colorScheme = MaterialTheme.colorScheme
    val explanation = task.explanation
    var stage by rememberSaveable(task.id) { mutableStateOf(HintStage.NONE) }
    var sheetVisible by remember { mutableStateOf(false) }

    if (explanation == null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = { sheetVisible = true }) {
                Text("Разъяснение темы")
            }
        }
        if (sheetVisible) {
            ModalBottomSheet(onDismissRequest = { sheetVisible = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp),
                ) {
                    Text(
                        text = "Правильный ответ: ${referenceAnswerLabel(task)}",
                        style = AnswerTypography,
                        color = colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${task.topicTitle}. ${task.topicExplanation}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(
                onClick = {
                    stage = when (stage) {
                        HintStage.NONE -> HintStage.START
                        HintStage.START -> HintStage.FORMULA
                        HintStage.FORMULA -> HintStage.SOLUTION
                        HintStage.SOLUTION -> HintStage.NONE
                    }
                    sheetVisible = stage == HintStage.START || stage == HintStage.FORMULA
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Смена иконки ступени: Lightbulb → Functions → MenuBook.
                    AnimatedContent(
                        targetState = stage,
                        transitionSpec = {
                            (fadeIn(MotionTokens.effects) + scaleIn(MotionTokens.iconPop)) togetherWith
                                (fadeOut(MotionTokens.effects) + scaleOut(MotionTokens.iconPop))
                        },
                        label = "hint-icon",
                    ) { current ->
                        Icon(
                            imageVector = hintStageIcon(current),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(hintButtonLabel(stage))
                }
            }
        }

        if (sheetVisible) {
            ModalBottomSheet(onDismissRequest = { sheetVisible = false }) {
                HintSheetContent(task = task, stage = stage)
            }
        }

        AnimatedVisibility(
            visible = stage == HintStage.SOLUTION,
            enter = expandVertically(MotionTokens.revealSize) + fadeIn(MotionTokens.effects),
            exit = shrinkVertically(MotionTokens.revealSize) + fadeOut(MotionTokens.effects),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SolutionContent(task = task)
        }
    }
}

/** Лист подсказки 1–2 ступени: «С чего начать» или формула/теорема. */
@Composable
private fun HintSheetContent(task: Task, stage: HintStage) {
    val colorScheme = MaterialTheme.colorScheme
    val explanation = task.explanation ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
    ) {
        Text(
            text = when (stage) {
                HintStage.START -> "С чего начать"
                else -> "Формула"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        when (stage) {
            HintStage.START -> Text(
                text = explanation.startHint ?: "Подсказка для этого задания не заготовлена.",
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurface,
            )

            HintStage.FORMULA -> explanation.formula?.let { formula ->
                KatexView(
                    content = formula,
                    textColor = colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
            } ?: Text(
                text = "Формула для этого задания не заготовлена.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )

            else -> Unit
        }
    }
}

/**
 * Полное решение (третья ступень подсказки): пронумерованные шаги,
 * появляющиеся по очереди (stagger), формула, выделенный ответ и футер темы.
 */
@Composable
private fun SolutionContent(task: Task) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val explanation = task.explanation ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.surface, shapes.medium)
            .padding(16.dp),
    ) {
        Text(
            text = "Разбор задания ${task.number}",
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))

        StaggeredSteps(steps = explanation.steps)

        explanation.formula?.let { formula ->
            KatexView(
                content = formula,
                textColor = colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }

        Spacer(Modifier.height(12.dp))

        Surface(
            shape = PillShape,
            color = colorScheme.tertiaryContainer,
            contentColor = colorScheme.onTertiaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Ответ:",
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = referenceAnswerLabel(task),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Тема: ${task.topicTitle}",
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Шаги решения, появляющиеся по очереди: stagger
 * [MotionTokens.STAGGER_STEP_MS] — задокументированное исключение из правила
 * «spring без delay()» (спека редизайна, п. 3).
 */
@Composable
private fun StaggeredSteps(steps: List<String>) {
    val colorScheme = MaterialTheme.colorScheme
    var visibleCount by remember(steps) { mutableIntStateOf(0) }

    LaunchedEffect(steps) {
        repeat(steps.size) { index ->
            visibleCount = index + 1
            delay(MotionTokens.STAGGER_STEP_MS.toLong())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { index, step ->
            AnimatedVisibility(
                visible = index < visibleCount,
                enter = expandVertically(MotionTokens.revealSize) + fadeIn(MotionTokens.effects),
                exit = shrinkVertically(MotionTokens.revealSize) + fadeOut(MotionTokens.effects),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StepNumber(number = index + 1)
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** Круглый номер шага разбора. */
@Composable
private fun StepNumber(number: Int) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = PillShape,
        color = colorScheme.secondaryContainer,
        contentColor = colorScheme.onSecondaryContainer,
        modifier = Modifier.size(24.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$number",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/**
 * Правильный ответ для отображения. Для MULTIPLE эталон хранит id варианта —
 * показываем label, а не id.
 */
private fun referenceAnswerLabel(task: Task): String =
    if (task.answerType == AnswerType.MULTIPLE) {
        task.choices.firstOrNull { it.id == task.referenceAnswer }?.label ?: task.referenceAnswer
    } else {
        task.referenceAnswer
    }

@Composable
private fun CheckResultBanner(
    result: AnswerCheckResult,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes

    val containerColor = when (result) {
        AnswerCheckResult.Correct -> colorScheme.tertiaryContainer
        else -> colorScheme.errorContainer
    }
    val contentColor = when (result) {
        AnswerCheckResult.Correct -> colorScheme.onTertiaryContainer
        else -> colorScheme.onErrorContainer
    }
    val icon = when (result) {
        AnswerCheckResult.Correct -> Icons.Outlined.CheckCircle
        is AnswerCheckResult.Wrong -> Icons.Outlined.Close
        is AnswerCheckResult.Failure -> Icons.Outlined.Error
    }
    val text = when (result) {
        AnswerCheckResult.Correct -> "Верно!"
        is AnswerCheckResult.Wrong -> result.hint ?: "Неверно. Попробуйте ещё раз"
        is AnswerCheckResult.Failure -> result.message
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shapes.small,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor,
            )
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MetaChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
