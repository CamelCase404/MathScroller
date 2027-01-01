package ru.mathscroller.di

import android.content.Context
import ru.mathscroller.BuildConfig
import ru.mathscroller.data.fipi.HtmlFipiRepository
import ru.mathscroller.data.mock.MockFipiRepository
import ru.mathscroller.data.profile.DataStoreProfileRepository
import ru.mathscroller.data.settings.DataStoreSettingsStore
import ru.mathscroller.data.stats.DataStoreStatsRepository
import ru.mathscroller.domain.repository.FipiRepository
import ru.mathscroller.domain.repository.ProfileRepository
import ru.mathscroller.domain.repository.StatsRepository
import ru.mathscroller.ui.settings.SettingsStore

/**
 * Ручной DI-контейнер. Источник данных заменяется флагом [BuildConfig.USE_LIVE_PARSER]
 * или подменой реализации [FipiRepository] — domain и UI-слой об этом не знают.
 */
class AppContainer(context: Context) {

    val fipiRepository: FipiRepository by lazy {
        if (BuildConfig.USE_LIVE_PARSER) {
            HtmlFipiRepository()
        } else {
            MockFipiRepository {
                context.assets.open(TASKS_ASSET).bufferedReader().use { it.readText() }
            }
        }
    }

    val statsRepository: StatsRepository by lazy {
        DataStoreStatsRepository(context)
    }

    val profileRepository: ProfileRepository by lazy {
        DataStoreProfileRepository(context)
    }

    val settingsStore: SettingsStore by lazy {
        DataStoreSettingsStore(context)
    }

    private companion object {
        const val TASKS_ASSET = "tasks.json"
    }
}
