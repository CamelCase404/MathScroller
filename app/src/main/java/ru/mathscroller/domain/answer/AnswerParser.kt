package ru.mathscroller.domain.answer

import java.math.BigDecimal
import java.math.MathContext

/**
 * Разбор пользовательского ответа ЕГЭ: целые, десятичные (запятая или точка),
 * простые дроби («1/2») и смешанные числа («1 1/2», знак — перед всем числом).
 *
 * Сравнение — численное, а не строковое: «1/2», «0.5» и « 0,50 » — один ответ.
 */
object AnswerParser {

    private val mathContext = MathContext.DECIMAL64

    /** Возвращает число из строки либо null, если строка не является числом. */
    fun parse(raw: String): BigDecimal? {
        val body = raw.trim().replace(',', '.').replace('−', '-')
        if (body.isEmpty()) return null

        var sign = BigDecimal.ONE
        var unsigned = body
        if (unsigned.startsWith("-")) {
            sign = -BigDecimal.ONE
            unsigned = unsigned.substring(1)
        }
        if (unsigned.isEmpty()) return null

        val parts = unsigned.split(" ").filter { it.isNotEmpty() }
        if (parts.size > 2) return null

        val whole = if (parts.size == 2) parseDecimal(parts[0]) ?: return null else BigDecimal.ZERO
        val fraction = parseFraction(parts.last()) ?: return null

        return sign.multiply(whole.add(fraction, mathContext))
    }

    /**
     * Ответы совпадают, если оба числа и равны численно.
     * Если эталон не число (нечего сравнивать численно) — сравнение строк после нормализации.
     */
    fun answersMatch(userAnswer: String, referenceAnswer: String): Boolean {
        val user = parse(userAnswer)
        val reference = parse(referenceAnswer)
        return if (user != null && reference != null) {
            user.compareTo(reference) == 0
        } else {
            normalize(userAnswer) == normalize(referenceAnswer)
        }
    }

    private fun parseFraction(value: String): BigDecimal? {
        if ('/' !in value) return parseDecimal(value)
        val halves = value.split("/")
        if (halves.size != 2) return null
        val numerator = parseDecimal(halves[0].trim()) ?: return null
        val denominator = parseDecimal(halves[1].trim()) ?: return null
        if (denominator.signum() == 0) return null
        return numerator.divide(denominator, mathContext)
    }

    private fun parseDecimal(value: String): BigDecimal? =
        value.toBigDecimalOrNull()

    private fun normalize(value: String): String =
        value.trim().replace(',', '.').lowercase()
}
