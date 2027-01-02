# QWEN.md — контекст проекта для агентов

## Что это

**MathScroller** — Android-приложение: TikTok-подобная вертикальная листалка
заданий ЕГЭ по профильной математике. История — в git, всё описано в
`README.md` (там же архитектура, дизайн-решения, известные ограничения).
Читай README первым — он подробнее этого файла.

## Ключевые факты

- Стек: Kotlin 2.5.0, Compose (BOM 2026.12.00), Material 3 Expressive,
  AGP 9.5.3 (Kotlin-плагин не нужен — встроенная поддержка AGP).
- compileSdk 37 (minor 2), minSdk 26, targetSdk 36, JDK 17.
- Архитектура UDF/MVI: `TaskReaderViewModel` → `StateFlow<ReaderUiState>` +
  одноразовые события через `SharedFlow`. Источник данных за интерфейсом
  `FipiRepository`; сейчас активен `MockFipiRepository` (assets/tasks.json).
- `HtmlFipiRepository` (живой парсер ФИПИ) — скелет с TODO, выключен флагом
  `BuildConfig.USE_LIVE_PARSER=false`. Не «чинить» без явного запроса.
- Формулы: KaTeX в `assets/katex`, рендер через WebView (`KatexView`),
  высота сообщается из JS (мост `MathScrollerHeight` после renderMathInElement
    - запасной `onPageFinished`). WebView не потребляет касания — свайпы у pager.
- Release: R8 + shrinkResources включены (см. `app/proguard-rules.pro`);
  подпись настроена с v0.1.0 (`release.jks` в корне, пароли в `local.properties`).

## Как проверять

```bash
./gradlew testDebugUnitTest   # юнит-тесты: репозиторий, парсер, статистика, ViewModel
./gradlew assembleDebug       # debug APK
./gradlew assembleRelease     # R8-прогон + подпись
```

Эмулятора/KVM в окружении нет — UI-прогон на устройстве невозможен.

## Правила игры

- Стиль кода и дизайн-конвенции — в README (M3-роли цветов, spring-анимации
  без delay(), типографика строго по шкале M3). Не нарушать. Исключения:
  typewriter-разбор (текстовый эффект, time-driven tween) — см. план ниже.
- Не включать живой парсер ФИПИ и не трогать `USE_LIVE_PARSER` без запроса.
- Следующие шаги (по README): живой парсер, Hilt при росте. Подпись релиза — ✅.

## План доработок — записано 2027-01-02 (чек-лист «что доделать»)

Приоритет сверху вниз. Все пункты — по запросу пользователя (приложение
«сыроватое»; нужно больше плавности, функций и красивый разбор задания).

**Статус 2027-01-02:** пп. 1–5 и основной объём редизайн-спеки реализованы
(кроме UI-проверки на устройстве — эмулятора нет). Собран подписанный
`MathScroller-v0.3.0.apk` (versionCode 3) в корне репозитория, юнит-тесты
зелёные. Остатки спеки — в конце файла.

### 1. Переделать разъяснение полностью (главное) — ✅ готово

- [x] Модель: `Task.explanation: TaskExplanation(steps, formula)` + `TaskDto` +
      `toDomain()` + тест `per-task explanation is parsed`; `explanation`
      заполнен для всех 10 заданий в `assets/tasks.json`.
- [x] UI: `ExplanationContent` в `TaskCard.kt` — «Разбор задания N», шаги с
      круглыми номерами (`secondaryContainer`), формула KaTeX после шагов,
      ответ-пилюля `tertiaryContainer`, футер «Тема: …». Жест/тап по ручке
      сохранены. Если `explanation == null` — откат на старый формат.
- [x] Эффект «плавной печати»: `TypewriterSteps` — time-driven `Animatable` +
      `tween(LinearEasing)`, ~24 мс/символ, шаги по очереди. Текст печатается,
      формулы появляются сразу (выбран вариант B: шаги без LaTeX, формула —
      отдельный блок). Записано: это текстовый эффект, не motion-задержка.
- [x] `topicExplanation` — футер «Тема» + fallback для источников без разбора.

### 2. Клавиатура: поле ответа выезжает вверх — ✅ код готов, проверить на устройстве

- [x] `Modifier.imePadding()` на контенте листалки (`TaskReaderScreen`),
      анимация синхронна с клавиатурой. На API < 35 работает adjustResize —
      двойного отступа нет (инсет тогда нулевой).
- [x] Условие+картинка в `weight(1f)`-контейнере: при клавиатуре сжимается
      условие, поле ответа и кнопка «Проверить» всегда видны.
- [x] Нижняя навигация прячется при открытой клавиатуре (`AnimatedVisibility` +
      `derivedStateOf` по `WindowInsets.ime` в `MainActivity`).
- [ ] Проверить на устройстве: дробь «1 1/2» видна целиком; кнопка под пальцем.

### 3. Баг: иногда варианты ответа и поля не прогружаются — ✅ причина устранена, проверить

- [x] Главная причина найдена: при клавиатуре карточка переполнялась и низ
      (варианты/поле) обрезался — исправлено `weight(1f)`-контейнером условия.
- [x] `KatexView`: высота сообщается из JS сразу после `renderMathInElement`
      (`@JavascriptInterface`-мост `MathScrollerHeight`, post в main thread),
      `onPageFinished` — запасной путь. В `proguard-rules.pro` добавлен keep для
      `@JavascriptInterface` (иначе R8 сломает мост в release).
- [ ] Воспроизвести/проверить на устройстве быстрые свайпы.

### 4. Плавные эффекты и переходы — ✅ частично

- [x] TikTok-переходы: scale (до −6%) и альфа (до −35%) соседних страниц по
      `pagerState.currentPageOffsetFraction` через `graphicsLayer`.
- [x] Чипы вариантов: плавное перетекание цвета (`animateColorAsState`).
- [x] Вкладки «Задания/Профиль»: `AnimatedContent` (сдвиг + fade).
- [ ] Press-state кнопки «Проверить» — не сделано.

### 5. Больше функций в настройках — ✅ готово (3 из 5)

- [x] Размер текста условия (`TextScale` SMALL/NORMAL/LARGE → `fontPx` в CSS
      `KatexView`).
- [x] Хаптик-отклик при выборе варианта и проверке (`LocalHapticFeedback`).
- [x] Автопроверка по ImeAction.Done (`keyboardActions.onDone`).
- [ ] Поведение разъяснения (авто-open после проверки) — не сделано.
- [x] «Сбросить прогресс» — уже есть в профиле с подтверждением, не дублируем.

### Редизайн-спека от 2027-01-02 — ✅ основной объём реализован (в v0.3.0)

Спека motion-редизайна (полный текст — в истории чата). Что готово:

- [x] `ui/motion/MotionTokens.kt` — единая motion-система: spring-спеки
      (cardSnap 0.75/400, answerReveal 0.6/300, floatingBar 0.85/500,
      charts 1.0/200, ringSweep 0.8/300, iconPop 0.5/300), эффекты
      dampingRatio=1.0; stagger 60 мс — задокументированное исключение с
      delay(). Старый `AppMotion` удалён, TaskCard мигрирован.
- [x] Темы: `ThemePresets` + `AppTheme` (12 тем: DYNAMIC/AMOLED + 10 seed-
      пресетов) + `TonalPalette` (генератор tonal-палитры из seed через OKLab,
      без material-color-utilities). Выбор хранится в `AppSettings`
      (DataStore «app_settings», ключ `app_theme`). Color.kt с акцентами
      удалён; SettingsSheet: ThemePicker (LazyRow превью, scale 1.05).
      Уровни контраста — отложены.
- [x] `ui/components/FloatingNavBar.kt` — плавающий бар 64dp, radius 28,
      blur на API 31+ (Modifier.blur; backdrop blur в Compose недоступен —
      полупрозрачный surface 0.82/0.92), spring-индикатор вкладки, сжатие до
      70% при свайпе ленты («режим фокуса», Driving — `pagerState
.isScrollInProgress` через колбэк `onFeedScrollChanged`). Пока 2 вкладки
      (Задания/Профиль): экрана «Ошибки» нет; настройки — шестерёнка в ридере.
- [x] Прогрессивные подсказки 3 уровней (`HintSection` в TaskCard):
      1/3 «С чего начать» → ModalBottomSheet, 2/3 формула (KatexView в листе),
      3/3 полное решение in-place (stagger-шаги 60 мс + формула + ответ-пилюля + футер темы). Иконки ступеней Lightbulb → Functions → MenuBook через
      AnimatedContent. Данные: `TaskExplanation.startHint` + tasks.json (10/10).
      Typewriter-разбор заменён на stagger-шаги по спеке.
- [x] `ui/profile/StatsGraphs.kt` — TodayRing (SweepGradient primary→tertiary,
      spring 0.8/300, animateIntAsState), StreakPulse (pulse 1→1.05→1, свечение
      при ≥7 — имитация концентрическими кругами), AccuracyGauge (полуокружность + деления + стрелка), WeekBars (stagger + spring, тап → счёт дня).
      Данные: `StudyStats.activity` (день → верные ответы, DataStore
      «activity» set «day:count») + тесты. Heatmap и «слабые темы-чипы» — не деланы.
- [x] Анти-слоп (частично): глифы «✓/✕/!/▾» в TaskCard заменены на Icon
      (CheckCircle/Close/Error); ручка «▾» удалена вместе с жестом.
- [ ] Осталось по спеке: 4-я вкладка «Ошибки»/настройки-как-вкладка; Nested
      ScrollConnection для profil-списка; закладка/двойной тап/«звёздочка»;
      «Пожаловаться/Похожие»; skeleton/Empty/Offline-состояния; кроссфейд смены
      темы (токен `themeCrossfade` готов, не подключён); Slider-размер шрифта
      (сейчас segmented); раскрывающиеся секции настроек; press-state кнопки.
- [ ] UI-поведение редизайна (бар, темы, подсказки, графики) проверить на устройстве.

### Фидбек-раунд 2 от 2027-01-02 — ✅ готово (в том же APK v0.3.0)

Правки по первой ручной проверке:

- [x] Плавность листания: чтение `pagerState` перенесено в draw-фазу
      `graphicsLayer` (`TaskReaderScreen.ReaderPager`) — карточки больше не
      рекомпозируются на каждом кадре скролла (была главная причина дёрганности).
- [x] Карточка: условие + картинка + подсказка центрируются по вертикали
      (`Box(weight(1f), contentAlignment = Center)`).
- [x] Подсказка — инлайн под текстом задания, без модальных окон: пилюля-
      триггер с ручкой; свайп вверх — открыть, свайп вниз — закрыть, тап —
      следующая ступень; контент выезжает (expandVertically + slideInVertically)
      и кроссфейдится между ступенями. `ModalBottomSheet` из карточки убран.
- [x] FloatingNavBar: ниже (64→56dp), индикатор компактнее, амплитуда выезда
      мягче (96→72dp, scale 0.7→0.85) — «как в Telegram».
- [x] Профиль компактнее: TodayRing 88dp, StreakPulse 44dp, вместо большой
      шкалы точности — `AccuracyRing` 64dp + текст; WeekBars 96→64dp;
      карточки с `animateContentSize()`.
- [x] Темы — компактные чипы (FlowRow): мини-кольцо прогресса 22dp + название +
      счёт n/m; все темы на виду, ничего не урезано; доля анимируется spring.
- Пересобран подписанный `MathScroller-v0.3.0.apk` (тот же versionCode 3).
