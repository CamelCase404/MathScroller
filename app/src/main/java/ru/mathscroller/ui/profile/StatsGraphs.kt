package ru.mathscroller.ui.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.mathscroller.ui.motion.MotionTokens
import java.time.LocalDate

/** Дневная цель кольца «решено сегодня». */
private const val DAILY_GOAL = 5

/** Дни недели для столбиков (epoch day 0 — понедельник не гарантирован, считаем из LocalDate). */
private val WEEKDAY_SHORT = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")

/**
 * Кольцо «решено сегодня»: SweepGradient primary → tertiary, заполнение
 * spring-ом при входе в композицию, число в центре через animateIntAsState.
 */
@Composable
fun TodayRing(
    solvedToday: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val fraction = (solvedToday.toFloat() / DAILY_GOAL).coerceIn(0f, 1f)
    val sweep = remember { Animatable(0f) }
    val animatedCount by animateIntAsState(solvedToday, label = "today-count")

    LaunchedEffect(fraction) {
        sweep.animateTo(fraction, MotionTokens.ringSweep)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(88.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 8.dp.toPx()
                val inset = stroke / 2
                val arcSize = androidx.compose.ui.geometry.Size(
                    width = size.width - stroke,
                    height = size.height - stroke,
                )
                val topLeft = Offset(inset, inset)

                // Фон кольца.
                drawArc(
                    color = colorScheme.surfaceContainerHighest,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                // Заполнение: градиент primary → tertiary → primary.
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            colorScheme.primary,
                            colorScheme.tertiary,
                            colorScheme.primary,
                        ),
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * sweep.value,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = animatedCount.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = "из $DAILY_GOAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Решено сегодня",
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Серия (streak): большая цифра и иконка огня; pulse 1 → 1.05 → 1 при изменении
 * серии (две spring-фазы, без delay). При серии ≥ 7 — свечение.
 *
 * Свечение — концентрические круги с убывающей альфой: настоящий blur в
 * drawBehind недоступен, это лёгкая имитация без RenderEffect.
 */
@Composable
fun StreakPulse(
    streakDays: Int,
    bestStreakDays: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val pulse = remember { Animatable(1f) }
    val glowing = streakDays >= 7

    LaunchedEffect(streakDays) {
        if (streakDays > 0) {
            pulse.animateTo(1.05f, MotionTokens.iconPop)
            pulse.animateTo(1f, MotionTokens.iconPop)
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .drawBehind {
                    if (glowing) {
                        drawCircle(
                            color = colorScheme.primary.copy(alpha = 0.10f),
                            radius = size.minDimension / 2f,
                        )
                        drawCircle(
                            color = colorScheme.primary.copy(alpha = 0.18f),
                            radius = size.minDimension / 2.6f,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = if (streakDays > 0) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer {
                        scaleX = pulse.value
                        scaleY = pulse.value
                    },
            )
        }
        Column {
            Text(
                text = "$streakDays",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
            )
            Text(
                text = if (streakDays > 0) "дн. подряд · рекорд $bestStreakDays" else "серии пока нет",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Компактное кольцо точности: полная дуга primary на spring, процент в
 * центре. Заменило громоздкую радиальную шкалу — профиль стал компактнее.
 */
@Composable
fun AccuracyRing(
    percent: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val sweep = remember { Animatable(0f) }
    val animatedPercent by animateIntAsState(percent, label = "accuracy-percent")

    LaunchedEffect(percent) {
        sweep.animateTo(percent / 100f, MotionTokens.charts)
    }

    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            val arcSize = androidx.compose.ui.geometry.Size(
                width = size.width - stroke,
                height = size.height - stroke,
            )
            val topLeft = Offset(stroke / 2f, stroke / 2f)

            drawArc(
                color = colorScheme.surfaceContainerHighest,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = colorScheme.primary,
                startAngle = -90f,
                sweepAngle = 360f * sweep.value,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "$animatedPercent%",
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.onSurface,
        )
    }
}

/**
 * Активность за неделю: столбики по дням, появляются со stagger
 * [MotionTokens.STAGGER_STEP_MS] и spring-ростом (delay — задокументированное
 * исключение, спека п. 3). Тап по столбику — тултип с числом верных.
 */
@Composable
fun WeekBars(
    activity: Map<Long, Int>,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val today = remember { LocalDate.now().toEpochDay() }
    val days = remember(today) { (6 downTo 0).map { today - it } }
    val counts = remember(days, activity) { days.map { activity[it] ?: 0 } }
    val maxCount = remember(counts) { maxOf(1, counts.maxOrNull() ?: 1) }

    val barProgress = remember(days) { List(days.size) { Animatable(0f) } }
    var selectedDayIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(days, counts) {
        // Stagger-цепочка: бар растёт по очереди — исключение из «без delay()».
        days.forEachIndexed { index, _ ->
            launch {
                barProgress[index].animateTo(
                    counts[index].toFloat() / maxCount,
                    MotionTokens.charts,
                )
            }
            delay(MotionTokens.STAGGER_STEP_MS.toLong())
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEachIndexed { index, day ->
                val isToday = index == days.lastIndex
                val barColor = if (isToday) colorScheme.primary else colorScheme.primaryContainer
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            selectedDayIndex = if (selectedDayIndex == index) null else index
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(barProgress[index].value)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(barColor),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEach { day ->
                val weekday = WEEKDAY_SHORT[LocalDate.ofEpochDay(day).dayOfWeek.value - 1]
                Text(
                    text = weekday,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }
        }

        val selected = selectedDayIndex
        if (selected != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${WEEKDAY_SHORT[LocalDate.ofEpochDay(days[selected]).dayOfWeek.value - 1]}: " +
                    "${counts[selected]} верных",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}
