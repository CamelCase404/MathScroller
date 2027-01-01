package ru.mathscroller.data.stats

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.mathscroller.domain.model.StudyStats
import ru.mathscroller.domain.model.applyCheck
import ru.mathscroller.domain.repository.StatsRepository
import java.time.LocalDate

/**
 * Статистика в памяти: для тестов и как поведение по умолчанию,
 * пока DataStore-реализация не инициализирована.
 */
class InMemoryStatsRepository(
    private val todayProvider: () -> Long = { LocalDate.now().toEpochDay() },
) : StatsRepository {

    private val _stats = MutableStateFlow(StudyStats())
    override val stats: StateFlow<StudyStats> = _stats.asStateFlow()

    override suspend fun recordCheck(taskId: String, correct: Boolean) {
        _stats.update { applyCheck(it, taskId, correct, todayProvider()) }
    }

    override suspend fun reset() {
        _stats.value = StudyStats()
    }
}
