package ru.mathscroller.data.fipi

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.Task
import ru.mathscroller.domain.repository.FipiRepository

/**
 * Скелет живого источника: банк заданий ФИПИ (ege.fipi.ru/bank/) и проверка ответа
 * через solve.php (неофициальный эндпоинт, которым пользуются парсеры вроде fipi-mcp).
 *
 * ВАЖНО: банк ФИПИ отдаёт список заданий через AJAX, а формулы часто приходят
 * изображениями, поэтому разбор разметки требует отдельной итерации с фикстурами.
 * Реализация включается только флагом BuildConfig.USE_LIVE_PARSER.
 */
class HtmlFipiRepository(
    private val bankUrl: String = DEFAULT_BANK_URL,
) : FipiRepository {

    override suspend fun fetchTasks(): List<Task> = withContext(Dispatchers.IO) {
        val document = Jsoup.connect(bankUrl)
            .timeout(REQUEST_TIMEOUT_MS)
            .get()
        extractTasks(document)
    }

    override suspend fun checkAnswer(taskId: String, rawAnswer: String): AnswerCheckResult =
        withContext(Dispatchers.IO) {
            // TODO(live-parser): POST на solve.php с параметрами задания и пользовательским ответом.
            AnswerCheckResult.Failure("Живой парсер ещё не реализован (USE_LIVE_PARSER=false)")
        }

    private fun extractTasks(document: Document): List<Task> {
        // TODO(live-parser): банк отдаёт задания через AJAX; схема разметки нестабильна.
        // Здесь будет разбор карточек заданий, КЭС и подгрузка изображений формул.
        return emptyList()
    }

    private companion object {
        const val DEFAULT_BANK_URL = "https://ege.fipi.ru/bank/"
        const val REQUEST_TIMEOUT_MS = 15_000
    }
}
