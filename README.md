<div align="center">

# 📐 MathScroller

**Вертикальная листалка заданий ЕГЭ по профильной математике — в стиле TikTok.**

Листаешь задачи свайпом, проверяешь ответ, читаешь разъяснение.
Формулы рендерятся офлайн через KaTeX, всё работает без интернета.

[![Release](https://img.shields.io/github/v/release/CamelCase404/MathScroller?style=flat-square&color=brightgreen)](https://github.com/CamelCase404/MathScroller/releases)
![Downloads](https://img.shields.io/github/downloads/CamelCase404/MathScroller/total?style=flat-square)
![minSdk](https://img.shields.io/badge/minSdk-26%20%28Android%208.0%29-brightgreen?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?style=flat-square&logo=kotlin)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-M3%20Expressive-4285F4?style=flat-square&logo=jetpackcompose)

### [⬇️ Скачать APK — v0.2.0 (~2.6 МБ)](https://github.com/CamelCase404/MathScroller/releases/latest/download/MathScroller-v0.2.0.apk)

[Все релизы](https://github.com/CamelCase404/MathScroller/releases) · [Инструкция по установке](#установка)

</div>

---

## Установка

1. Скачайте [MathScroller-v0.2.0.apk](https://github.com/CamelCase404/MathScroller/releases/latest/download/MathScroller-v0.2.0.apk) (кнопка выше).
2. Откройте файл на телефоне. Если система спросит разрешение — **«Установить из неизвестных источников»** → разрешите для браузера/файлового менеджера.
3. Готово — приложение работает полностью офлайн.

> Требуется Android 8.0+ (minSdk 26). Сборка подписана (APK Signature Scheme v2).

## Что умеет

- 📱 **Вертикальный pager** — за один свайп не больше одного задания (TikTok-жест).
- ✅ **Проверка ответа** — числовой ввод и выбор варианта; нормализация запятой/пробелов/регистра; дроби («1/2») и смешанные числа («1 1/2») сравниваются численно.
- 📖 **Разъяснение темы** — раскрывается свайпом вверх по ручке карточки (жест, не таймер).
- 👤 **Профиль** — аватар с инициалом, имя и статистика занятий; нижняя навигация «Задания» / «Профиль».
- 📊 **Статистика** — решено/точность/стрик/рекорд и прогресс по темам; сохраняется между запусками (DataStore).
- 🎛 **Настройки** — светлая/тёмная тема, динамические цвета Material You, пресеты акцентов.
- 🧮 **Формулы** — KaTeX v0.19.8 прямо в приложении (`assets/katex`), ноль сетевых запросов.
- 🎨 **Material You** — динамические цвета на Android 12+, строгая типографика M3, spring-анимации.
- 📦 **10 демо-заданий** профильного уровня из `assets/tasks.json` (LaTeX, КЭС, картинки).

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
domain/          модели (Task, StudyStats, AnswerCheckResult, AnswerType) + интерфейс FipiRepository
                 разбор ответа (AnswerParser: дроби, смешанные числа, запятая)
data/
  mock/          MockFipiRepository — задания из assets/tasks.json (демо-источник)
  fipi/          HtmlFipiRepository — скелет парсинга ege.fipi.ru/bank/ + solve.php
  stats/         DataStoreStatsRepository — статистика занятий (DataStore «study_stats»)
  profile/       DataStoreProfileRepository — имя пользователя (DataStore «user_profile»)
  settings/      DataStoreSettingsStore — настройки оформления (DataStore «app_settings»)
di/              AppContainer — ручная DI-контейнер; выбор источника через BuildConfig.USE_LIVE_PARSER
ui/
  theme/         Color (dynamic + fallback + пресеты акцентов), Type (шкала M3), Motion (AppMotion), Theme
  reader/        ReaderUiState (sealed), TaskReaderViewModel, TaskReaderScreen, TaskCard
  reader/components/  KatexView — рендер формул
  profile/       ProfileViewModel, ProfileScreen — аватар, имя, статистика по темам
  settings/      SettingsStore, SettingsSheet — тема, динамические цвета, акцент
```

**UDF/MVI:** UI не имеет мутабельных полей. `TaskReaderViewModel` отдаёт
`StateFlow<ReaderUiState>` (`Loading | Content | Error`) и одноразовые события
(`SharedFlow<ReaderUiEvent>` → Snackbar). Действия пользователя — sealed `ReaderEvent`.
Нижняя навигация (`NavigationBar`) переключает вкладки «Задания» и «Профиль»;
состояние вкладок (позиция pager'а, введённый ответ) сохраняется через
`rememberSaveableStateHolder`, поэтому переключение табов ничего не сбрасывает.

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

## Сборка из исходников

Требуется JDK 17+ и Android SDK (платформа `android-37.2`, build-tools 37.0.0):

```bash
./gradlew assembleDebug         # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease       # R8 + shrinkResources + подпись: app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest     # юнит-тесты (репозиторий + ViewModel)
./gradlew installDebug          # установка на подключённое устройство/эмулятор
```

`local.properties` содержит `sdk.dir` и пароли подписи (в .gitignore).
Подпись релиза: `release.jks` в корне репозитория (тоже в .gitignore),
alias и пароли — ключи `RELEASE_*` в `local.properties`. Без `release.jks`
сборка release собирается без подписи.

## Тесты

- `MockFipiRepositoryTest` — парсинг JSON, проверка/отклонение ответа,
  нормализация запятой, неизвестное задание.
- `AnswerParserTest` — целые, десятичные (запятая/точка), дроби, смешанные
  числа, некорректный ввод, численное сравнение.
- `StudyStatsTest` — логика стрика (тот же день, подряд, пропуск), точность.
- `TaskReaderViewModelTest` — Loading→Content, Error при сбое загрузки,
  обновление состояния карточки, пустой ответ не отправляется,
  полный цикл проверки, выбор варианта, запись в статистику.
- `ProfileViewModelTest` — агрегация статистики по темам, сброс прогресса,
  сохранение имени.

## Дорожная карта

1. `HtmlFipiRepository` — живой парсер банка ФИПИ (разбор AJAX-разметки + `solve.php`, реализация за TODO-метками).
2. Подпись релиза — ✅ готово (с v0.1.0).
3. Профиль: аватар и имя — ✅ готово (v0.2.0). Дальше — достижения и бейджи за серии.
4. При росте проекта ручной DI (`AppContainer`) заменяется на Hilt — точек связки несколько (`TaskReaderViewModelFactory`, `ProfileViewModelFactory`).
