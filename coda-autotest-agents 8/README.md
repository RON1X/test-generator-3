# CODA Autotest Multi-Agent System

Мульти-агентная система для генерации UI-автотестов веб-админки CODA на стеке Java 17 + Maven + Selenide + JUnit 5 + Allure.

## Что делает

Принимает запрос вида:
- "Собери локаторы со страницы X"
- "Проанализируй требования из Confluence Y"
- "Сгенерируй автотесты для страницы X по требованиям Y"
- "Догенерируй тесты к существующему ExperimentsTest"
- "Проверь сгенерированные тесты в `<workdir>`"

И выдаёт готовые `.java` файлы (Page Object + тест-класс) в стиле существующего проекта, проверенные через компиляцию и прогон на стенде.

## Архитектура

```
.
├── CLAUDE.md                         # оркестратор — роутит задачи по агентам
├── .mcp.json                         # Context7 (актуальная документация Selenide и др.)
├── .env.example                      # шаблон для CONTEXT7_API_KEY
├── .gitignore
├── README.md
├── .claude/
│   ├── agents/
│   │   ├── page-analyzer.md          # собирает локаторы + приоритизация
│   │   ├── requirements-analyzer.md  # Confluence → сценарии
│   │   ├── test-generator.md         # Page Object + тесты
│   │   └── test-reviewer.md          # компиляция + запуск + автоисправление
│   ├── skills/
│   │   ├── selenide-page-object/     # стиль Page Object
│   │   ├── locator-prioritization/   # data-testid → id → name → ...
│   │   └── history-artifacts/        # формат locators.md / scenarios.md / summary.md
│   └── history/                      # артефакты запусков (в .gitignore)
└── tools/
    └── page-scout/
        └── CollectLocatorsUniversalTest.java   # one-time setup в рабочую репу
```

## Установка

### 1. Клонируй это рядом с проектом автотестов

```
~/projects/
├── coda-autotest/                  # твой рабочий проект с автотестами
└── coda-autotest-agents/           # этот проект
```

### 2. Установи Context7 API ключ

```bash
cp .env.example .env
# Открой .env и вставь ключ
```

Или экспортируй переменную в shell:
```bash
export CONTEXT7_API_KEY=your_key_here
```

### 3. One-time setup — перенеси универсальный сборщик в рабочую репу

```bash
cp tools/page-scout/CollectLocatorsUniversalTest.java \
   ~/projects/coda-autotest/src/test/java/support/locators/
```

Поправь импорты под реальную структуру проекта (`TestBase`, `@WithLogin` могут лежать в разных пакетах).

Проверь что компилируется:
```bash
cd ~/projects/coda-autotest
mvn compile -pl . -am
```

### 4. Настрой Atlassian MCP (если ещё не настроен)

В твоём CLI (который совместим с Claude Code) должен быть подключен `mcp__Atlassian__confluence_get_page`. Если нет — подключи через тот же `.mcp.json` или через настройки CLI.

## Использование

Запускай CLI из корня этого проекта. Агенты прочитают `CLAUDE.md` и подтянут нужных субагентов.

### Примеры запросов

**Только локаторы:**
```
Собери локаторы со страницы https://coda-ift.sigma.sbrf.ru/experiments
```

**Только сценарии:**
```
Проанализируй требования: https://confluence.../display/CODA/Experiments
```

**Полный цикл:**
```
Сгенерируй автотесты.
Требования: https://confluence.../display/CODA/Experiments
Страница: https://coda-ift.sigma.sbrf.ru/experiments
```

**Догенерировать тесты:**
```
Догенерируй тесты к src/test/java/tests/web/StrategiesTest.java
по требованиям: https://confluence.../display/CODA/Strategies
```

### Что получишь

После выполнения — папка `.claude/history/22.04.2026_15-12_full-cycle-experiments/`:
- `locators.json`, `locators.md` — локаторы с приоритизацией
- `scenarios.md` — ручные сценарии
- `generated/ExperimentsPage.java`, `generated/ExperimentsTest.java`
- `generated/testdata_additions.md` — что дописать в TestData
- `summary.md` — что сделано, куда положить, что требует внимания

## Перенос сгенерированных файлов в рабочую репу

Читай `summary.md` после каждого запуска — там таблица "Куда положить в рабочей репе". Обычно:

| Из .claude/history/ | В рабочую репу |
|---|---|
| `generated/XxxPage.java` | `src/test/java/pages/` |
| `generated/XxxTest.java` | `src/test/java/tests/web/` |
| `generated/testdata_additions.md` | дописать в `src/test/java/TestData.java` руками |

После переноса:
```bash
cd ~/projects/coda-autotest
mvn compile                      # проверка компиляции
mvn test -Dtest=XxxTest          # прогон сгенерированных тестов
```

## Добавление новых агентов

Просто положи новый `.md` файл в `.claude/agents/` с YAML-frontmatter:

```markdown
---
name: my-new-agent
description: Что делает и когда вызывать
tools: Bash, Read, Write
model: sonnet
---

# My New Agent

<инструкции>
```

И добавь правило роутинга в `CLAUDE.md`.

## Известные ограничения

- **Динамические элементы** (модалки, появляющиеся после клика) — в первой версии не собираются; требуется отдельный проход
- **@WithLogin** — предполагается бинарная аннотация; если нужна гибкость, у универсального сборщика два метода (`collectWithLogin` / `collectNoLogin`)
- **TestData** — агент не пишет в существующий файл, а генерирует `testdata_additions.md` со списком полей для добавления руками (безопаснее)
- **Параллельный запуск** — не реализован; агенты работают последовательно
- **API-тесты (RestAssured)** — в первой версии не генерируются, только UI

## Тюнинг под ваш проект

Если стиль Page Object в вашей репе немного отличается — поправьте `.claude/skills/selenide-page-object/SKILL.md`. Аналогично для структуры тестов (`test-structure`) и приоритизации локаторов (`locator-prioritization`).
