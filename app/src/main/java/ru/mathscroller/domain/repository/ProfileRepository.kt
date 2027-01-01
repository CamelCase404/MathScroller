package ru.mathscroller.domain.repository

import kotlinx.coroutines.flow.StateFlow

/** Профиль пользователя: данные, независимые от статистики занятий. */
interface ProfileRepository {
    /** Имя пользователя. Пустая строка — имя не задано. */
    val name: StateFlow<String>

    suspend fun setName(name: String)
}
