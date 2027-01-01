# MathScroller

TikTok-подобная вертикальная листалка заданий ЕГЭ по профильной математике.
Kotlin · Jetpack Compose · Material 3 (Expressive) · UDF/MVI.

## Стек

| Компонент                       | Версия                                                                               |
| ------------------------------- | ------------------------------------------------------------------------------------ |
| Gradle                          | 9.9.4 (wrapper)                                                                      |
| AGP                             | 9.5.3 (встроенная поддержка Kotlin — плагин `org.jetbrains.kotlin.android` не нужен) |
| Kotlin                          | 2.5.0                                                                                |
| Compose BOM                     | 2026.12.00 (Compose 1.13.1, Material3 1.5.0)                                         |
| compileSdk / targetSdk / minSdk | 37 (minor 2) / 36 / 26                                                               |
| Coil                            | 3.7.0 (`coil3.compose.AsyncImage`)                                                   |
| Jsoup                           | 1.24.1 (скелет живого парсера)                                                       |
| kotlinx.serialization           | 1.13.0                                                                               |

## Архитектура

```
domain/          модели (Task, AnswerCheckResult, AnswerType) + интерфейс FipiRepository
data/
  mock/          MockFipiRepository — задания из assets/tasks.json (демо-источник)
  fipi/          HtmlFipiRepository — скелет парсинга ege.fipi.ru/bank/ + solve.php
di/              AppContainer — ручная DI-контейнер; выбор источника через BuildConfig.USE_LIVE_PARSER
ui/
  theme/         Color (dynamic + fallback), Type (шкала M3), Motion (AppMotion), Theme
  reader/        ReaderUiState (sealed), TaskReaderViewModel, TaskReaderScreen, TaskCard
  reader/components/  KatexView — рендер формул
```

**UDF/MVI:** UI не имеет мутабельных полей. `TaskReaderViewModel` отдаёт
`StateFlow<ReaderUiState>` (`Loading | Content | Error`) и одноразовые события
(`SharedFlow<ReaderUiEvent>` → Snackbar). Действия пользователя — sealed `ReaderEvent`.

**FipiRepository** — единственная точка контакта с источником данных:

```kotlin
interface FipiRepository {
    suspend fun fetchTasks(): List<Task>
    suspend fun checkAnswer(taskId: String, rawAnswer: String): AnswerCheckResult
}
```

Замена источника (mock ↔ парсер ↔ любой другой) не затрагивает domain и UI.
Живой парсер ФИПИ отключён флагом `BuildConfig.USE_LIVE_PARSER=false`: банк
ege.fipi.ru отдаёт задания через AJAX, а формулы часто изображениями, поэтому
разбор разметки вынесен в отдельную итерацию (`HtmlFipiRepository`, TODO-метки).
Проверка ответа в живом источнике — POST на `solve.php` (неофициальный эндпоинт).

## Дизайн (Material You, без слопа)

- **Цвет:** `dynamicLightColorScheme`/`dynamicDarkColorScheme` на Android 12+,
  baseline-схемы M3 как fallback. Роли дисциплинированы: `primary` — только
  акцентное действие («Проверить»), фон карточек — `surfaceVariant`, текст —
  `onSurface`/`onSurfaceVariant`. Никаких случайных цветов и градиентов.
- **Типографика:** строго шкала M3. Условие — `bodyLarge`, ответ — `titleMedium`;
  числовой ввод и правильный ответ — моноширинный шрифт (`AnswerTypography`).
- **Формы и отступы:** карточка — `shapes.extraLarge`, внутренние отступы по
  сетке 4/8dp, `shadowElevation = 0` (без «пузырьковых» теней).
- **Snackbar** вместо Toast; ошибки сети — баннер + Snackbar.

## Анимации (только spring, никаких delay())

- `VerticalPager` + `PagerDefaults.flingBehavior(pagerState, PagerSnapDistance.atMost(1))` —
  за один свайп нельзя пролистнуть больше одного задания.
- `AppMotion.spatial` / `AppMotion.spatialSize` — `MotionScheme.expressive().defaultSpatialSpec()`
  (пространственные движения, лёгкий overshoot): появление результата проверки
  (`AnimatedVisibility` + `expandVertically`), раскрытие разъяснения.
- `AppMotion.effects` — `defaultEffectsSpec()` без overshoot: индикаторы, смена состояний.
- **Жест, не таймер:** раскрытие «Разъяснения темы» управляется свайпом вверх по
  ручке карточки через `Animatable` + `spring()`: прогресс жеста ведёт `Animatable`,
  порог 0.5 переключает `AnimatedVisibility`, отпускание доводит spring-анимацией.
  WebView с формулами не потребляет касания (`FormulaWebView.onTouchEvent = false`),
  поэтому свайпы всегда остаются у pager.

## Формулы

`KatexView` рендерит условие через **KaTeX v0.19.8**, лежащий в `assets/katex`
(полностью офлайн): делиметры `\( ... \)` и `\[ ... \]`, поддержка MathML —
нативная для Chromium WebView. Высота WebView сообщается из JS
(`document.body.scrollHeight`) и встраивается в поток Compose.
Альтернатива (MathView/Markwon) не использована: в Maven Central нет
мандатной Android-библиотеки MathView, а KaTeX даёт точный рендер без сети.
Изображения условий (график/чертёж) грузятся Coil из `assets/images`.

## Данные

`assets/tasks.json` — 10 демо-заданий профильного уровня (LaTeX-условия, КЭС,
разъяснения темы, эталонные ответы; одно задание с выбором вариантов и одно —
с рисунком). Для `AnswerType.MULTIPLE` `referenceAnswer` содержит id варианта.
Mock-проверка ответа нормализует ввод (пробелы, десятичная запятая, регистр).

## Сборка и запуск

Требуется JDK 17+ и Android SDK (платформа `android-37.2`, build-tools 37.0.0):

```bash
./gradlew assembleDebug         # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease       # R8 + shrinkResources: app/build/outputs/apk/release/app-release-unsigned.apk
./gradlew testDebugUnitTest     # юнит-тесты (репозиторий + ViewModel)
./gradlew installDebug          # установка на подключённое устройство/эмулятор
```

`local.properties` содержит `sdk.dir` (в .gitignore).

## Тесты

- `MockFipiRepositoryTest` — парсинг JSON, проверка/отклонение ответа,
  нормализация десятичной запятой, неизвестное задание.
- `TaskReaderViewModelTest` — Loading→Content, Error при сбое загрузки,
  обновление состояния карточки, пустой ответ не отправляется,
  полный цикл проверки, выбор варианта.

## Известные ограничения / следующие шаги

1. `HtmlFipiRepository` — скелет: нужен разбор AJAX-разметки банка ФИПИ и
   интеграция `solve.php` (реализация за TODO-метками).
2. UI-прогон на устройстве не выполнялся (в окружении нет эмулялятора/KVM).
3. При росте проекта ручной DI (`AppContainer`) заменяется на Hilt — точка
   связки одна (`TaskReaderViewModelFactory`).
4. Release-сборка собирается с R8 и `shrinkResources` (~2.4 МБ без подписи);
   подпись релиза (`signingConfig`) не настроена.
