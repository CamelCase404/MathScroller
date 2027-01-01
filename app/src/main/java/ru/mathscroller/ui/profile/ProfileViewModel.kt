package ru.mathscroller.ui.profile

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
import ru.mathscroller.domain.repository.ProfileRepository
import ru.mathscroller.domain.repository.StatsRepository

/** Прогресс по одной теме: сколько заданий решено из общего числа. */
data class TopicProgress(val title: String, val total: Int, val solved: Int)

/**
 * Чистая агрегация для экрана профиля: группирует задания по темам и считает
 * решённые. Без Android-зависимостей — тестируется на JVM.
 */
fun buildTopicProgress(tasks: List<Task>, solvedIds: Set<String>): List<TopicProgress> =
    tasks
        .groupBy { it.topicTitle }
        .map { (title, group) ->
            TopicProgress(
                title = title,
                total = group.size,
                solved = group.count { it.id in solvedIds },
            )
        }
        .sortedBy { it.title }

class ProfileViewModel(
    repository: FipiRepository,
    private val statsRepository: StatsRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    val stats: StateFlow<StudyStats> = statsRepository.stats

    val name: StateFlow<String> = profileRepository.name

    private val _topics = MutableStateFlow<List<TopicProgress>>(emptyList())
    val topics: StateFlow<List<TopicProgress>> = _topics.asStateFlow()

    private var tasks: List<Task> = emptyList()

    init {
        viewModelScope.launch {
            tasks = runCatching { repository.fetchTasks() }.getOrDefault(emptyList())
            // Пересчёт по темам — на каждое изменение статистики (решение/сброс).
            statsRepository.stats.collect { recomputeTopics() }
        }
    }

    fun reset() {
        viewModelScope.launch { statsRepository.reset() }
    }

    fun setName(name: String) {
        viewModelScope.launch { profileRepository.setName(name) }
    }

    private fun recomputeTopics() {
        _topics.value = buildTopicProgress(tasks, stats.value.solvedTaskIds)
    }
}

class ProfileViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            "Неизвестная ViewModel: ${modelClass.name}"
        }

        @Suppress("UNCHECKED_CAST")
        return ProfileViewModel(
            container.fipiRepository,
            container.statsRepository,
            container.profileRepository,
        ) as T
    }
}
