package ru.mathscroller.domain.model

sealed interface AnswerCheckResult {
    data object Correct : AnswerCheckResult

    data class Wrong(val hint: String? = null) : AnswerCheckResult

    data class Failure(val message: String) : AnswerCheckResult
}
