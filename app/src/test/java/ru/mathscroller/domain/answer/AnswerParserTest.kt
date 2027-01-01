package ru.mathscroller.domain.answer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AnswerParserTest {

    private fun parseValue(raw: String): BigDecimal? = AnswerParser.parse(raw)

    @Test
    fun `integer is parsed`() {
        assertEquals(BigDecimal("4"), parseValue("4"))
        assertEquals(BigDecimal("-12"), parseValue("-12"))
    }

    @Test
    fun `decimal with comma and dot is parsed`() {
        assertEquals(BigDecimal("0.5"), parseValue("0,5"))
        assertEquals(BigDecimal("0.5"), parseValue("0.5"))
        assertEquals(BigDecimal("3.25"), parseValue(" 3.25 "))
    }

    @Test
    fun `simple fraction is parsed`() {
        assertEquals(BigDecimal("0.5"), parseValue("1/2"))
        assertEquals(BigDecimal("-0.75"), parseValue("-3/4"))
    }

    @Test
    fun `mixed number is parsed`() {
        assertEquals(BigDecimal("1.5"), parseValue("1 1/2"))
        assertEquals(BigDecimal("-1.5"), parseValue("-1 1/2"))
        assertEquals(BigDecimal("2.25"), parseValue("2 1/4"))
    }

    @Test
    fun `invalid input yields null`() {
        assertNull(parseValue(""))
        assertNull(parseValue("   "))
        assertNull(parseValue("abc"))
        assertNull(parseValue("1/0"))
        assertNull(parseValue("1 2 3"))
        assertNull(parseValue("/2"))
        assertNull(parseValue("1/"))
    }

    @Test
    fun `answersMatch compares numerically`() {
        assertTrue(AnswerParser.answersMatch("1/2", "0.5"))
        assertTrue(AnswerParser.answersMatch(" 4 ", "4"))
        assertTrue(AnswerParser.answersMatch("1 1/2", "1.5"))
        assertTrue(AnswerParser.answersMatch("0,60", "3/5"))
        assertFalse(AnswerParser.answersMatch("5", "4"))
        assertFalse(AnswerParser.answersMatch("1/3", "0.34"))
    }

    @Test
    fun `non-numeric reference falls back to normalized string compare`() {
        assertTrue(AnswerParser.answersMatch("Ответ", "ответ"))
        assertFalse(AnswerParser.answersMatch("Ответ", "вопрос"))
    }
}
