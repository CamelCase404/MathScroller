package ru.mathscroller.ui.profile

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.mathscroller.domain.model.StudyStats
import ru.mathscroller.ui.motion.MotionTokens
import java.time.LocalDate

/**
 * Экран профиля: аватар с инициалом, имя и статистика занятий.
 *
 * Стилистика общая с карточками заданий: карточки — surfaceVariant без теней,
 * primary только в акценте (точность), типографика строго по шкале M3.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier,
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val topics by viewModel.topics.collectAsStateWithLifecycle()
    val name by viewModel.name.collectAsStateWithLifecycle()
    var showResetConfirm by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }

    val total = topics.sumOf { it.total }
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        ProfileHeader(
            name = name,
            onEditName = { showNameDialog = true },
        )

        StatsCard(
            stats = stats,
            total = total,
            todayEpochDay = todayEpochDay,
        )

        AnalyticsCard(stats = stats)

        if (topics.isNotEmpty()) {
            TopicsCard(topics)
        }

        FilledTonalButton(onClick = { showResetConfirm = true }) {
            Text("Сбросить прогресс")
        }

        Spacer(Modifier.height(8.dp))
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Сбросить прогресс?") },
            text = { Text("Статистика и решённые задания будут удалены. Это действие необратимо.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.reset()
                    showResetConfirm = false
                }) {
                    Text("Сбросить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Отмена")
                }
            },
        )
    }

    if (showNameDialog) {
        NameDialog(
            currentName = name,
            onConfirm = { newName ->
                viewModel.setName(newName)
                showNameDialog = false
            },
            onDismiss = { showNameDialog = false },
        )
    }
}

/** Шапка: аватар-инициал, имя и кнопка редактирования. */
@Composable
private fun ProfileHeader(
    name: String,
    onEditName: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hasName = name.isNotBlank()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Avatar(name = name)
        Column(Modifier.weight(1f)) {
            Text(
                text = name.ifBlank { "Имя не задано" },
                style = MaterialTheme.typography.titleLarge,
                color = if (hasName) colorScheme.onSurface else colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onEditName) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = if (hasName) "Изменить имя" else "Указать имя",
                tint = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Аватар: инициал имени либо заглушка, если имени нет. */
@Composable
private fun Avatar(name: String) {
    val colorScheme = MaterialTheme.colorScheme
    val initial = name.trim().firstOrNull()?.uppercase()

    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (initial != null) {
            Text(
                text = initial,
                style = MaterialTheme.typography.headlineMedium,
                color = colorScheme.onPrimaryContainer,
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = "Аватар",
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

/** Карточка прогресса: кольцо «сегодня», серия и плитки верных/ошибок. */
@Composable
private fun StatsCard(
    stats: StudyStats,
    total: Int,
    todayEpochDay: Long,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shapes.extraLarge,
        color = colorScheme.surfaceVariant,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TodayRing(
                    solvedToday = stats.activity[todayEpochDay] ?: 0,
                    modifier = Modifier.weight(1f),
                )
                StreakPulse(
                    streakDays = stats.streakDays,
                    bestStreakDays = stats.bestStreakDays,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Всего решено ${stats.solvedTaskIds.size} из $total",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Верных", stats.correct.toString(), Modifier.weight(1f))
                StatTile("Ошибок", (stats.checks - stats.correct).toString(), Modifier.weight(1f))
            }
        }
    }
}

/** Карточка аналитики: компактное кольцо точности и активность за неделю. */
@Composable
private fun AnalyticsCard(
    stats: StudyStats,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shapes.extraLarge,
        color = colorScheme.surfaceVariant,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AccuracyRing(percent = stats.accuracyPercent)
                Column {
                    Text(
                        text = "Точность ответов",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = "${stats.correct} из ${stats.checks} проверок",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
            WeekBars(
                activity = stats.activity,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Прогресс по темам — компактные чипы с мини-кольцом вместо полосок.
 * Все темы остаются на экране: раздел компактнее, но ничего не урезан.
 */
@Composable
private fun TopicsCard(topics: List<TopicProgress>) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shapes.extraLarge,
        color = colorScheme.surfaceVariant,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
        ) {
            Text(
                text = "По темам",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                topics.forEach { topic ->
                    TopicChip(topic)
                }
            }
        }
    }
}

/** Чип темы: мини-кольцо прогресса, название и счёт «решено/всего». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicChip(topic: TopicProgress) {
    val colorScheme = MaterialTheme.colorScheme
    val fraction = if (topic.total == 0) 0f else topic.solved.toFloat() / topic.total
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = MotionTokens.charts,
        label = "topic-fraction",
    )

    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircularProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = colorScheme.primary,
                trackColor = colorScheme.surfaceContainerHighest,
            )
            Text(
                text = topic.title,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
            )
            Text(
                text = "${topic.solved}/${topic.total}",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

/** Диалог имени: пустое значение допустимо — профиль вернётся к «Имя не задано». */
@Composable
private fun NameDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Имя") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Как вас зовут?") },
                supportingText = { Text("Имя видно только вам и нужно для аватара-инициала.") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}
