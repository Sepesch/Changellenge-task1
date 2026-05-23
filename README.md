# Task Processor Service

## Описание

Сервис для асинхронной обработки задач. Позволяет создавать задачи, управлять их статусами, отслеживать результат и ошибки. Реализована фоновая обработка с поддержкой приоритетов, повторных попыток (retry) и восстановления зависших задач.

## Основные возможности

- Создание задачи (тип, путь к файлу, метаданные, приоритет)
- Просмотр задачи по ID
- Список задач с фильтрацией по статусу, типу и диапазону дат создания, пагинация
- Отмена задачи
- Автоматическая фоновая обработка (асинхронно, с настраиваемой конкурентностью)
- Сохранение результата и ошибок
- Retry для упавших задач (до 3 попыток)
- Планировщик для поднятия зависших задач (перевод RUNNING -> QUEUED по таймауту)
- Приоритеты задач (высший приоритет выполняется раньше)
- Миграции базы данных (Liquibase)
- OpenAPI документация (Swagger UI)
- Метрики (Micrometer + Actuator)

## Технологический стек

- Kotlin
- Spring Boot 3
- Spring Data JPA
- PostgreSQL (или H2 для тестов)
- Liquibase
- Spring Scheduling + @Async
- OpenAPI / Swagger
- JUnit + Testcontainers
- Docker + docker-compose
- Micrometer / Actuator

## Требования

- JDK 21
- Docker и Docker Compose (для запуска в контейнере)
- PostgreSQL (можно запустить через docker-compose)

## Запуск

### С использованием Docker Compose

```bash
docker compose up --build
```

После запуска приложение будет доступно по адресу: http://localhost:8080

### Локальный запуск (без Docker)

1. Установить PostgreSQL, создать базу `taskdb`
2. Настроить подключение в `application.yml` или через переменные окружения
3. Выполнить:

```bash
./gradlew bootRun
```

## API Endpoints

| Метод | URL | Описание |
|-------|-----|----------|
| POST | `/api/tasks` | Создать задачу |
| GET | `/api/tasks/{id}` | Получить задачу по ID |
| GET | `/api/tasks` | Список задач (фильтры, пагинация) |
| POST | `/api/tasks/{id}/cancel` | Отменить задачу |

Пример создания задачи:

```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"type":"TRANSFORM","filePath":"/data/test.csv","priority":5}'
```

Параметры фильтрации:

- `status` – статус задачи (CREATED, QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELLED)
- `type` – тип задачи (TRANSFORM, VALIDATION, IMPORT, EXPORT)
- `createdAfter` – дата создания после (ISO 8601)
- `createdBefore` – дата создания до (ISO 8601)
- `page` – номер страницы (по умолчанию 0)
- `size` – размер страницы (по умолчанию 10)

## Конфигурация

Основные параметры (application.yml или переменные окружения):

```yaml
task:
  processor:
    concurrency: 4                # количество одновременно выполняемых задач
    poll-interval-ms: 5000        # интервал опроса очереди (мс)
    max-retries: 3                # максимальное число повторов
    task-timeout-seconds: 300     # таймаут выполнения задачи (сек)
```

## Метрики

Доступны через Actuator: http://localhost:8080/actuator/metrics

- `task.processing.time` – время выполнения задачи
- `task.processing.success` – количество успешных задач
- `task.processing.failure` – количество ошибочных задач

## Документация API

Swagger UI доступен по адресу: http://localhost:8080/swagger-ui.html