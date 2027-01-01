package ru.mathscroller.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.AnswerType
import ru.mathscroller.domain.model.Task
import ru.mathscroller.ui.reader.components.KatexView
import ru.mathscroller.ui.theme.AnswerTypography
import ru.mathscroller.ui.theme.AppMotion

/** Пилюля для чипов вариантов и бегунка — вместо несуществующего shapes.full. */
private val PillShape = RoundedCornerShape(percent = 50)

/**
 * Карточка задания: Large shape, отступы по сетке 4/8dp, без «пузырьковых» теней.
 *
 * Физика: раскрытие разъяснения управляется жестом (свайп вверх по ручке)
 * через Animatable + spring — никаких таймеров и delay(). Появление результата
 * проверки — AnimatedVisibility с expandVertically на expressive spring.
 */
@Composable
fun TaskCard(
    card: TaskCardUi,
    onEvent: (ReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val task = card.task
    val state = card.state
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes

    val explanationProgress = remember(task.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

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

            // Условие: текст + формулы (bodyLarge по шкале M3)
            KatexView(
                content = task.condition,
                textColor = colorScheme.onSurface,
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

            Spacer(Modifier.weight(1f))

            AnswerArea(task = task, state = state, onEvent = onEvent)

            AnimatedVisibility(
                visible = state.checkState is CheckState.Verified,
                enter = expandVertically(AppMotion.spatialSize) + fadeIn(AppMotion.spatial),
                exit = shrinkVertically(AppMotion.spatialSize) + fadeOut(AppMotion.spatial),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val verified = state.checkState as? CheckState.Verified
                if (verified != null) {
                    CheckResultBanner(result = verified.result)
                }
            }

            Spacer(Modifier.height(8.dp))

            ExplanationSection(
                task = task,
                progress = explanationProgress,
                scope = scope,
            )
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
                    Text(text = "!", style = MaterialTheme.typography.titleMedium)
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
    onEvent: (ReaderEvent) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val isChecking = state.checkState is CheckState.Checking
    var answerInput by rememberSaveable(task.id) { mutableStateOf("") }
    val hasAnswer = (state.selectedChoiceId ?: answerInput).isNotBlank()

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
                    Surface(
                        onClick = { onEvent(ReaderEvent.ChoiceSelected(task.id, choice.id)) },
                        shape = PillShape,
                        color = if (selected) colorScheme.secondaryContainer else Color.Transparent,
                        contentColor = if (selected) {
                            colorScheme.onSecondaryContainer
                        } else {
                            colorScheme.onSurfaceVariant
                        },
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
            onClick = { onEvent(ReaderEvent.CheckClicked(task.id, answerInput)) },
            enabled = hasAnswer && !isChecking,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Проверить")
        }
        AnimatedVisibility(
            visible = isChecking,
            enter = fadeIn(AppMotion.effects) +
                scaleIn(initialScale = 0.8f, animationSpec = AppMotion.effects),
            exit = fadeOut(AppMotion.effects) +
                scaleOut(targetScale = 0.8f, animationSpec = AppMotion.effects),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        }
    }
}

/**
 * Разъяснение темы: тап по ручке переключает блок, свайп вверх плавно раскрывает.
 * Прогресс — Animatable, анимации — spring из MotionScheme Expressive.
 */
@Composable
private fun ExplanationSection(
    task: Task,
    progress: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val density = LocalDensity.current
    val dragRangePx = with(density) { 160.dp.toPx() }
    val slideOffsetPx = with(density) { 24.dp.toPx() }
    val expanded = progress.value > 0.5f

    Column {
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(AppMotion.spatialSize) + fadeIn(AppMotion.spatial),
            exit = shrinkVertically(AppMotion.spatialSize) + fadeOut(AppMotion.spatial),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = progress.value
                        translationY = (1f - progress.value) * slideOffsetPx
                    }
                    .background(colorScheme.surface, shapes.medium)
                    .padding(12.dp),
            ) {
                Text(
                    text = "Правильный ответ: ${task.referenceAnswer}",
                    style = AnswerTypography,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${task.topicTitle}. ${task.topicExplanation}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.small)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (progress.value - dragAmount / dragRangePx).coerceIn(0f, 1f)
                            scope.launch { progress.snapTo(next) }
                        },
                        onDragEnd = {
                            val target = if (progress.value > 0.5f) 1f else 0f
                            scope.launch { progress.animateTo(target, AppMotion.spatial) }
                        },
                        onDragCancel = {
                            scope.launch {
                                progress.animateTo(
                                    if (progress.value > 0.5f) 1f else 0f,
                                    AppMotion.spatial,
                                )
                            }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            val target = if (progress.value > 0.5f) 1f else 0f
                            scope.launch { progress.animateTo(target, AppMotion.spatial) }
                        },
                    )
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(PillShape)
                        .background(colorScheme.outline, PillShape),
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Разъяснение темы",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "▾",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = 180f * progress.value
                        },
                    )
                }
            }
        }
    }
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
    val glyph = when (result) {
        AnswerCheckResult.Correct -> "✓"
        is AnswerCheckResult.Wrong -> "✕"
        is AnswerCheckResult.Failure -> "!"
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
            Text(text = glyph, style = MaterialTheme.typography.titleMedium)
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
