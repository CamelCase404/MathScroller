package ru.mathscroller

import android.app.Application
import ru.mathscroller.di.AppContainer

class MathScrollerApplication : Application() {

    /** Ручной DI-контейнер; при росте проекта заменяется на Hilt без изменений в domain/UI. */
    val container: AppContainer by lazy { AppContainer(this) }
}
