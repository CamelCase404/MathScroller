package ru.mathscroller.data.profile

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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
import ru.mathscroller.domain.repository.ProfileRepository

private val Context.userProfileDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_profile")

/**
 * Профиль в DataStore: имя сохраняется между запусками приложения.
 * Пустое имя хранится как отсутствие ключа — без лишних записей.
 */
class DataStoreProfileRepository(context: Context) : ProfileRepository {

    private val dataStore = context.userProfileDataStore

    // Репозиторий живёт всю жизнь приложения (singleton в AppContainer),
    // поэтому отдельный scope для stateIn безопасен.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val name: StateFlow<String> = dataStore.data
        .map { it[Name] ?: "" }
        .stateIn(scope, SharingStarted.Eagerly, "")

    override suspend fun setName(name: String) {
        dataStore.edit { prefs ->
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                prefs.remove(Name)
            } else {
                prefs[Name] = trimmed
            }
        }
    }

    private companion object {
        val Name = stringPreferencesKey("name")
    }
}
