package ru.mathscroller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Task
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
                dynamicColor = settings.dynamicColor,
                accentId = settings.accentId,
            ) {
                val readerViewModel: TaskReaderViewModel =
                    viewModel(factory = TaskReaderViewModelFactory(container))
                val profileViewModel: ProfileViewModel =
                    viewModel(factory = ProfileViewModelFactory(container))
                val snackbarHostState = remember { SnackbarHostState() }
                var selectedTab by rememberSaveable { mutableIntStateOf(TAB_TASKS) }
                // Состояние вкладок (позиция pager'а, текст ответа) переживает
                // переключение табов: SaveableStateProvider хранит rememberSaveable-состояние.
                val stateHolder = rememberSaveableStateHolder()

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
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == TAB_TASKS,
                                onClick = { selectedTab = TAB_TASKS },
                                icon = { Icon(Icons.Outlined.Task, contentDescription = null) },
                                label = { Text("Задания") },
                            )
                            NavigationBarItem(
                                selected = selectedTab == TAB_PROFILE,
                                onClick = { selectedTab = TAB_PROFILE },
                                icon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                label = { Text("Профиль") },
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        stateHolder.SaveableStateProvider(key = "reader") {
                            if (selectedTab == TAB_TASKS) {
                                TaskReaderScreen(
                                    viewModel = readerViewModel,
                                    onOpenSettings = { showSettings = true },
                                )
                            }
                        }
                        stateHolder.SaveableStateProvider(key = "profile") {
                            if (selectedTab == TAB_PROFILE) {
                                ProfileScreen(viewModel = profileViewModel)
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
