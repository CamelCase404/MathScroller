package ru.mathscroller.domain.repository

import kotlinx.coroutines.flow.StateFlow
import ru.mathscroller.domain.model.StudyStats

/** Хранилище статистики решения заданий. Реализации: DataStore (prod) и in-memory (тесты). */
interface StatsRepository {
    val stats: StateFlow<StudyStats>

    suspend fun recordCheck(taskId: String, correct: Boolean)
    suspend fun reset()
}
