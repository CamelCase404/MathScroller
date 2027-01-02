package ru.mathscroller.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

/**
 * Единая motion-система приложения: все экраны берут спеки отсюда,
 * локальных tween(300) нет.
 *
 * Разделение ролей (Material 3 Expressive):
 *  - пространственные движения (карточки, раскрытия, бар) — spring с лёгким
 *    overshoot;
 *  - эффекты (цвет, альфа, тень) — spring с dampingRatio = 1.0, без overshoot.
 *
 * Задокументированные исключения из правила «spring без delay()/tween»:
 *  - stagger-цепочки (шаги решения, столбики графиков): delay [STAGGER_STEP_MS];
 *  - [themeCrossfade]: смена темы — tween 200 мс, overshoot здесь не нужен.
 */
object MotionTokens {

    // --- Пространственные (expressive, overshoot) ---

    /** Снап карточек и жестовых состояний. */
    val cardSnap: SpringSpec<Float> = spring(dampingRatio = 0.75f, stiffness = 400f)

    /** Появление ответа и результатов проверки. */
    val answerReveal: SpringSpec<Float> = spring(dampingRatio = 0.6f, stiffness = 300f)

    /** Плавающий бар: выезд/возврат, индикатор вкладки. */
    val floatingBar: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 500f)

    /** Тот же снап бара для смещений в Dp (animateDpAsState). */
    val floatingBarDp: SpringSpec<Dp> = spring(dampingRatio = 0.85f, stiffness = 500f)

    /** Прогресс-кольца, шкалы, графики — без перелёта. */
    val charts: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 200f)

    /** Заполнение кольц и радиальных шкал: лёгкий отскок (спека п. 4). */
    val ringSweep: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 300f)

    /** Pop иконок (закладка, выбор вкладки): выраженный overshoot. */
    val iconPop: SpringSpec<Float> = spring(dampingRatio = 0.5f, stiffness = 300f)

    /** Тот же снап для расширения/сжатия по высоте (expandVertically). */
    val revealSize: FiniteAnimationSpec<IntSize> = spring(dampingRatio = 0.75f, stiffness = 400f)

    // --- Эффектные (standard, dampingRatio = 1.0, без overshoot) ---

    /** Цвет, альфа, тень, состояния кнопок. */
    val effects: FiniteAnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 350f)

    /** Тот же эффект для цветовых анимаций (animateColorAsState). */
    val effectsColor: SpringSpec<Color> = spring(dampingRatio = 1f, stiffness = 350f)

    /** Кроссфейд смены темы — единственное место с tween (см. шапку). */
    val themeCrossfade: FiniteAnimationSpec<Float> = tween(durationMillis = 200)

    /** Шаг stagger-цепочек (шаги решения, столбики недели). */
    const val STAGGER_STEP_MS = 60
}
