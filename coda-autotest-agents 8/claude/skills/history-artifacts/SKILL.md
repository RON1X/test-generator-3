---
name: history-artifacts
description: Формат промежуточных артефактов в .claude/history/ — именование папки, структура locators.md, scenarios.md, summary.md. Применяй при сохранении результатов работы любого агента.
---

# History Artifacts

Любой запуск мульти-агентной системы генерирует папку в `.claude/history/` с артефактами работы.

## Именование папки

Формат: `dd.mm.yyyy_HH-mm_<kebab-slug>`

Где `<kebab-slug>` — короткое описание задачи на английском, 2-5 слов через `-`:

Примеры:
```
.claude/history/22.04.2026_14-30_locators-login-page/
.claude/history/22.04.2026_15-12_full-cycle-experiments/
.claude/history/22.04.2026_16-45_extend-strategies-tests/
.claude/history/22.04.2026_17-00_scenarios-only-onboarding/
```

Генерация slug:
- "Собери локаторы со страницы логина" → `locators-login-page`
- "Полный цикл для модуля экспериментов" → `full-cycle-experiments`
- "Догенерируй тесты для StrategiesTest" → `extend-strategies-tests`
- "Проанализируй требования по онбордингу" → `scenarios-only-onboarding`

Двоеточие в часах — недопустимо (Windows FS). Только `HH-mm`.

## Состав папки

Что реально присутствует — зависит от вызванных агентов:

```
.claude/history/22.04.2026_15-12_full-cycle-experiments/
├── locators.json                            — сырой вывод сборщика (если был page-analyzer)
├── locators.md                              — от page-analyzer
├── scenarios.md                             — от requirements-analyzer
├── generated/                               — от test-generator
│   ├── ExperimentsPage.java
│   ├── ExperimentsTest.java
│   └── testdata_additions.md
├── review.md                                — от test-reviewer (если был запущен)
├── screenshots/                             — скриншоты падений (если были)
│   └── SC-005_failure.png
└── summary.md                               — от оркестратора, всегда присутствует
```

Для частичных запусков:

```
.claude/history/22.04.2026_14-30_locators-login-page/
├── locators.json
├── locators.md
└── summary.md
```

## Формат locators.md

См. инструкции агента `page-analyzer`. Ключевые разделы:
- Шапка (URL, дата, источник)
- Сводка (всего/надёжных/хрупких)
- Критические замечания (отсутствие data-testid и т.п.)
- Таблицы элементов по типам (Inputs / Buttons / Links / Selects / ...)
- Рекомендации
- **Готовый Java-блок** `private final SelenideElement ...` для копирования в Page Object

## Формат scenarios.md

См. инструкции агента `requirements-analyzer`. Ключевые разделы:
- Шапка (источник Confluence, дата, ссылка на locators.md)
- Сводка (количество по типам и приоритетам)
- Покрытие требований (таблица требование → сценарии)
- Сценарии в формате SC-XXX с Given/When/Then
- Требует внимания

## Формат summary.md

**Всегда** создаётся оркестратором в конце любого запуска.

```markdown
# Summary: <краткое описание задачи>

**Дата:** <dd.mm.yyyy HH:mm>
**Исходный запрос:** <цитата запроса пользователя>
**Использованные агенты:** page-analyzer, requirements-analyzer, test-generator

## Что сделано

- ✅ Собрано N локаторов со страницы <URL>
- ✅ Извлечено M тест-сценариев из Confluence (<ссылка>)
- ✅ Сгенерированы K Page Object методов и L тестов

## Артефакты

| Файл | Назначение |
|---|---|
| `locators.md` | Локаторы страницы с приоритизацией |
| `scenarios.md` | Ручные тест-сценарии, привязанные к UI |
| `generated/ExperimentsPage.java` | Page Object |
| `generated/ExperimentsTest.java` | UI-тест класс |
| `generated/testdata_additions.md` | Новые поля для TestData |

## Куда положить файлы в рабочей репе

| Файл | Целевой путь |
|---|---|
| `generated/ExperimentsPage.java` | `src/test/java/pages/ExperimentsPage.java` |
| `generated/ExperimentsTest.java` | `src/test/java/tests/web/ExperimentsTest.java` |
| (одноразово) `generated/CollectLocatorsUniversalTest.java` | `src/test/java/support/locators/` |

## Требует внимания ⚠️

### Хрупкие локаторы
Рекомендуется попросить фронтов добавить `data-testid` для:
- `saveButton` — сейчас по тексту XPath
- `descriptionTextarea` — сейчас по placeholder

### Неоднозначности в требованиях
- Не указана максимальная длина поля "Название эксперимента" — сценарий SC-004 на граничные значения не покрыт
- 🔍 Уведомление об успехе — элемент упомянут в требованиях, но не найден на странице; возможно, появляется только после создания (динамический), или требует отдельного прохода

### Непокрытые сценарии
- SC-007 "Экспорт в CSV" — элемент `exportButton` не найден на странице; пропущен

## Следующие шаги

1. Скопировать файлы из `generated/` в соответствующие пути рабочей репы
2. Добавить в `TestData.java` новые поля (см. `testdata_additions.md`)
3. Прогнать `mvn compile` локально
4. Запустить тесты по одному в IDE: `@DisplayName` поможет идентифицировать сценарии
5. Если тесты упали — см. раздел "Требует внимания"
```

## Правила

- Названия файлов — строго как описано (`locators.md`, `scenarios.md`, `summary.md`, `generated/`)
- `summary.md` пишет **только** оркестратор в самом конце
- Агенты пишут **только свои** артефакты, не трогают чужие
- Если агент не смог отработать — не создаёт пустой файл, а пишет в `summary.md` статус "failed: <причина>"
- Всё в `workdir` — read-only для агентов после финализации (оркестратор собирает summary и ничего не перезаписывает)
