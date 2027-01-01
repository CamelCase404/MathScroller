package ru.mathscroller.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.unit.IntSize

/**
 * Единая физика анимаций проекта на MotionScheme Expressive.
 *
 * Пространственные движения (появление ответа, раскрытие разъяснения) —
 * expressive spatial spec с лёгким overshoot. Мелкие эффекты (состояния кнопки,
 * индикаторы) — effects spec без overshoot. Таймеров и delay() в проекте нет.
 */
object AppMotion {

    /** Пространственная физика Material 3 Expressive. */
    val spatial: FiniteAnimationSpec<Float>
        get() = MotionScheme.expressive().defaultSpatialSpec()

    /** Та же физика для расширения/сжатия по высоте (expandVertically и др.). */
    val spatialSize: FiniteAnimationSpec<IntSize>
        get() = MotionScheme.expressive().defaultSpatialSpec()

    /** Эффекты без overshoot: индикаторы, смена состояний. */
    val effects: FiniteAnimationSpec<Float>
        get() = MotionScheme.expressive().defaultEffectsSpec()
}
