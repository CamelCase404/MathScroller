package ru.mathscroller.ui.reader

import ru.mathscroller.domain.model.AnswerCheckResult
import ru.mathscroller.domain.model.Task

/**
 * Состояние экрана-листалки (UDF: UI только отображает это состояние).
 * Мутабельных полей в UI-слое нет.
 */
sealed interface ReaderUiState {
    data object Loading : ReaderUiState

    data class Content(val cards: List<TaskCardUi>) : ReaderUiState

    data class Error(val message: String) : ReaderUiState
}

data class TaskCardUi(
    val task: Task,
    val state: TaskCardState,
)

data class TaskCardState(
    val taskId: String,
    val selectedChoiceId: String? = null,
    val checkState: CheckState = CheckState.Idle,
)

sealed interface CheckState {
    data object Idle : CheckState
    data object Checking : CheckState
    data class Verified(val result: AnswerCheckResult) : CheckState
}

/**
 * Действия пользователя: UI → ViewModel.
 *
 * Ввод текста ответа намеренно НЕ проходит через ViewModel: каждое нажатие клавиши
 * роняло StateFlow и перерисовывало экран (лагали при наборе). Поле ответа живёт
 * в локальном rememberSaveable-состоянии карточки и передаётся одним событием
 * [CheckClicked] в момент проверки.
 */
sealed interface ReaderEvent {
    data class ChoiceSelected(val taskId: String, val choiceId: String) : ReaderEvent
    data class CheckClicked(val taskId: String, val textAnswer: String) : ReaderEvent
}

/** Одноразовые эффекты: только Snackbar, никаких Toast. */
sealed interface ReaderUiEvent {
    data class ShowSnackbar(val message: String) : ReaderUiEvent
}
