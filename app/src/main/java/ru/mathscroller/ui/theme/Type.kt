package ru.mathscroller.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Типографика строго по шкале Material 3:
 * условие задачи — bodyLarge, ответ — titleMedium.
 * Остальные роли наследуют дефолты M3.
 */
val AppTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
)

/** Моноширинный вариант titleMedium — для числовых ответов. */
val AnswerTypography: TextStyle =
    AppTypography.titleMedium.copy(fontFamily = FontFamily.Monospace)
