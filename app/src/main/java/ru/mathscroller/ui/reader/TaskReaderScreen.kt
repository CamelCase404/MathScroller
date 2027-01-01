package ru.mathscroller.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun TaskReaderScreen(
    viewModel: TaskReaderViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    val pagerState = rememberPagerState(pageCount = {
        (uiState as? ReaderUiState.Content)?.cards?.size ?: 0
    })

    Scaffold(
        containerColor = colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                        onEvent = viewModel::onEvent,
                    )
                    TopOverlay(
                        currentIndex = pagerState.currentPage,
                        total = state.cards.size,
                        onOpenStats = onOpenStats,
                        onOpenSettings = onOpenSettings,
                    )
                }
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
            onEvent = onEvent,
        )
    }
}

/** Верхняя строка поверх листалки: статистика — слева, позиция — по центру, настройки — справа. */
@Composable
private fun TopOverlay(
    currentIndex: Int,
    total: Int,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onOpenStats) {
            Icon(
                imageVector = Icons.Outlined.Insights,
                contentDescription = "Статистика",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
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
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Настройки",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
