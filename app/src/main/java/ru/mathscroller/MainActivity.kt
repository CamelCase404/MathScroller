package ru.mathscroller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Task
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.mathscroller.ui.components.FloatingNavBar
import ru.mathscroller.ui.components.FloatingNavBarTab
import ru.mathscroller.ui.profile.ProfileScreen
import ru.mathscroller.ui.profile.ProfileViewModel
import ru.mathscroller.ui.profile.ProfileViewModelFactory
import ru.mathscroller.ui.reader.ReaderUiEvent
import ru.mathscroller.ui.reader.TaskReaderScreen
import ru.mathscroller.ui.reader.TaskReaderViewModel
import ru.mathscroller.ui.reader.TaskReaderViewModelFactory
import ru.mathscroller.ui.settings.SettingsSheet
import ru.mathscroller.ui.theme.MathScrollerTheme

private const val TAB_TASKS = 0
private const val TAB_PROFILE = 1

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val container = remember {
                (context.applicationContext as MathScrollerApplication).container
            }
            val settings by container.settingsStore.settings.collectAsStateWithLifecycle()
            var showSettings by remember { mutableStateOf(false) }

            MathScrollerTheme(
                themeMode = settings.themeMode,
                appTheme = settings.appTheme,
            ) {
                val readerViewModel: TaskReaderViewModel =
                    viewModel(factory = TaskReaderViewModelFactory(container))
                val profileViewModel: ProfileViewModel =
                    viewModel(factory = ProfileViewModelFactory(container))
                val snackbarHostState = remember { SnackbarHostState() }
                var selectedTab by rememberSaveable { mutableIntStateOf(TAB_TASKS) }
                // Прокрутка ленты: плавающий бар уезжает вниз («режим фокуса»).
                var feedScrolling by remember { mutableStateOf(false) }
                val navTabs = remember {
                    listOf(
                        FloatingNavBarTab(Icons.Outlined.Task, "Задания"),
                        FloatingNavBarTab(Icons.Outlined.Person, "Профиль"),
                    )
                }
                // Состояние вкладок (позиция pager'а, текст ответа) переживает
                // переключение табов: SaveableStateProvider хранит rememberSaveable-состояние.
                val stateHolder = rememberSaveableStateHolder()

                // Видимость клавиатуры: нижняя навигация прячется при вводе ответа,
                // чтобы поле было максимально близко к клавиатуре.
                val density = LocalDensity.current
                val imeInsets = WindowInsets.ime
                val imeVisible by remember(imeInsets) {
                    derivedStateOf { imeInsets.getBottom(density) > 0 }
                }

                LaunchedEffect(readerViewModel) {
                    readerViewModel.uiEvents.collect { event ->
                        when (event) {
                            is ReaderUiEvent.ShowSnackbar ->
                                snackbarHostState.showSnackbar(event.message)
                        }
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        AnimatedVisibility(
                            visible = !imeVisible,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                        ) {
                            FloatingNavBar(
                                tabs = navTabs,
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it },
                                pushedDown = feedScrolling && selectedTab == TAB_TASKS,
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        // Плавная смена вкладок: сдвиг в сторону перехода + затухание.
                        // SaveableStateProvider по-прежнему хранит состояние каждой
                        // вкладки (позицию pager'а, введённый ответ) между переключениями.
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                        (slideOutHorizontally { -it / 4 } + fadeOut())
                                } else {
                                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                                        (slideOutHorizontally { it / 4 } + fadeOut())
                                }
                            },
                            label = "tabs",
                        ) { tab ->
                            val saveableKey = if (tab == TAB_TASKS) "reader" else "profile"
                            stateHolder.SaveableStateProvider(key = saveableKey) {
                                if (tab == TAB_TASKS) {
                                    TaskReaderScreen(
                                        viewModel = readerViewModel,
                                        settings = settings,
                                        onFeedScrollChanged = { feedScrolling = it },
                                        onOpenSettings = { showSettings = true },
                                    )
                                } else {
                                    ProfileScreen(viewModel = profileViewModel)
                                }
                            }
                        }
                    }
                }

                if (showSettings) {
                    SettingsSheet(
                        settingsStore = container.settingsStore,
                        onDismiss = { showSettings = false },
                    )
                }
            }
        }
    }
}
