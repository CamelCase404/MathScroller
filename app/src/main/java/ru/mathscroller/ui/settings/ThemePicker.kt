package ru.mathscroller.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import ru.mathscroller.ui.motion.MotionTokens

/** Превью темы для [ThemePicker]: ключевые роли уже решённой ColorScheme. */
data class ThemePreviewOption(
    val id: String,
    val label: String,
    val primary: Color,
    val surface: Color,
    val container: Color,
    val onSurface: Color,
)

/**
 * Выбор темы: горизонтальная лента превью-карточек. Выбранная — рамка
 * primary и scale 1.05 (spring). Превью показывает ключевые роли палитры,
 * а не «скриншот» экрана.
 */
@Composable
fun ThemePicker(
    themes: List<ThemePreviewOption>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(themes) { theme ->
            val selected = theme.id == selectedId
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.05f else 1f,
                animationSpec = MotionTokens.floatingBar,
                label = "theme-scale",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            ) {
                Box(
                    modifier = Modifier
                        .width(76.dp)
                        .height(96.dp)
                        .clip(shapes.large)
                        .background(theme.surface, shapes.large)
                        .border(
                            width = if (selected) 2.dp else 0.dp,
                            color = if (selected) colorScheme.primary else Color.Transparent,
                            shape = shapes.large,
                        )
                        .clickable { onSelect(theme.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(theme.primary),
                        )
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(theme.container),
                        )
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(theme.onSurface.copy(alpha = 0.45f)),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = theme.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
