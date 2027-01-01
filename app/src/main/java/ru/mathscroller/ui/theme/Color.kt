package ru.mathscroller.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/**
 * Fallback-палитры для устройств ниже Android 12 (без dynamic color).
 * Ролевая дисциплина (primary — только акцентные действия, surfaceVariant — фон
 * карточек, onSurface — основной текст) соблюдается в UI-слое, а не кастомными
 * токенами: никаких «случайных» цветов вне MaterialTheme.colorScheme.
 */
val FallbackLightColors = lightColorScheme()

val FallbackDarkColors = darkColorScheme()
