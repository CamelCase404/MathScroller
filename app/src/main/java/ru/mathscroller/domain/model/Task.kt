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
    val answerType: AnswerType,
    val choices: List<ChoiceOption>,
    /**
     * Эталонный ответ. Для [AnswerType.SHORT] — текст ответа;
     * для [AnswerType.MULTIPLE] — id правильного варианта.
     * Используется mock-репозиторием; живой источник проверяет через solve.php.
     */
    val referenceAnswer: String,
)
