package ru.mathscroller.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Fallback-палитры для устройств ниже Android 12 (без dynamic color).
 * Ролевая дисциплина (primary — только акцентные действия, surfaceVariant — фон
 * карточек, onSurface — основной текст) соблюдается в UI-слое, а не кастомными
 * токенами: никаких «случайных» цветов вне MaterialTheme.colorScheme.
 */
val FallbackLightColors = lightColorScheme()

val FallbackDarkColors = darkColorScheme()

/**
 * Пресеты цветовых акцентов для настроек. Переопределяются primary-роли и
 * secondaryContainer (чипы выбора); нейтральные роли и tertiary остаются
 * базовыми — семантика «верно/неверно» не зависит от акцента.
 */
data class AccentPreset(
    val id: String,
    val label: String,
    val swatch: Color,
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme,
)

private val GreenLight = lightColorScheme(
    primary = Color(0xFF27652F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA8F2A9),
    onPrimaryContainer = Color(0xFF00210A),
    secondaryContainer = Color(0xFFD8EAD3),
    onSecondaryContainer = Color(0xFF0F2111),
)

private val GreenDark = darkColorScheme(
    primary = Color(0xFF8DD792),
    onPrimary = Color(0xFF003913),
    primaryContainer = Color(0xFF0A5119),
    onPrimaryContainer = Color(0xFFA8F2A9),
    secondaryContainer = Color(0xFF3B4B39),
    onSecondaryContainer = Color(0xFFD8EAD3),
)

private val OceanLight = lightColorScheme(
    primary = Color(0xFF00629D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFE4FF),
    onPrimaryContainer = Color(0xFF001D34),
    secondaryContainer = Color(0xFFD3E4F7),
    onSecondaryContainer = Color(0xFF0A1E2E),
)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF97CCFF),
    onPrimary = Color(0xFF003353),
    primaryContainer = Color(0xFF004A77),
    onPrimaryContainer = Color(0xFFCFE4FF),
    secondaryContainer = Color(0xFF354A5F),
    onSecondaryContainer = Color(0xFFD3E4F7),
)

private val AmberLight = lightColorScheme(
    primary = Color(0xFF825500),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDFA6),
    onPrimaryContainer = Color(0xFF291800),
    secondaryContainer = Color(0xFFFBEFC2),
    onSecondaryContainer = Color(0xFF261900),
)

private val AmberDark = darkColorScheme(
    primary = Color(0xFFFAB84D),
    onPrimary = Color(0xFF462A00),
    primaryContainer = Color(0xFF633F00),
    onPrimaryContainer = Color(0xFFFFDFA6),
    secondaryContainer = Color(0xFF4E4539),
    onSecondaryContainer = Color(0xFFFBEFC2),
)

val AccentPresets = listOf(
    AccentPreset(
        id = "default",
        label = "Классическая",
        swatch = Color(0xFF6750A4),
        lightScheme = FallbackLightColors,
        darkScheme = FallbackDarkColors,
    ),
    AccentPreset("green", "Зелёная", Color(0xFF27652F), GreenLight, GreenDark),
    AccentPreset("ocean", "Океан", Color(0xFF00629D), OceanLight, OceanDark),
    AccentPreset("amber", "Янтарь", Color(0xFF825500), AmberLight, AmberDark),
)

fun accentPresetById(id: String): AccentPreset =
    AccentPresets.firstOrNull { it.id == id } ?: AccentPresets.first()
