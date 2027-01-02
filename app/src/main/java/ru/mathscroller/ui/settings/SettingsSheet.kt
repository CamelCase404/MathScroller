package ru.mathscroller.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.mathscroller.BuildConfig
import ru.mathscroller.ui.theme.AppTheme
import ru.mathscroller.ui.theme.ThemePresets

/**
 * Настройки приложения: режим темы, палитра (Material You / AMOLED / 10
 * пресетов), размер текста условия, хаптик, автопроверка. Всё сохраняется
 * в DataStore и применяется мгновенно.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settingsStore: SettingsStore,
    onDismiss: () -> Unit,
) {
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Режим темы",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val modes = ThemeMode.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                modes.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { scope.launch { settingsStore.setThemeMode(mode) } },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = modes.size,
                        ),
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> "Системная"
                                    ThemeMode.LIGHT -> "Светлая"
                                    ThemeMode.DARK -> "Тёмная"
                                },
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Палитра",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val previews = remember(systemDark) {
                AppTheme.entries.map { theme ->
                    val scheme = ThemePresets.colorSchemeFor(theme, context, systemDark)
                    ThemePreviewOption(
                        id = theme.name,
                        label = theme.label,
                        primary = scheme.primary,
                        surface = scheme.surface,
                        container = scheme.surfaceContainer,
                        onSurface = scheme.onSurface,
                    )
                }
            }
            ThemePicker(
                themes = previews,
                selectedId = settings.appTheme.name,
                onSelect = { id ->
                    scope.launch { settingsStore.setAppTheme(AppTheme.valueOf(id)) }
                },
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Размер текста условия",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val scales = TextScale.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                scales.forEachIndexed { index, scale ->
                    SegmentedButton(
                        selected = settings.textScale == scale,
                        onClick = { scope.launch { settingsStore.setTextScale(scale) } },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = scales.size,
                        ),
                        label = {
                            Text(
                                when (scale) {
                                    TextScale.SMALL -> "Мелкий"
                                    TextScale.NORMAL -> "Обычный"
                                    TextScale.LARGE -> "Крупный"
                                },
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            SettingSwitchRow(
                title = "Хаптик-отклик",
                subtitle = "Вибрация при выборе варианта и проверке ответа",
                checked = settings.hapticsEnabled,
                onCheckedChange = { enabled ->
                    scope.launch { settingsStore.setHapticsEnabled(enabled) }
                },
            )

            Spacer(Modifier.height(20.dp))

            SettingSwitchRow(
                title = "Автопроверка по Done",
                subtitle = "Проверять ответ при нажатии Done на клавиатуре",
                checked = settings.autoCheck,
                onCheckedChange = { enabled ->
                    scope.launch { settingsStore.setAutoCheck(enabled) }
                },
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Задания — банк ФИПИ (ege.fipi.ru). Сейчас активен демо-режим: локальный набор заданий.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Версия ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Строка настройки с переключателем: заголовок, пояснение и Switch. */
@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
