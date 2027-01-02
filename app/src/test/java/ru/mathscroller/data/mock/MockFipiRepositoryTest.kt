package ru.mathscroller.data.mock

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.AnswerType

class MockFipiRepositoryTest {

    private val sampleJson = """
        [
          {
            "id": "t1",
            "number": 1,
            "condition": "Вычислите \\( 2 + 2 \\).",
            "kesCode": "2.2.1.8",
            "topicTitle": "Арифметические действия",
            "topicExplanation": "Сложение и вычитание дробей.",
            "explanation": {
              "startHint": "Сложи единицы, затем десятки.",
              "steps": [
                "Складываем: 2 + 2 = 4.",
                "Ответ: 4."
              ],
              "formula": "2 + 2 = 4"
            },
            "answerType": "SHORT",
            "choices": [],
            "referenceAnswer": "4"
          },
          {
            "id": "t2",
            "number": 9,
            "condition": "Укажите значение выражения.",
            "kesCode": "3.2.1.6",
            "topicTitle": "Квадратные корни",
            "topicExplanation": "Извлечение квадратного корня.",
            "answerType": "MULTIPLE",
            "choices": [
              {"id": "1", "label": "19"},
              {"id": "2", "label": "21"},
              {"id": "3", "label": "24"}
            ],
            "referenceAnswer": "2"
          },
          {
            "id": "t3",
            "number": 7,
            "condition": "Найдите значение выражения.",
            "kesCode": "6.2.2.5",
            "topicTitle": "Тригонометрия",
            "topicExplanation": "Основное тригонометрическое тождество.",
            "answerType": "SHORT",
            "choices": [],
            "referenceAnswer": "0.6"
          },
          {
            "id": "t4",
            "number": 8,
            "condition": "Найдите значение выражения.",
            "kesCode": "5.1.2.3",
            "topicTitle": "Дроби",
            "topicExplanation": "Смешанные числа.",
            "answerType": "SHORT",
            "choices": [],
            "referenceAnswer": "1 1/2"
          }
        ]
    """.trimIndent()

    @Test
    fun `parses tasks from json`() = runTest {
        val repository = MockFipiRepository { sampleJson }
        val tasks = repository.fetchTasks()

        assertEquals(4, tasks.size)
        assertEquals("t1", tasks[0].id)
        assertEquals(AnswerType.SHORT, tasks[0].answerType)
        assertEquals(3, tasks[1].choices.size)
        assertEquals("21", tasks[1].choices[1].label)
        assertEquals("fig-none", tasks[0].conditionImage ?: "fig-none")
    }

    @Test
    fun `per-task explanation is parsed`() = runTest {
        val repository = MockFipiRepository { sampleJson }
        val tasks = repository.fetchTasks()

        val explanation = tasks[0].explanation
        assertNotNull(explanation)
        assertEquals(listOf("Складываем: 2 + 2 = 4.", "Ответ: 4."), explanation!!.steps)
        assertEquals("2 + 2 = 4", explanation.formula)
        assertEquals("Сложи единицы, затем десятки.", explanation.startHint)
        // Задание t2 без explanation — откат на topicExplanation.
        assertNull(tasks[1].explanation)
    }

    @Test
    fun `correct answer is accepted`() = runTest {
        val repository = MockFipiRepository { sampleJson }
        val result = repository.checkAnswer("t1", " 4 ")

        assertEquals(AnswerCheckResult.Correct, result)
    }

    @Test
    fun `decimal comma is normalized`() = runTest {
        val repository = MockFipiRepository { sampleJson }
        val result = repository.checkAnswer("t3", "0,6")

        assertEquals(AnswerCheckResult.Correct, result)
    }

    @Test
    fun `fraction matches decimal reference`() = runTest {
        val repository = MockFipiRepository { sampleJson }
        val result = repository.checkAnswer("t3", "3/5")

        assertEquals(AnswerCheckResult.Correct, result)
    }

    @Test
    fun `mixed number answer matches in any format`() = runTest {
        val repository = MockFipiRepository { sampleJson }

        assertEquals(AnswerCheckResult.Correct, repository.checkAnswer("t4", "1.5"))
        assertEquals(AnswerCheckResult.Correct, repository.checkAnswer("t4", "1,5"))
        assertEquals(AnswerCheckResult.Correct, repository.checkAnswer("t4", "3/2"))
        assertTrue(repository.checkAnswer("t4", "1 2/3") is AnswerCheckResult.Wrong)
    }

    @Test
    fun `wrong answer is rejected`() = runTest {
        val repository = MockFipiRepository { sampleJson }
        val result = repository.checkAnswer("t1", "5")

        assertTrue(result is AnswerCheckResult.Wrong)
    }

    @Test
    fun `unknown task yields failure`() = runTest {
        val repository = MockFipiRepository { sampleJson }
        val result = repository.checkAnswer("nope", "4")

        assertTrue(result is AnswerCheckResult.Failure)
    }
}
