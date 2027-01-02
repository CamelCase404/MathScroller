package ru.mathscroller.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import ru.mathscroller.ui.motion.MotionTokens

/** Вкладка плавающего нижнего бара. */
data class FloatingNavBarTab(
    val icon: ImageVector,
    val label: String,
)

/**
 * Плавающий нижний бар в духе Telegram: скругления 28dp, полупрозрачный
 * surfaceContainer (с blur на Android 12+), spring-индикатор вкладки.
 *
 * Поведение при прокрутке ленты ([pushedDown]): бар мягко уезжает вниз и
 * слегка сжимается («режим фокуса»), по остановке прокрутки пружинно
 * возвращается. Экран-владелец ленты передаёт состояние прокрутки pager'а.
 *
 * Примечание: RenderEffect размывает собственный фон-слой бара — backdrop
 * blur в Compose недоступен, его роль играет полупрозрачный surface.
 */
@Composable
fun FloatingNavBar(
    tabs: List<FloatingNavBarTab>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    pushedDown: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val barShape = RoundedCornerShape(28.dp)
    val blurAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // Выезд вниз + мягкий режим фокуса (85% ширины) при прокрутке ленты —
    // сдержанная амплитуда, чтобы движение читалось как плавное, а не дёрганое.
    val offsetY by animateDpAsState(
        targetValue = if (pushedDown) 72.dp else 0.dp,
        animationSpec = MotionTokens.floatingBarDp,
        label = "bar-offset",
    )
    val focusScale by animateFloatAsState(
        targetValue = if (pushedDown) 0.85f else 1f,
        animationSpec = MotionTokens.floatingBar,
        label = "bar-focus-scale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp)
            .navigationBarsPadding()
            .graphicsLayer {
                translationY = with(density) { offsetY.toPx() }
                scaleX = focusScale
                scaleY = focusScale
            },
    ) {
        // Фон: полупрозрачный surfaceContainer; на API 31+ — blur слоя
        // (Modifier.blur ниже API 31 — no-op, роль фолбэка — альфа 0.92).
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(barShape)
                .background(
                    colorScheme.surfaceContainer.copy(
                        alpha = if (blurAvailable) 0.82f else 0.92f,
                    ),
                )
                .then(if (blurAvailable) Modifier.blur(24.dp) else Modifier),
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(56.dp)) {
            val slotWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedTab,
                animationSpec = MotionTokens.floatingBarDp,
                label = "indicator-offset",
            )
            val indicatorWidth = (slotWidth - 16.dp).coerceAtLeast(48.dp)

            // Скользящий индикатор активной вкладки.
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 5.dp)
                    .size(width = indicatorWidth, height = 46.dp)
                    .graphicsLayer {
                        translationX = with(density) { (indicatorOffset + 8.dp).toPx() }
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(colorScheme.secondaryContainer),
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.15f else 1f,
                        animationSpec = MotionTokens.iconPop,
                        label = "tab-icon-scale",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            colorScheme.onSecondaryContainer
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        animationSpec = MotionTokens.effectsColor,
                        label = "tab-content-color",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = interactionSource,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabSelected(index)
                                },
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                        )
                    }
                }
            }
        }
    }
}
