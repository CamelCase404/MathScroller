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
  высота сообщается из JS. WebView не потребляет касания — свайпы у pager.
- Release: R8 + shrinkResources включены (см. `app/proguard-rules.pro`);
  подпись не настроена.

## Как проверять

```bash
./gradlew testDebugUnitTest   # 11 юнит-тестов: mock-репозиторий + ViewModel
./gradlew assembleDebug       # debug APK
./gradlew assembleRelease     # R8-прогон
```

Эмулятора/KVM в окружении нет — UI-прогон на устройстве невозможен.

## Правила игры

- Стиль кода и дизайн-конвенции — в README (M3-роли цветов, spring-анимации
  без delay(), типографика строго по шкале M3). Не нарушать.
- Не включать живой парсер ФИПИ и не трогать `USE_LIVE_PARSER` без запроса.
- Следующие шаги (по README): живой парсер, подпись релиза, Hilt при росте.
