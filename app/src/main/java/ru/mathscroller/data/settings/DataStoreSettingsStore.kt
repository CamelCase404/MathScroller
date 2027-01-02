package ru.mathscroller.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.mathscroller.ui.settings.AppSettings
import ru.mathscroller.ui.settings.SettingsStore
import ru.mathscroller.ui.settings.TextScale
import ru.mathscroller.ui.settings.ThemeMode
import ru.mathscroller.ui.theme.AppTheme

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class DataStoreSettingsStore(context: Context) : SettingsStore {

    private val dataStore = context.appSettingsDataStore

    // Singleton на всю жизнь приложения (AppContainer), scope утечкой быть не может.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val settings: StateFlow<AppSettings> = dataStore.data
        .map { decode(it) }
        .stateIn(scope, SharingStarted.Eagerly, AppSettings())

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[ThemeModeKey] = mode.name }
    }

    override suspend fun setAppTheme(theme: AppTheme) {
        dataStore.edit { it[AppThemeKey] = theme.name }
    }

    override suspend fun setTextScale(scale: TextScale) {
        dataStore.edit { it[TextScaleKey] = scale.name }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[HapticsKey] = enabled }
    }

    override suspend fun setAutoCheck(enabled: Boolean) {
        dataStore.edit { it[AutoCheckKey] = enabled }
    }

    private fun decode(prefs: Preferences) = AppSettings(
        themeMode = prefs[ThemeModeKey]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM,
        appTheme = prefs[AppThemeKey]?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() }
            ?: AppTheme.DYNAMIC,
        textScale = prefs[TextScaleKey]?.let { runCatching { TextScale.valueOf(it) }.getOrNull() }
            ?: TextScale.NORMAL,
        hapticsEnabled = prefs[HapticsKey] ?: true,
        autoCheck = prefs[AutoCheckKey] ?: true,
    )

    private companion object {
        val ThemeModeKey = stringPreferencesKey("theme_mode")
        val AppThemeKey = stringPreferencesKey("app_theme")
        val TextScaleKey = stringPreferencesKey("text_scale")
        val HapticsKey = booleanPreferencesKey("haptics_enabled")
        val AutoCheckKey = booleanPreferencesKey("auto_check")
    }
}
