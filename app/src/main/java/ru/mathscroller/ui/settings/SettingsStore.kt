package ru.mathscroller.ui.settings

import kotlinx.coroutines.flow.StateFlow
import ru.mathscroller.ui.theme.AppTheme

/** Режим темы: системный, светлый или тёмный. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Размер текста условия задачи (рендер KaTeX, пиксели CSS). */
enum class TextScale(val fontPx: Int) {
    SMALL(14),
    NORMAL(16),
    LARGE(18),
}

/** Пользовательские настройки приложения. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Палитра: Material You / AMOLED / один из 10 пресетов. */
    val appTheme: AppTheme = AppTheme.DYNAMIC,
    /** Размер шрифта условия задачи. */
    val textScale: TextScale = TextScale.NORMAL,
    /** Хаптик-отклик при выборе варианта и проверке ответа. */
    val hapticsEnabled: Boolean = true,
    /** Проверять ответ при нажатии Done на клавиатуре. */
    val autoCheck: Boolean = true,
)

interface SettingsStore {
    val settings: StateFlow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAppTheme(theme: AppTheme)
    suspend fun setTextScale(scale: TextScale)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setAutoCheck(enabled: Boolean)
}
