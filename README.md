# Explore With Me — микросервисная архитектура

Дипломный проект Yandex Practicum «Java Plus Graduation»: монолит "Explore With Me" разбит на микросервисы.

## Состав системы

| Сервис | Порт | База данных | Хост БД (в docker) | Что хранит |
|---|---|---|---|---|
| gateway-server | 8080 | — | — | Единая точка входа, маршрутизация на сервисы |
| config-server | случайный | — | — | Централизованные настройки из `infra/config-repo` |
| discovery-server | 8761 | — | — | Eureka, реестр сервисов |
| user-service | случайный | user_db | user-db:5435 | Пользователи |
| event-service | случайный | event_db | event-db:5436 | События, категории, подборки |
| request-service | случайный | request_db | request-db:5437 | Заявки на участие |
| comment-service | случайный | comment_db | comment-db:5438 | Комментарии |
| stats-server | случайный | stats_db | stats-db:5434 | Статистика просмотров (как было) |

Каждый сервис — отдельное Spring Boot-приложение со своей схемой БД. Модуль `main-service` удалён.

## Зависимости между модулями

- Все бизнес-сервисы зависят **только** от модуля `common` (общие DTO, исключения, контракты внутренних API, Jackson-конфиг).
- Общих Java-зависимостей между сервисами нет: общение только по HTTP.
- Общие контракты внутренних API объявлены в `common` с аннотациями Spring MVC на методах:
    - `ru.practicum.user.client.UserInternalApi` — реализация в user-service (`InternalUserController`), вызовы через Feign в event-, request-, comment-service;
    - `ru.practicum.event.client.EventInternalApi` — реализация в event-service (`InternalEventController`), вызовы в request-, comment-service;
    - `ru.practicum.request.client.RequestInternalApi` — реализация в request-service (`InternalRequestController`), вызовы в event-service.
- Специфичные перечисления и DTO (`EventState`, `EventRequestStatusUpdateRequest/Result`, `UserResponseDto`, `UserShortResponseDto`) перенесены в `common` (пакеты сохранены).

## Внутренние API

| Метод | Путь | Кто вызывает |
|---|---|---|
| GET | /internal/users/{userId} | request-, comment-, event-service |
| GET | /internal/users?ids=1,2,3 (батч) | event-, comment-service |
| GET | /internal/events/{eventId} | request-, comment-service |
| GET | /internal/requests/count-confirmed?ids=… (батч по странице) | event-service |
| GET | /internal/events/{eventId}/requests/count-confirmed | event-service |
| GET | /internal/events/{eventId}/requests | event-service |
| GET | /internal/events/{eventId}/requests/by-ids?ids=… | event-service |
| PATCH | /internal/events/{eventId}/requests/status | event-service |

Эндпоинты `/internal/**` не маршрутизируются через gateway и недоступны снаружи.

## Надёжность: Feign + Resilience4j

- Каждый межсервисный вызов — Feign-клиент, расширяющий контракт из `common`, с `fallbackFactory` и circuit breaker
  (`spring.cloud.openfeign.circuitbreaker.enabled: true`).
- Если сервис-партнёр недоступен или медленный, circuit breaker размыкается, fallback отдаёт ошибку 503
  (`ServiceUnavailableException` обрабатывается общим `ErrorHandler`).
- Ошибки 404 внутренних API возвращаются пустым телом: Feign возвращает `ResponseEntity` без body,
  circuit breaker не считает это сбоем, а вызывающий сервис сам превращает отсутствие в `NotFoundException` с прежним текстом ошибки.
- Таймауты Feign: connect 2s, read 5s (в настройках сервисов в config-repo).
- Статистика просмотров по-прежнему с деградацией: если stats-server недоступен, `views` обнуляются (`loadViewsSafely`).

## Ограничения числа запросов (N+1)

- Списки событий: страница выбирается одним запросом, затем три фиксированных вызова — батч подтверждённых заявок
  (`/internal/requests/count-confirmed?ids=`), батч пользователей (`/internal/users?ids=`), батч просмотров (stats-server).
- Подборки (`toShortDtos`): те же три фиксированных вызова на список.
- Список заявок события: одна локальная выборка, без запросов к другим сервисам.
- Создание заявки: по одному вызову к user-service и event-service.
- Подтверждение заявок (оркестрация в event-service): проверка пользователя, подсчёт confirmed, выборка переданных id, обновление статусов — 4 фиксированных вызова.

## Что изменилось в поведении

- Межсервисные связи (Event→User, Request→Event/User, Comment→Event/User) — теперь id, а не FK.
- Внешние FK между базами удалены: удаление пользователя не каскадно чистит его события и комментарии,
  а оставляет записи с «висячими» id; в списках у таких записей поле initiator/author будет `null`.
- `onlyAvailable` в публичном поиске событий фильтруется после выборки страницы: на страницу может вернуться
  меньше элементов, чем просили, если часть отфильтровалась (в монолите фильтр был в SQL).
- Логика лимитов и модерации сохранена: лимит проверяется на сервере, подтверждение при переполнении —
  `ConflictException` "Participant limit exceeded", модерация не требуется — конфликт "Event does not require request moderation".

## Как запустить

```bash
mvn clean package -DskipTests
docker compose up -d --build
```

- Gateway: http://localhost:8080
- Eureka: http://localhost:8761

Для локального запуска без Docker каждый сервис читает настройки из config-server (порт фиксированный, БД на localhost:5435-5438).
Postman-коллекция `postman/feature.json` работает без изменений — все запросы идут через gateway:8080.
