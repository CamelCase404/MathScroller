package ru.mathscroller.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.mathscroller.ui.settings.AppSettings
import kotlin.math.abs

/**
 * Экран-листалка заданий. Внешний Scaffold (нижняя навигация и Snackbar) живёт
 * в MainActivity — здесь только контент листалки и верхняя панель поверх неё.
 */
@Composable
fun TaskReaderScreen(
    viewModel: TaskReaderViewModel,
    settings: AppSettings,
    onFeedScrollChanged: (Boolean) -> Unit = {},
    onOpenSettings: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(pageCount = {
        (uiState as? ReaderUiState.Content)?.cards?.size ?: 0
    })

    // Состояние прокрутки ленты — для плавающего нижнего бара (режим фокуса).
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect(onFeedScrollChanged)
    }

    // imePadding: с открытой клавиатурой контент поднимается над ней
    // (анимация синхронна с клавиатурой). На API < 35 работает adjustResize
    // из манифеста — инсет клавиатуры тогда равен нулю, двойного отступа нет.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        when (val state = uiState) {
            ReaderUiState.Loading -> LoadingContent()

            is ReaderUiState.Error -> ErrorContent(
                message = state.message,
                onRetry = viewModel::retry,
            )

            is ReaderUiState.Content -> {
                ReaderPager(
                    cards = state.cards,
                    pagerState = pagerState,
                    settings = settings,
                    onEvent = viewModel::onEvent,
                )
                TopOverlay(
                    currentIndex = pagerState.currentPage,
                    total = state.cards.size,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

/**
 * TikTok-листалка: VerticalPager со снапом максимум на одну страницу —
 * за один свайп нельзя пролистнуть три задания сразу.
 */
@Composable
private fun ReaderPager(
    cards: List<TaskCardUi>,
    pagerState: PagerState,
    settings: AppSettings,
    onEvent: (ReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    VerticalPager(
        modifier = modifier.fillMaxSize(),
        state = pagerState,
        // Снап максимум на одну страницу: за один свайп не пролистываются три задания.
        flingBehavior = PagerDefaults.flingBehavior(pagerState, PagerSnapDistance.atMost(1)),
        contentPadding = PaddingValues(top = 56.dp, bottom = 16.dp),
        beyondViewportPageCount = 1,
    ) { page ->
        TaskCard(
            card = cards[page],
            settings = settings,
            onEvent = onEvent,
            // Соседние карточки уменьшаются и тускнеют — глубина в стиле TikTok.
            // Чтение pagerState — строго внутри draw-фазы graphicsLayer: при
            // прокрутке перерисовывается только слой, карточка НЕ рекомпозиится
            // (иначе WebView и поле ответа дёргаются на каждом кадре скролла).
            modifier = Modifier.graphicsLayer {
                val pageOffset =
                    pagerState.currentPage - page + pagerState.currentPageOffsetFraction
                val distance = abs(pageOffset).coerceAtMost(1f)
                val scale = 1f - 0.06f * distance
                scaleX = scale
                scaleY = scale
                alpha = 1f - 0.35f * distance
            },
        )
    }
}

/**
 * Верхняя строка поверх листалки: позиция — строго по центру экрана,
 * настройки — справа. Статистика переехала на вкладку «Профиль».
 */
@Composable
private fun TopOverlay(
    currentIndex: Int,
    total: Int,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    // Направление слайда зависит от того, куда свайпнули.
                    if (targetState > initialState) {
                        slideInVertically { it } togetherWith slideOutVertically { -it }
                    } else {
                        slideInVertically { -it } togetherWith slideOutVertically { it }
                    }
                },
                label = "position-indicator",
            ) { index ->
                PositionIndicator(
                    currentIndex = index,
                    total = total,
                )
            }
        }
        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Настройки",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PositionIndicator(
    currentIndex: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        color = colorScheme.surfaceContainer,
        contentColor = colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = "Задание ${currentIndex + 1} из $total",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Не удалось загрузить задания",
            style = MaterialTheme.typography.titleLarge,
            color = colorScheme.onSurface,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        FilledTonalButton(
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text("Повторить")
        }
    }
}
