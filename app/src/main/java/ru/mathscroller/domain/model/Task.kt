package ru.mathscroller.domain.model

enum class AnswerType {
    /** Краткий ответ: число или дробь, ввод с клавиатуры. */
    SHORT,

    /** Выбор варианта из списка. */
    MULTIPLE,
}

data class ChoiceOption(
    val id: String,
    val label: String,
)

/**
 * Разбор конкретного задания для прогрессивных подсказок трёх уровней:
 *  1. [startHint] — «С чего начать» (одна-две строки);
 *  2. [formula] — формула/теорема (LaTeX);
 *  3. [steps] — полное решение по шагам (обычный текст).
 */
data class TaskExplanation(
    val steps: List<String>,
    val formula: String? = null,
    val startHint: String? = null,
)

data class Task(
    val id: String,
    val number: Int,
    /** Текст условия с LaTeX-вставками в делимитерах \( ... \) и \[ ... \]. */
    val condition: String,
    /** Имя файла изображения-графика в assets/images или null. */
    val conditionImage: String?,
    val kesCode: String,
    val topicTitle: String,
    val topicExplanation: String,
    /** Пошаговый разбор задания; null — UI откатывается к topicExplanation. */
    val explanation: TaskExplanation? = null,
    val answerType: AnswerType,
    val choices: List<ChoiceOption>,
    /**
     * Эталонный ответ. Для [AnswerType.SHORT] — текст ответа;
     * для [AnswerType.MULTIPLE] — id правильного варианта.
     * Используется mock-репозиторием; живой источник проверяет через solve.php.
     */
    val referenceAnswer: String,
)
