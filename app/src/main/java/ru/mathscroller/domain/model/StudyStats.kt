package ru.mathscroller.domain.model

/**
 * Накопленная статистика решения заданий. Чистые данные: вся логика обновления —
 * в [applyCheck] (без Android-зависимостей, тестируется на JVM).
 */
data class StudyStats(
    val checks: Int = 0,
    val correct: Int = 0,
    /** id заданий, решённых верно хотя бы раз. */
    val solvedTaskIds: Set<String> = emptySet(),
    /** Дней подряд с хотя бы одним верным ответом. */
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    /** День последней активности в epoch day (для расчёта стрика). */
    val lastActiveDay: Long? = null,
    /** День (epoch day) → число верных ответов в тот день: кольцо «сегодня» и столбики недели. */
    val activity: Map<Long, Int> = emptyMap(),
) {
    val accuracyPercent: Int
        get() = if (checks == 0) 0 else correct * 100 / checks
}

/**
 * Записывает результат проверки.
 *
 * Правило стрика: активность — только верные ответы. Верный ответ в тот же день
 * стрик не меняет; на следующий день — продлевает; через пропуск — начинает заново.
 * Неверный ответ увеличивает счётчик проверок, но стрик не обнуляет и не продлевает.
 */
fun applyCheck(stats: StudyStats, taskId: String, correct: Boolean, todayEpochDay: Long): StudyStats {
    val checks = stats.checks + 1
    val correctCount = stats.correct + if (correct) 1 else 0
    val solved = if (correct) stats.solvedTaskIds + taskId else stats.solvedTaskIds

    if (!correct) {
        return stats.copy(checks = checks, correct = correctCount, solvedTaskIds = solved)
    }

    val streak = when (stats.lastActiveDay) {
        todayEpochDay -> stats.streakDays
        todayEpochDay - 1 -> stats.streakDays + 1
        else -> 1
    }
    // Дневная активность растёт только от верных ответов (правило стрика).
    val activity = stats.activity +
        (todayEpochDay to (stats.activity[todayEpochDay] ?: 0) + 1)
    return stats.copy(
        checks = checks,
        correct = correctCount,
        solvedTaskIds = solved,
        streakDays = streak,
        bestStreakDays = maxOf(stats.bestStreakDays, streak),
        lastActiveDay = todayEpochDay,
        activity = activity,
    )
}
