package ru.mathscroller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.mathscroller.ui.reader.ReaderUiEvent
import ru.mathscroller.ui.reader.TaskReaderScreen
import ru.mathscroller.ui.reader.TaskReaderViewModel
import ru.mathscroller.ui.reader.TaskReaderViewModelFactory
import ru.mathscroller.ui.settings.SettingsSheet
import ru.mathscroller.ui.stats.StatsSheet
import ru.mathscroller.ui.stats.StatsViewModel
import ru.mathscroller.ui.stats.StatsViewModelFactory
import ru.mathscroller.ui.theme.MathScrollerTheme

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
            var showStats by remember { mutableStateOf(false) }

            MathScrollerTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                accentId = settings.accentId,
            ) {
                val viewModel: TaskReaderViewModel =
                    viewModel(factory = TaskReaderViewModelFactory(container))
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(viewModel) {
                    viewModel.uiEvents.collect { event ->
                        when (event) {
                            is ReaderUiEvent.ShowSnackbar ->
                                snackbarHostState.showSnackbar(event.message)
                        }
                    }
                }

                TaskReaderScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    onOpenStats = { showStats = true },
                    onOpenSettings = { showSettings = true },
                )

                if (showSettings) {
                    SettingsSheet(
                        settingsStore = container.settingsStore,
                        onDismiss = { showSettings = false },
                    )
                }

                if (showStats) {
                    val statsViewModel: StatsViewModel =
                        viewModel(factory = StatsViewModelFactory(container))
                    StatsSheet(
                        viewModel = statsViewModel,
                        onDismiss = { showStats = false },
                    )
                }
            }
        }
    }
}
