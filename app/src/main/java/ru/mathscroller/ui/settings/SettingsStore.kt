package ru.mathscroller.ui.settings

import kotlinx.coroutines.flow.StateFlow

/** Режим темы: системный, светлый или тёмный. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Пользовательские настройки оформления. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Динамические цвета Material You (Android 12+). */
    val dynamicColor: Boolean = true,
    /** id акцентного пресета из ui.theme.AccentPresets. */
    val accentId: String = "default",
)

interface SettingsStore {
    val settings: StateFlow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setAccent(accentId: String)
}
