package ru.mathscroller.ui.reader

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import ru.mathscroller.domain.model.Task
import ru.mathscroller.domain.repository.FipiRepository

private fun task(id: String = "t1") = Task(
    id = id,
    number = 1,
    condition = "Условие",
    conditionImage = null,
    kesCode = "2.2.1.8",
    topicTitle = "Тема",
    topicExplanation = "Пояснение.",
    answerType = AnswerType.SHORT,
    choices = emptyList(),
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

@OptIn(ExperimentalCoroutinesApi::class)
class TaskReaderViewModelTest {

    @Test
    fun `loading state is replaced by content`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = TaskReaderViewModel(FakeRepository())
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
    fun `answer changes update card state`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = TaskReaderViewModel(FakeRepository())
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.AnswerChanged("t1", "42"))

            assertEquals("42", contentCard(viewModel, "t1").state.answerInput)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `check with empty answer does nothing`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeRepository()
            val viewModel = TaskReaderViewModel(repository)
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.CheckClicked("t1"))
            advanceUntilIdle()

            assertEquals(0, repository.checkCalls)
            assertEquals(CheckState.Idle, contentCard(viewModel, "t1").state.checkState)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `check flow ends in verified result`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeRepository(checkResult = AnswerCheckResult.Correct)
            val viewModel = TaskReaderViewModel(repository)
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.AnswerChanged("t1", " 4 "))
            viewModel.onEvent(ReaderEvent.CheckClicked("t1"))
            advanceUntilIdle()

            assertEquals(1, repository.checkCalls)
            assertEquals(" 4 ", repository.lastRawAnswer)

            val checkState = contentCard(viewModel, "t1").state.checkState
            assertTrue(checkState is CheckState.Verified)
            assertEquals(AnswerCheckResult.Correct, (checkState as CheckState.Verified).result)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `choice selection is sent as answer`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeRepository()
            val viewModel = TaskReaderViewModel(repository)
            advanceUntilIdle()

            viewModel.onEvent(ReaderEvent.ChoiceSelected("t1", "2"))
            viewModel.onEvent(ReaderEvent.CheckClicked("t1"))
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
