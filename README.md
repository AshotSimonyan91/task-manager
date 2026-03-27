# Task Catalog — REST Service

Kotlin + Spring Boot REST-сервис для управления задачами.

## Стек

| Слой | Технология |
|------|-----------|
| Web | Spring WebFlux |
| Реактивность | Project Reactor (Mono / Flux) |
| БД | H2 in-memory |
| Доступ к данным | Spring JdbcClient + native SQL |
| Миграции | Flyway |
| Тесты | JUnit 5, MockK, SpringMockK, reactor-test |

## Требования

- **Java 21** (Gradle/Kotlin не поддерживают Java 25 на момент релиза)
- Gradle Wrapper включён в репозиторий

## Запуск

```bash
./gradlew bootRun
```

Сервис запустится на `http://localhost:8080`.

## Тесты

```bash
./gradlew test
```

## API

### Создать задачу
```
POST /api/tasks
Content-Type: application/json

{ "title": "Prepare report", "description": "Monthly financial report" }
```

### Список задач (с пагинацией и фильтром)
```
GET /api/tasks?page=0&size=10
GET /api/tasks?page=0&size=10&status=NEW
```

### Получить задачу по id
```
GET /api/tasks/{id}
```

### Обновить статус
```
PATCH /api/tasks/{id}/status
Content-Type: application/json

{ "status": "DONE" }
```

### Удалить задачу
```
DELETE /api/tasks/{id}
```

### Статусы задачи
`NEW` | `IN_PROGRESS` | `DONE` | `CANCELLED`

## Структура проекта

```
src/main/kotlin/com/example/tasks/
├── TaskApplication.kt
├── controller/TaskController.kt
├── service/TaskService.kt
├── repository/TaskRepository.kt
├── model/
│   ├── Task.kt
│   └── TaskStatus.kt
├── dto/
│   ├── CreateTaskRequest.kt
│   ├── UpdateStatusRequest.kt
│   ├── TaskResponse.kt
│   ├── PageResponse.kt
│   └── ErrorResponse.kt
└── exception/
    ├── TaskNotFoundException.kt
    └── GlobalExceptionHandler.kt

src/main/resources/
├── application.yml
└── db/migration/V1__create_tasks_table.sql

src/test/kotlin/com/example/tasks/
├── service/TaskServiceTest.kt          (10 unit tests, MockK + StepVerifier)
├── controller/TaskControllerTest.kt    (12 unit tests, @WebFluxTest + MockkBean)
└── repository/TaskRepositoryTest.kt    (14 integration tests, @JdbcTest + H2)
```

## Заметки по архитектуре

- `Repository` — синхронный слой, использует `JdbcClient` и native SQL.
- `Service` — оборачивает вызовы репозитория в `Mono.fromCallable { }.subscribeOn(Schedulers.boundedElastic())`, чтобы блокирующие операции не исполнялись на event-loop потоке.
- `Controller` — возвращает `Mono<ResponseEntity<T>>`, реагирует на ошибки через `GlobalExceptionHandler`.
