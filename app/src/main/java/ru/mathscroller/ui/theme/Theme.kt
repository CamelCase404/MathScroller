package ru.mathscroller.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import ru.mathscroller.ui.settings.ThemeMode

/**
 * Тема приложения: палитра — [ThemePresets.colorSchemeFor] (Material You,
 * AMOLED или один из 10 seed-пресетов), режим — светлый/тёмный/системный.
 * Выбор темы и режима хранится в AppSettings (DataStore).
 */
@Composable
fun MathScrollerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appTheme: AppTheme = AppTheme.DYNAMIC,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = ThemePresets.colorSchemeFor(appTheme, context, darkTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
