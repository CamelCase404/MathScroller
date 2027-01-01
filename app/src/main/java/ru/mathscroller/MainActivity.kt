package ru.mathscroller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.mathscroller.ui.reader.ReaderUiEvent
import ru.mathscroller.ui.reader.TaskReaderScreen
import ru.mathscroller.ui.reader.TaskReaderViewModel
import ru.mathscroller.ui.reader.TaskReaderViewModelFactory
import ru.mathscroller.ui.theme.MathScrollerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MathScrollerTheme {
                val context = LocalContext.current
                val container = remember {
                    (context.applicationContext as MathScrollerApplication).container
                }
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
                )
            }
        }
    }
}
