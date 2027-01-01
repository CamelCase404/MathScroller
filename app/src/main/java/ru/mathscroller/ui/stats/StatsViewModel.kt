package ru.mathscroller.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.mathscroller.di.AppContainer
import ru.mathscroller.domain.model.StudyStats
import ru.mathscroller.domain.model.Task
import ru.mathscroller.domain.repository.FipiRepository
import ru.mathscroller.domain.repository.StatsRepository

class StatsViewModel(
    repository: FipiRepository,
    private val statsRepository: StatsRepository,
) : ViewModel() {

    data class TopicProgress(val title: String, val total: Int, val solved: Int)

    val stats: StateFlow<StudyStats> = statsRepository.stats

    private val _topics = MutableStateFlow<List<TopicProgress>>(emptyList())
    val topics: StateFlow<List<TopicProgress>> = _topics.asStateFlow()

    private var tasks: List<Task> = emptyList()

    init {
        viewModelScope.launch {
            tasks = runCatching { repository.fetchTasks() }.getOrDefault(emptyList())
            // Пересчёт по темам — на каждое изменение статистики (решение/сброс).
            stats.collect { recomputeTopics() }
        }
    }

    fun reset() {
        viewModelScope.launch { statsRepository.reset() }
    }

    private fun recomputeTopics() {
        val solved = stats.value.solvedTaskIds
        _topics.value = tasks
            .groupBy { it.topicTitle }
            .map { (title, group) ->
                TopicProgress(
                    title = title,
                    total = group.size,
                    solved = group.count { it.id in solved },
                )
            }
            .sortedBy { it.title }
    }
}

class StatsViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(StatsViewModel::class.java)) {
            "Неизвестный ViewModel: ${modelClass.name}"
        }

        @Suppress("UNCHECKED_CAST")
        return StatsViewModel(container.fipiRepository, container.statsRepository) as T
    }
}
