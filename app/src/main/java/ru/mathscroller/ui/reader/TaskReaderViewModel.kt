package ru.mathscroller.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.mathscroller.di.AppContainer
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.AnswerType
import ru.mathscroller.domain.repository.FipiRepository
import ru.mathscroller.domain.repository.StatsRepository

class TaskReaderViewModel(
    private val repository: FipiRepository,
    private val statsRepository: StatsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _uiEvents = MutableSharedFlow<ReaderUiEvent>(extraBufferCapacity = 1)
    val uiEvents: SharedFlow<ReaderUiEvent> = _uiEvents.asSharedFlow()

    init {
        loadTasks()
    }

    fun onEvent(event: ReaderEvent) {
        when (event) {
            is ReaderEvent.ChoiceSelected -> updateCard(event.taskId) {
                it.copy(selectedChoiceId = event.choiceId)
            }

            is ReaderEvent.CheckClicked -> checkAnswer(event.taskId, event.textAnswer)
        }
    }

    fun retry() {
        _uiState.value = ReaderUiState.Loading
        loadTasks()
    }

    private fun loadTasks() {
        viewModelScope.launch {
            runCatching { repository.fetchTasks() }
                .onSuccess { tasks ->
                    _uiState.value = if (tasks.isEmpty()) {
                        ReaderUiState.Error("Источник данных вернул пустой список заданий")
                    } else {
                        ReaderUiState.Content(
                            cards = tasks.map { TaskCardUi(it, TaskCardState(taskId = it.id)) },
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.value = ReaderUiState.Error(
                        throwable.message ?: "Не удалось загрузить задания",
                    )
                }
        }
    }

    private fun checkAnswer(taskId: String, textAnswer: String) {
        val card = currentCard(taskId) ?: return
        // Для MULTIPLE ответ — выбранный вариант (живёт в состоянии ViewModel),
        // для SHORT — текст из локального поля ввода.
        val rawAnswer = if (card.task.answerType == AnswerType.MULTIPLE) {
            card.state.selectedChoiceId.orEmpty()
        } else {
            textAnswer
        }
        if (rawAnswer.isBlank()) return

        updateCard(taskId) { it.copy(checkState = CheckState.Checking) }
        viewModelScope.launch {
            val checkState = runCatching { repository.checkAnswer(taskId, rawAnswer) }
                .fold(
                    onSuccess = { CheckState.Verified(it) },
                    onFailure = {
                        CheckState.Verified(
                            AnswerCheckResult.Failure(it.message ?: "Ошибка проверки ответа"),
                        )
                    },
                )
            updateCard(taskId) { it.copy(checkState = checkState) }

            val result = (checkState as? CheckState.Verified)?.result
            when (result) {
                is AnswerCheckResult.Correct -> statsRepository.recordCheck(taskId, correct = true)
                is AnswerCheckResult.Wrong -> statsRepository.recordCheck(taskId, correct = false)
                // Failure — сбой сети/проверки: в статистику не идёт.
                else -> Unit
            }
            if (result is AnswerCheckResult.Failure) {
                _uiEvents.tryEmit(ReaderUiEvent.ShowSnackbar(result.message))
            }
        }
    }

    private fun currentCard(taskId: String): TaskCardUi? =
        (_uiState.value as? ReaderUiState.Content)
            ?.cards
            ?.firstOrNull { it.state.taskId == taskId }

    private fun updateCard(taskId: String, transform: (TaskCardState) -> TaskCardState) {
        _uiState.update { state ->
            if (state !is ReaderUiState.Content) return@update state
            state.copy(
                cards = state.cards.map { card ->
                    if (card.state.taskId == taskId) {
                        card.copy(state = transform(card.state))
                    } else {
                        card
                    }
                },
            )
        }
    }
}

class TaskReaderViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(TaskReaderViewModel::class.java)) {
            "Неизвестный ViewModel: ${modelClass.name}"
        }

        @Suppress("UNCHECKED_CAST")
        return TaskReaderViewModel(container.fipiRepository, container.statsRepository) as T
    }
}
