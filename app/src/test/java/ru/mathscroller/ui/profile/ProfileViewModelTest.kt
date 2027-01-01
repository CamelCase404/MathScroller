package ru.mathscroller.ui.profile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.AnswerType
import ru.mathscroller.domain.model.StudyStats
import ru.mathscroller.domain.model.Task
import ru.mathscroller.domain.model.applyCheck
import ru.mathscroller.domain.repository.FipiRepository
import ru.mathscroller.domain.repository.ProfileRepository
import ru.mathscroller.domain.repository.StatsRepository

private fun task(
    id: String,
    topicTitle: String = "Тема",
) = Task(
    id = id,
    number = 1,
    condition = "Условие",
    conditionImage = null,
    kesCode = "1.0.0.0",
    topicTitle = topicTitle,
    topicExplanation = "Пояснение.",
    answerType = AnswerType.SHORT,
    choices = emptyList(),
    referenceAnswer = "4",
)

private class FakeTaskRepository(
    private val tasks: List<Task>,
) : FipiRepository {
    override suspend fun fetchTasks(): List<Task> = tasks

    override suspend fun checkAnswer(taskId: String, rawAnswer: String): AnswerCheckResult =
        AnswerCheckResult.Correct
}

private class FakeStatsRepository : StatsRepository {
    private val _stats = MutableStateFlow(StudyStats())
    override val stats: StateFlow<StudyStats> = _stats.asStateFlow()

    override suspend fun recordCheck(taskId: String, correct: Boolean) {
        _stats.value = applyCheck(_stats.value, taskId, correct, todayEpochDay = 0L)
    }

    override suspend fun reset() {
        _stats.value = StudyStats()
    }
}

private class FakeProfileRepository : ProfileRepository {
    private val _name = MutableStateFlow("")
    override val name: StateFlow<String> = _name.asStateFlow()

    override suspend fun setName(name: String) {
        _name.value = name
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @Test
    fun `topics aggregate tasks and solved counts`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val statsRepository = FakeStatsRepository()
            val viewModel = ProfileViewModel(
                FakeTaskRepository(
                    listOf(
                        task("t1", "Корни"),
                        task("t2", "Корни"),
                        task("t3", "Дроби"),
                    ),
                ),
                statsRepository,
                FakeProfileRepository(),
            )
            advanceUntilIdle()

            statsRepository.recordCheck("t2", correct = true)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    TopicProgress("Дроби", total = 1, solved = 0),
                    TopicProgress("Корни", total = 2, solved = 1),
                ),
                viewModel.topics.value,
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `reset clears solved counts`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val statsRepository = FakeStatsRepository()
            val viewModel = ProfileViewModel(
                FakeTaskRepository(listOf(task("t1", "Корни"))),
                statsRepository,
                FakeProfileRepository(),
            )
            advanceUntilIdle()

            statsRepository.recordCheck("t1", correct = true)
            advanceUntilIdle()
            assertEquals(1, viewModel.topics.value.single().solved)

            viewModel.reset()
            advanceUntilIdle()

            assertEquals(0, viewModel.stats.value.solvedTaskIds.size)
            assertEquals(0, viewModel.topics.value.single().solved)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `name change is stored in profile repository`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val profileRepository = FakeProfileRepository()
            val viewModel = ProfileViewModel(
                FakeTaskRepository(emptyList()),
                FakeStatsRepository(),
                profileRepository,
            )
            advanceUntilIdle()

            viewModel.setName("Иван")
            advanceUntilIdle()

            assertEquals("Иван", viewModel.name.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `buildTopicProgress groups, counts and sorts by title`() {
        val topics = buildTopicProgress(
            listOf(task("t1", "B"), task("t2", "A"), task("t3", "A")),
            solvedIds = setOf("t2"),
        )

        assertEquals(
            listOf(
                TopicProgress("A", total = 2, solved = 1),
                TopicProgress("B", total = 1, solved = 0),
            ),
            topics,
        )
    }
}
