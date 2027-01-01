package ru.mathscroller.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.mathscroller.di.AppContainer
import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.repository.FipiRepository

class TaskReaderViewModel(private val repository: FipiRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _uiEvents = MutableSharedFlow<ReaderUiEvent>(extraBufferCapacity = 1)
    val uiEvents: SharedFlow<ReaderUiEvent> = _uiEvents.asSharedFlow()

    init {
        loadTasks()
    }

    fun onEvent(event: ReaderEvent) {
        when (event) {
            is ReaderEvent.AnswerChanged -> updateCard(event.taskId) {
                it.copy(answerInput = event.value)
            }

            is ReaderEvent.ChoiceSelected -> updateCard(event.taskId) {
                it.copy(selectedChoiceId = event.choiceId)
            }

            is ReaderEvent.CheckClicked -> checkAnswer(event.taskId)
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

    private fun checkAnswer(taskId: String) {
        val rawAnswer = currentCard(taskId)?.state?.resolvedAnswer().orEmpty()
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

            val failure = (checkState as? CheckState.Verified)?.result as? AnswerCheckResult.Failure
            if (failure != null) {
                _uiEvents.tryEmit(ReaderUiEvent.ShowSnackbar(failure.message))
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
        return TaskReaderViewModel(container.fipiRepository) as T
    }
}
