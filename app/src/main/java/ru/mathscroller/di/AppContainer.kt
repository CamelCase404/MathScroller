package ru.mathscroller.di

import android.content.Context
import ru.mathscroller.BuildConfig
import ru.mathscroller.data.fipi.HtmlFipiRepository
import ru.mathscroller.data.mock.MockFipiRepository
import ru.mathscroller.domain.repository.FipiRepository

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

    private companion object {
        const val TASKS_ASSET = "tasks.json"
    }
}
