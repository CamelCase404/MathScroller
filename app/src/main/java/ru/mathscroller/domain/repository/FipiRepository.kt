package ru.mathscroller.domain.repository

import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.Task

/**
 * Единственная точка контакта UI с источником данных заданий ЕГЭ.
 * Реализации: MockFipiRepository (assets/tasks.json) и HtmlFipiRepository
 * (парсинг ege.fipi.ru/bank/ + solve.php). Источник можно заменить без изменений в UI.
 */
interface FipiRepository {

    suspend fun fetchTasks(): List<Task>

    suspend fun checkAnswer(taskId: String, rawAnswer: String): AnswerCheckResult
}
