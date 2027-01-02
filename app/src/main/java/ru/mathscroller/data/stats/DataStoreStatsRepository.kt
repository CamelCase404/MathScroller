package ru.mathscroller.data.stats

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.mathscroller.domain.model.StudyStats
import ru.mathscroller.domain.model.applyCheck
import ru.mathscroller.domain.repository.StatsRepository
import java.time.LocalDate

private val Context.studyStatsDataStore: DataStore<Preferences> by preferencesDataStore(name = "study_stats")

/**
 * Статистика в DataStore: сохраняется между запусками приложения.
 * Стирается только кнопкой сброса в UI или очисткой данных приложения.
 */
class DataStoreStatsRepository(context: Context) : StatsRepository {

    private val dataStore = context.studyStatsDataStore

    // Репозиторий живёт всю жизнь приложения (singleton в AppContainer),
    // поэтому отдельный scope для stateIn безопасен.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val stats: StateFlow<StudyStats> = dataStore.data
        .map { decode(it) }
        .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, StudyStats())

    override suspend fun recordCheck(taskId: String, correct: Boolean) {
        dataStore.edit { prefs ->
            val updated = applyCheck(decode(prefs), taskId, correct, LocalDate.now().toEpochDay())
            prefs[Checks] = updated.checks
            prefs[Correct] = updated.correct
            prefs[Solved] = updated.solvedTaskIds
            prefs[Streak] = updated.streakDays
            prefs[BestStreak] = updated.bestStreakDays
            // Дневная активность: set строк «epochDay:count».
            prefs[Activity] = updated.activity.entries
                .map { "${it.key}:${it.value}" }
                .toSet()
            val day = updated.lastActiveDay
            if (day != null) prefs[LastActiveDay] = day else prefs.remove(LastActiveDay)
        }
    }

    override suspend fun reset() {
        dataStore.edit { it.clear() }
    }

    private fun decode(prefs: Preferences) = StudyStats(
        checks = prefs[Checks] ?: 0,
        correct = prefs[Correct] ?: 0,
        solvedTaskIds = prefs[Solved] ?: emptySet(),
        streakDays = prefs[Streak] ?: 0,
        bestStreakDays = prefs[BestStreak] ?: 0,
        lastActiveDay = prefs[LastActiveDay],
        activity = prefs[Activity]?.mapNotNull { entry ->
            val parts = entry.split(":")
            val day = parts.getOrNull(0)?.toLongOrNull()
            val count = parts.getOrNull(1)?.toIntOrNull()
            if (day != null && count != null) day to count else null
        }?.toMap().orEmpty(),
    )

    private companion object {
        val Checks = intPreferencesKey("checks")
        val Correct = intPreferencesKey("correct")
        val Solved = stringSetPreferencesKey("solved")
        val Streak = intPreferencesKey("streak")
        val BestStreak = intPreferencesKey("best_streak")
        val LastActiveDay = longPreferencesKey("last_active_day")
        val Activity = stringSetPreferencesKey("activity")
    }
}
