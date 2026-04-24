# service-oriented-architectures-hw5

## Запуск

```bash
docker compose up --build
```

Сервис producer доступен на `http://localhost:8080`.

## Интеграционный тест

```bash
docker compose --profile test run --build --rm integration-test
```

Тест отправляет событие через HTTP API producer и проверяет появление события в `raw_movie_events` в ClickHouse.

## Kafka

Topic: `movie-events`.

Количество партиций: `3`.

Схема: `src/main/resources/avro/movie_event.avsc`.

Subject в Schema Registry: `movie-events-value`.

Ключ партиционирования: `user_id`. Это сохраняет порядок событий одного пользователя, что важно для сценариев просмотра внутри одной сессии: `VIEW_STARTED`, `VIEW_PAUSED`, `VIEW_RESUMED`, `VIEW_FINISHED`.

## HTTP API

```bash
curl -X POST http://localhost:8080/events \
  -H 'Content-Type: application/json' \
  -d '{
    "event_id": "11111111-1111-1111-1111-111111111111",
    "user_id": "user-1",
    "movie_id": "movie-1",
    "event_type": "VIEW_STARTED",
    "timestamp": "2026-05-04T12:00:00Z",
    "device_type": "DESKTOP",
    "session_id": "session-1",
    "progress_seconds": 10
  }'
```

При успешной публикации сервис возвращает `event_id`.

## ClickHouse

Kafka Engine table: `movie_events_kafka`.

MergeTree table: `raw_movie_events`.

Materialized View: `movie_events_mv`.

Данные партиционируются по месяцу события и сортируются по `(user_id, timestamp, session_id, event_id)`.