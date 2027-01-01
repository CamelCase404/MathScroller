package ru.mathscroller.ui.reader

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.AnswerType
import ru.mathscroller.domain.model.ChoiceOption
import ru.mathscroller.domain.model.StudyStats
import ru.mathscroller.domain.model.Task
import ru.mathscroller.domain.model.applyCheck
import ru.mathscroller.domain.repository.FipiRepository
import ru.mathscroller.domain.repository.StatsRepository

private fun task(
    id: String = "t1",
    answerType: AnswerType = AnswerType.SHORT,
    choices: List<ChoiceOption> = emptyList(),
) = Task(
    id = id,
    number = 1,
    condition = "Условие",
    conditionImage = null,
    kesCode = "2.2.1.8",
    topicTitle = "Тема",
    topicExplanation = "Пояснение.",
    answerType = answerType,
    choices = choices,
    referenceAnswer = "4",
)

private class FakeRepository(
    private val tasks: List<Task> = listOf(task()),
    private val checkResult: AnswerCheckResult = AnswerCheckResult.Correct,
    private val fetchError: Throwable? = null,
) : FipiRepository {
    var checkCalls = 0
        private set
    var lastRawAnswer: String? = null
        private set

    override suspend fun fetchTasks(): List<Task> {
        fetchError?.let { throw it }
        return tasks
    }

    override suspend fun checkAnswer(taskId: String, rawAnswer: String): AnswerCheckResult {
        checkCalls += 1
        lastRawAnswer = rawAnswer
        return checkResult
    }
}

private class FakeStatsRepository : StatsRepository {
    val recorded = mutableListOf<Pair<String, Boolean>>()

    private val _stats = MutableStateFlow(StudyStats())
    override val stats = _stats.asStateFlow()

    override suspend fun recordCheck(taskId: String, correct: Boolean) {
        recorded += taskId to correct
        _stats.value = applyCheck(_stats.value, taskId, correct, todayEpochDay = 0L)
    }

    override suspend fun reset() {
        _stats.value = StudyStats()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TaskReaderViewModelTest {

    @Test
    fun `loading state is replaced by content`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = TaskReaderViewModel(FakeRepository(), FakeStatsRepository())
            assertEquals(ReaderUiState.Loading, viewModel.uiState.value)

            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state is ReaderUiState.Content)
            assertEquals(1, (state as ReaderUiState.Content).cards.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `fetch failure produces error state`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = TaskReaderViewModel(
                FakeRepository(fetchError = IllegalStateException("нет сети")),
                FakeStatsRepository(),
            )
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state is ReaderUiState.Error)
            assertEquals("нет сети", (state as ReaderUiState.Error).message)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `check with empty answer does nothing`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeRepository()
            val statsRepository = FakeStatsRepository()
            val viewModel = TaskReaderViewModel(repository, statsRepository)
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.CheckClicked("t1", "   "))
            advanceUntilIdle()

            assertEquals(0, repository.checkCalls)
            assertEquals(CheckState.Idle, contentCard(viewModel, "t1").state.checkState)
            assertTrue(statsRepository.recorded.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `check flow ends in verified result and records stats`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeRepository(checkResult = AnswerCheckResult.Correct)
            val statsRepository = FakeStatsRepository()
            val viewModel = TaskReaderViewModel(repository, statsRepository)
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.CheckClicked("t1", " 4 "))
            advanceUntilIdle()

            assertEquals(1, repository.checkCalls)
            assertEquals(" 4 ", repository.lastRawAnswer)

            val checkState = contentCard(viewModel, "t1").state.checkState
            assertTrue(checkState is CheckState.Verified)
            assertEquals(AnswerCheckResult.Correct, (checkState as CheckState.Verified).result)
            assertEquals(listOf("t1" to true), statsRepository.recorded)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `wrong answer is recorded as incorrect in stats`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeRepository(checkResult = AnswerCheckResult.Wrong())
            val statsRepository = FakeStatsRepository()
            val viewModel = TaskReaderViewModel(repository, statsRepository)
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.CheckClicked("t1", "5"))
            advanceUntilIdle()

            assertEquals(listOf("t1" to false), statsRepository.recorded)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `failure check is not recorded in stats`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeRepository(
                checkResult = AnswerCheckResult.Failure("solve.php недоступен"),
            )
            val statsRepository = FakeStatsRepository()
            val viewModel = TaskReaderViewModel(repository, statsRepository)
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.CheckClicked("t1", "4"))
            advanceUntilIdle()

            assertTrue(statsRepository.recorded.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `multiple choice answer is taken from selection`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val multipleTask = task(
                id = "t9",
                answerType = AnswerType.MULTIPLE,
                choices = listOf(ChoiceOption("1", "19"), ChoiceOption("2", "21")),
            )
            val repository = FakeRepository(tasks = listOf(multipleTask))
            val viewModel = TaskReaderViewModel(repository, FakeStatsRepository())
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.ChoiceSelected("t9", "2"))
            viewModel.onEvent(ReaderEvent.CheckClicked("t9", ""))
            advanceUntilIdle()

            assertEquals("2", repository.lastRawAnswer)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun contentCard(viewModel: TaskReaderViewModel, taskId: String): TaskCardUi {
        val state = viewModel.uiState.value as ReaderUiState.Content
        return state.cards.first { it.state.taskId == taskId }
    }
}
