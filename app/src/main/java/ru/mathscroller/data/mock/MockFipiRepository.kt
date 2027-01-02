package ru.mathscroller.data.mock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.mathscroller.domain.answer.AnswerParser
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.AnswerType
import ru.mathscroller.domain.model.ChoiceOption
import ru.mathscroller.domain.model.Task
import ru.mathscroller.domain.model.TaskExplanation
import ru.mathscroller.domain.repository.FipiRepository

@Serializable
private data class TaskDto(
    val id: String,
    val number: Int,
    val condition: String,
    @SerialName("conditionImage") val conditionImage: String? = null,
    val kesCode: String,
    val topicTitle: String,
    val topicExplanation: String,
    val explanation: TaskExplanationDto? = null,
    val answerType: String,
    val choices: List<ChoiceDto> = emptyList(),
    val referenceAnswer: String,
)

@Serializable
private data class ChoiceDto(
    val id: String,
    val label: String,
)

@Serializable
private data class TaskExplanationDto(
    val steps: List<String> = emptyList(),
    val formula: String? = null,
    val startHint: String? = null,
)

/**
 * Демонстрационный источник заданий: JSON из assets (по умолчанию assets/tasks.json).
 * Провайдер текста вынесен в конструктор, чтобы репозиторий тестировался на JVM без Android.
 */
class MockFipiRepository(
    private val tasksJsonProvider: () -> String,
) : FipiRepository {

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedTasks: List<Task>? = null

    override suspend fun fetchTasks(): List<Task> = withContext(Dispatchers.IO) {
        cachedTasks ?: loadTasks().also { cachedTasks = it }
    }

    override suspend fun checkAnswer(taskId: String, rawAnswer: String): AnswerCheckResult {
        val task = fetchTasks().firstOrNull { it.id == taskId }
            ?: return AnswerCheckResult.Failure("Задание не найдено: $taskId")

        return if (AnswerParser.answersMatch(rawAnswer, task.referenceAnswer)) {
            AnswerCheckResult.Correct
        } else {
            AnswerCheckResult.Wrong()
        }
    }

    private suspend fun loadTasks(): List<Task> {
        val raw = tasksJsonProvider()
        return json.decodeFromString<List<TaskDto>>(raw).map { it.toDomain() }
    }

    private fun TaskDto.toDomain() = Task(
        id = id,
        number = number,
        condition = condition,
        conditionImage = conditionImage,
        kesCode = kesCode,
        topicTitle = topicTitle,
        topicExplanation = topicExplanation,
        explanation = explanation?.takeIf {
            it.steps.isNotEmpty() || it.formula != null || it.startHint != null
        }?.let { TaskExplanation(it.steps, it.formula, it.startHint) },
        answerType = AnswerType.valueOf(answerType),
        choices = choices.map { ChoiceOption(it.id, it.label) },
        referenceAnswer = referenceAnswer,
    )
}
