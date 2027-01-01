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
import ru.mathscroller.ui.settings.ThemeMode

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

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DynamicColorKey] = enabled }
    }

    override suspend fun setAccent(accentId: String) {
        dataStore.edit { it[AccentKey] = accentId }
    }

    private fun decode(prefs: Preferences) = AppSettings(
        themeMode = prefs[ThemeModeKey]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM,
        dynamicColor = prefs[DynamicColorKey] ?: true,
        accentId = prefs[AccentKey] ?: "default",
    )

    private companion object {
        val ThemeModeKey = stringPreferencesKey("theme_mode")
        val DynamicColorKey = booleanPreferencesKey("dynamic_color")
        val AccentKey = stringPreferencesKey("accent")
    }
}
