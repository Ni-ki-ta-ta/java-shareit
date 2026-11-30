# ShareIt — сервис шеринга вещей

**REST API, где люди делятся вещами:** публикуют их, бронируют на нужные даты, подтверждают аренду и оставляют отзывы. Если нужной вещи нет в каталоге, можно создать запрос — другие пользователи предложат свою.

Учебный проект магистратуры ИТМО (партнёрская программа с Яндексом): два Spring Boot-сервиса, PostgreSQL, 20 REST-операций и 302 теста.

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.2-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Tests](https://img.shields.io/badge/tests-302%20passed-2ea44f)](#тестирование-и-качество)
[![Coverage](https://img.shields.io/badge/coverage-98%25%20lines-2ea44f)](#тестирование-и-качество)
[![Docker](https://img.shields.io/badge/Docker_Compose-ready-2496ED?logo=docker&logoColor=white)](#быстрый-старт)
[![Maven](https://img.shields.io/badge/Maven-multi--module-C71A36?logo=apachemaven&logoColor=white)](pom.xml)

> **EN:** ShareIt is a two-service Spring Boot backend for peer-to-peer item sharing: REST API, PostgreSQL, bean validation at the edge, 300+ tests and Docker Compose.

| Параметр | Значение |
|---|---|
| **Домен** | шеринг вещей: каталог, бронирования, отзывы, запросы |
| **Стек** | Java 21 · Spring Boot 3.3.2 · Spring Data JPA · PostgreSQL 16 |
| **Архитектура** | `gateway` (:8080) → `server` (:9090) → PostgreSQL |
| **API** | 20 REST-операций, JSON, заголовок `X-Sharer-User-Id` |
| **Качество** | 302 теста · ≈98% строк / ≈91% ветвей · Checkstyle + SpotBugs |
| **Запуск** | `mvn clean package && docker compose up --build` |
| **Контекст** | магистратура ИТМО × Яндекс, учебный проект |

## Содержание

- [О проекте](#о-проекте)
- [Возможности](#возможности)
- [Архитектура](#архитектура)
- [Технологии](#технологии)
- [Быстрый старт](#быстрый-старт)
- [REST API](#rest-api)
- [Доменные правила](#доменные-правила)
- [Модель данных](#модель-данных)
- [Инженерные решения](#инженерные-решения)
- [Тестирование и качество](#тестирование-и-качество)
- [Структура проекта](#структура-проекта)
- [Ограничения](#ограничения)
- [Планы развития](#планы-развития)
- [Автор](#автор)

## О проекте

У многих дома лежат вещи, которыми пользуются раз в год: дрель, палатка, проектор. Покупать их ради одного вечера дорого, а хранить — неудобно. ShareIt позволяет владельцу выставить вещь, арендатору — найти и забронировать её на нужные даты, а после использования оставить отзыв. Если подходящей вещи нет, пользователь создаёт запрос, и другие участники могут откликнуться на него, добавив свою вещь.

Снаружи сервис выглядит как единый REST API на порту `8080`. Внутри запросы проходят через два самостоятельных приложения: `gateway` принимает и валидирует запросы, `server` содержит бизнес-логику и работает с PostgreSQL.

Это учебный, а не production-ready проект. Цель — показать архитектурное разделение, работу с JPA и транзакциями, валидацию на границе, тесты и Docker. Осознанные ограничения перечислены [ниже](#ограничения).

**Контекст:** проект выполнен в рамках магистерской программы ИТМО в партнёрстве с Яндексом. Стартовый шаблон и API-тесты предоставлены Яндекс Практикумом; архитектура, реализация, тесты и документация — моя работа.

## Возможности

| Домен | Что умеет сервис |
|---|---|
| **Пользователи** | создание, частичное обновление, просмотр списка и по `id`, удаление; email уникален |
| **Вещи** | создание, обновление владельцем, карточка с комментариями и бронированиями, поиск по названию и описанию среди доступных вещей, список вещей владельца с пагинацией |
| **Бронирования** | заявка на аренду, подтверждение или отклонение владельцем, списки арендатора и владельца с фильтром по состоянию и пагинацией |
| **Комментарии** | отзыв о вещи, который может оставить только арендатор после завершённой подтверждённой аренды |
| **Запросы вещей** | создание запроса, свои запросы, чужие запросы с пагинацией, просмотр запроса вместе с вещами, которые предложили в ответ |
| **Карточка вещи** | владелец видит последнее и ближайшее подтверждённые бронирования |

## Архитектура

```mermaid
flowchart LR
    C["Клиент<br/>curl / Postman"] -->|"HTTP :8080"| G["gateway<br/>REST + Bean Validation"]
    G -->|"HTTP :9090<br/>X-Sharer-User-Id"| S["server<br/>бизнес-логика + JPA"]
    S -->|"JDBC"| DB[("PostgreSQL 16")]
```

| Модуль | Порт | Ответственность | База данных |
|---|---|:---:|---|
| `gateway` | 8080 | единая точка входа, Bean Validation, проверка периода бронирования, разбор `state`, проксирование ответов и ошибок | нет |
| `server` | 9090 | бизнес-правила, транзакции, Spring Data JPA, схема и индексы | PostgreSQL |
| `db` | 5432 в сети, 6541 на хосте | PostgreSQL 16.1 | — |

**Почему два сервиса, а не один?** Это демонстрация разделения ответственности: `gateway` может отклонить некорректный запрос, не нагружая базу, и масштабироваться отдельно; `server` остаётся единственным источником доменных правил и данных. В production `gateway` обычно также выполняет аутентификацию, rate limiting и маршрутизацию, а `server` не публикуется наружу. Цена решения — лишний сетевой хоп и дублирование DTO.

### Путь запроса на примере бронирования

```mermaid
sequenceDiagram
    autonumber
    participant C as Клиент
    participant G as gateway
    participant S as server
    participant DB as PostgreSQL

    C->>G: POST /bookings + X-Sharer-User-Id
    G->>G: Bean Validation и проверка дат
    G->>S: POST /bookings
    S->>DB: SELECT пользователя и вещь
    S->>S: Проверки: не своя вещь, available, даты
    S->>DB: INSERT booking (WAITING)
    S-->>G: 201 + BookingDto
    G-->>C: 201 + BookingDto
```

Ответы и ошибки `server` gateway возвращает клиенту без изменений — вместе с HTTP-кодом и телом.

## Технологии

| Технология | Назначение |
|---|---|
| Java 21 | язык разработки |
| Spring Boot 3.3.2 | Web, Bean Validation, Actuator |
| Spring Data JPA (Hibernate) | доступ к данным в `server` |
| PostgreSQL 16 | основная база данных |
| H2 в режиме PostgreSQL | база для тестов, внешний PostgreSQL не нужен |
| `RestTemplate` + Apache HttpClient 5 | вызовы `server` из `gateway`; HttpClient 5 нужен для `PATCH` |
| Lombok | сокращение шаблонного кода |
| JUnit 5, Mockito, MockMvc, AssertJ | тестирование |
| Maven (multi-module) | сборка; профили `check` и `coverage` |
| Checkstyle, SpotBugs, JaCoCo | стиль, статический анализ, покрытие |
| Docker, Docker Compose | запуск всех трёх компонентов |
| Postman / Newman | ручные и автоматические сценарии API |

## Быстрый старт

### Требования

- **JDK 21**;
- **Maven 3.6.3+** (рекомендуется 3.9) — Maven Wrapper в репозитории нет;
- **Docker** с Docker Compose v2;
- свободные порты `8080`, `9090` и `6541`.

### Всё в Docker

Dockerfile'ы копируют уже собранный jar, поэтому сначала собираем проект:

```bash
git clone https://github.com/Ni-ki-ta-ta/java-shareit.git
cd java-shareit

mvn clean package
docker compose up --build
```

Первый запуск занимает несколько минут: Maven скачивает зависимости, Docker собирает образы. После старта:

- API — `http://localhost:8080`;
- PostgreSQL — `localhost:6541`, пользователь/пароль/база — `shareit`/`shareit`/`shareit`.

Проверка:

```bash
curl -s http://localhost:8080/users
# []

curl -s http://localhost:8080/actuator/health
# {"status":"UP"}
```

Остановить: `docker compose down`. Сбросить данные: `docker compose down -v`.

### Локальная разработка

1. Поднимите только базу:

   ```bash
   docker compose up -d db
   ```

   На хосте она доступна на порту **6541**, а не на стандартном `5432`.

2. Запустите `server`, указав адрес базы.

   **Linux / macOS:**

   ```bash
   SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:6541/shareit \
     mvn spring-boot:run -pl server
   ```

   **Windows (PowerShell):**

   ```powershell
   $env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:6541/shareit"
   mvn spring-boot:run -pl server
   ```

3. В другом терминале запустите `gateway`:

   ```bash
   mvn spring-boot:run -pl gateway
   ```

В IntelliJ IDEA есть готовые конфигурации `ShareItServer` и `ShareItGateway` в папке `.run`. В них не задан `SPRING_DATASOURCE_URL`: если база опубликована на `6541`, добавьте переменную в Run Configuration или запускайте `server` из терминала.

### Переменные окружения

| Переменная | Модуль | Значение по умолчанию |
|---|---|---|
| `SHAREIT_SERVER_URL` | `gateway` | `http://localhost:9090` |
| `SPRING_DATASOURCE_URL` | `server` | `jdbc:postgresql://localhost:5432/shareit` |
| `SPRING_DATASOURCE_USERNAME` | `server` | `shareit` |
| `SPRING_DATASOURCE_PASSWORD` | `server` | `shareit` |
| `TZ` | контейнеры (опционально) | `UTC` |

<details>
<summary>Часовые пояса: почему даты могут «съехать»</summary>

Даты в API и базе — это `LocalDateTime` и `TIMESTAMP WITHOUT TIME ZONE`, то есть без часового пояса. Клиент, `gateway` и `server` должны находиться в одном поясе. Контейнеры на базе `eclipse-temurin` по умолчанию работают в UTC: если клиент в MSK отправит `2027-01-10T10:00:00`, сервер в UTC воспримет это как 10:00 UTC, и бронирование окажется на три часа в будущем. Из-за этого, например, комментарий после «уже завершённой» аренды может не пройти.

Для локального запуска в MSK задайте пояс контейнерам через `docker-compose.override.yml` (файл уже в `.gitignore`):

```yaml
services:
  gateway:
    environment:
      - TZ=Europe/Moscow
  server:
    environment:
      - TZ=Europe/Moscow
```

Альтернатива — отправлять даты в UTC и запускать всё в Docker.

</details>

### Частые проблемы

| Симптом | Причина | Решение |
|---|---|---|
| `COPY failed: ... target/*.jar` | не собраны jar-файлы | выполните `mvn clean package` перед `docker compose up --build` |
| `Connection refused` к `localhost:5432` | база опубликована на `6541` | передайте `SPRING_DATASOURCE_URL` с портом `6541` |
| `Port 8080 already in use` | порт занят другим процессом | остановите процесс или измените `server.port` |
| `400` на бронирование с датой «через минуту» | рассинхронизация часовых поясов | выровняйте `TZ` клиента, gateway и server |
| `server` упал при старте, база ещё поднималась | `depends_on` не ждёт healthcheck | перезапустите `docker compose restart server` |

## REST API

Клиенты работают только с `gateway` на `http://localhost:8080`. Данные — JSON в UTF-8, даты — ISO-8601 без часового пояса.

- **`X-Sharer-User-Id`** — идентификатор пользователя, от имени которого выполняется действие. Это не токен и не аутентификация: заголовок доверенный, что нормально для учебного API и неприемлемо для production.
- **Пагинация** — `from` (смещение, по умолчанию `0`, не меньше `0`) и `size` (размер страницы, по умолчанию `10`, не меньше `1`).
- **Ошибки** — единый JSON `{"error": "...", "description": "..."}`.

### Пользователи

Заголовок не нужен.

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/users` | создать пользователя (`201`) |
| `PATCH` | `/users/{userId}` | обновить имя и/или email |
| `GET` | `/users/{userId}` | пользователь по `id` |
| `GET` | `/users` | список пользователей |
| `DELETE` | `/users/{userId}` | удалить пользователя (`204`) |

### Вещи

| Метод | Путь | Заголовок | Описание |
|---|---|:---:|---|
| `POST` | `/items` | да | создать вещь (`201`); необязательный `requestId` связывает её с запросом |
| `PATCH` | `/items/{itemId}` | да | обновить вещь; только владелец |
| `GET` | `/items/{itemId}` | опционально | карточка с комментариями; владельцу — ещё и бронирования |
| `GET` | `/items?from=0&size=10` | да | вещи владельца с бронированиями и комментариями |
| `GET` | `/items/search?text=...&from=0&size=10` | нет | поиск среди доступных вещей |
| `POST` | `/items/{itemId}/comment` | да | добавить комментарий (`201`) |

### Бронирования

Заголовок нужен везде.

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/bookings` | создать бронирование (`201`, статус `WAITING`) |
| `PATCH` | `/bookings/{bookingId}?approved=true` | подтвердить или отклонить; только владелец вещи |
| `GET` | `/bookings/{bookingId}` | бронирование; доступно арендатору и владельцу |
| `GET` | `/bookings?state=ALL&from=0&size=10` | бронирования пользователя как арендатора |
| `GET` | `/bookings/owner?state=ALL&from=0&size=10` | бронирования вещей пользователя как владельца |

`state` принимает `ALL` (по умолчанию), `CURRENT`, `PAST`, `FUTURE`, `WAITING`, `REJECTED` без учёта регистра. Списки отсортированы по дате начала от новых к старым.

### Запросы вещей

| Метод | Путь | Заголовок | Описание |
|---|---|:---:|---|
| `POST` | `/requests` | да | создать запрос (`201`) |
| `GET` | `/requests` | да | свои запросы с предложенными вещами |
| `GET` | `/requests/all?from=0&size=10` | да | запросы других пользователей |
| `GET` | `/requests/{requestId}` | опционально | запрос с предложенными вещами |

<details>
<summary>Сценарий: два пользователя, вещь и бронирование</summary>

```bash
# 1. Владелец
curl -s -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Анна", "email": "anna@example.com"}'

# 2. Арендатор
curl -s -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Мария", "email": "maria@example.com"}'

# 3. Вещь Анны (id=1)
curl -s -X POST http://localhost:8080/items \
  -H "Content-Type: application/json" \
  -H "X-Sharer-User-Id: 1" \
  -d '{"name": "Дрель", "description": "Аккумуляторная, 18 В", "available": true}'

# 4. Поиск
curl -s "http://localhost:8080/items/search?text=дрель"

# 5. Бронирование Марией (id=2); даты должны быть в будущем
curl -s -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -H "X-Sharer-User-Id: 2" \
  -d '{"itemId": 1, "start": "2027-01-10T10:00:00", "end": "2027-01-12T18:00:00"}'

# 6. Подтверждение владельцем
curl -s -X PATCH "http://localhost:8080/bookings/1?approved=true" \
  -H "X-Sharer-User-Id: 1"
```

Ответ на создание бронирования (значения для иллюстрации):

```json
{
  "id": 1,
  "start": "2027-01-10T10:00:00",
  "end": "2027-01-12T18:00:00",
  "item": { "id": 1, "name": "Дрель" },
  "booker": { "id": 2, "name": "Мария" },
  "status": "WAITING"
}
```

После подтверждения `status` станет `APPROVED`. Комментарий можно оставить только после того, как аренда закончилась (`end < now`).

</details>

### Ошибки

```json
{
  "error": "Bad Request",
  "description": "Вещь недоступна для бронирования"
}
```

| Код | Когда возвращается |
|---|---|
| `400` | ошибка валидации, некорректное тело, отсутствие `X-Sharer-User-Id`, неверный тип параметра, неизвестный `state`, плохая пагинация, нарушение правил бронирования |
| `403` | подтверждение бронирования не владельцем вещи |
| `404` | пользователь, вещь, бронирование или запрос не найдены; чужая вещь при изменении; чужое бронирование при просмотре |
| `409` | повторяющийся email |

Ошибки формата и параметров отдаёт `gateway`, не доходя до `server`. Доменные ошибки формирует `server`, gateway передаёт их клиенту с тем же кодом и телом.

## Доменные правила

Длины полей: `name` — до 255 символов, `description` — до 1024, `comment.text` — до 2048, `email` — до 512; email дополнительно проверяется на формат.

| Домен | Правило | Ответ при нарушении |
|---|---|---|
| Пользователи | email уникален | `409` |
| Пользователи | `PATCH` меняет только переданные поля | — |
| Вещи | менять вещь может только владелец | `404` |
| Вещи | поиск возвращает только `available = true` | — |
| Вещи | `requestId`, если указан, должен существовать | `404` |
| Бронирования | нельзя бронировать собственную вещь | `400` |
| Бронирования | вещь должна быть доступна | `400` |
| Бронирования | начало не в прошлом, окончание позже начала | `400` |
| Бронирования | подтверждает только владелец и только `WAITING` | `403` / `400` |
| Бронирования | смотреть могут только арендатор и владелец | `404` |
| Комментарии | нужна завершённая аренда со статусом `APPROVED` | `400` |
| Запросы | описание не пустое, автор существует | `400` / `404` |

Почему при изменении чужой вещи возвращается `404`, а не `403`: так API не раскрывает существование чужих объектов. Для подтверждения бронирования выбран `403`, потому что участники и так знают о его существовании.

## Модель данных

Схема создаётся из [`schema.sql`](server/src/main/resources/schema.sql) при старте, идемпотентно (`CREATE TABLE IF NOT EXISTS`). Hibernate не управляет схемой: `spring.jpa.hibernate.ddl-auto=none`.

```mermaid
erDiagram
    users ||--o{ items : "владеет"
    users ||--o{ bookings : "бронирует"
    users ||--o{ comments : "пишет"
    users ||--o{ requests : "создаёт"
    items ||--o{ bookings : "бронируется"
    items ||--o{ comments : "получает"
    requests |o--o{ items : "ответ на запрос"

    users {
        bigint id PK
        varchar name
        varchar email UK
    }
    items {
        bigint id PK
        varchar name
        varchar description
        boolean is_available
        bigint owner_id FK
        bigint request_id FK
    }
    bookings {
        bigint id PK
        timestamp start_date
        timestamp end_date
        bigint item_id FK
        bigint booker_id FK
        varchar status
    }
    comments {
        bigint id PK
        varchar text
        bigint item_id FK
        bigint author_id FK
        timestamp created
    }
    requests {
        bigint id PK
        varchar description
        bigint requestor_id FK
        timestamp created
    }
```

- `bookings.status` хранится строкой (`@Enumerated(EnumType.STRING)`): `WAITING`, `APPROVED`, `REJECTED`, `CANCELED`.
- `created` у комментариев и запросов заполняется приложением, а не базой.
- Индексы созданы под внешние ключи и частые выборки: `idx_items_owner`, `idx_items_request`, `idx_requests_requestor`, `idx_bookings_booker`, `idx_bookings_item`, `idx_comments_item`.
- Все временные поля — `TIMESTAMP WITHOUT TIME ZONE`; см. [часовые пояса](#быстрый-старт).

## Инженерные решения

1. **Валидация на границе и в домене.** `gateway` проверяет DTO аннотациями (`@NotBlank`, `@Email`, `@Size`, `@Future`) и контроллером — порядок дат. `server` повторяет проверки, которым нужны база или домен: существование пользователя и вещи, владелец, доступность, завершённая аренда. Некорректный запрос не доходит до БД, а правила остаются в силе, даже если вызвать `server` напрямую. См. [`BookingController.java`](gateway/src/main/java/ru/practicum/shareit/booking/BookingController.java) и [`BookingServiceImpl.java`](server/src/main/java/ru/practicum/shareit/booking/BookingServiceImpl.java).

2. **Пакеты по доменам, а не по слоям.** Внутри каждого модуля код сгруппирован в `user`, `item`, `booking`, `request`. В `server` в домене лежат контроллер, сервис, репозиторий, сущность, DTO и маппер; в `gateway` — контроллер, клиент и DTO для валидации. Так проще найти всё, что относится к одной предметной области, и меньше шансов получить «контроллеры на 500 строк».

3. **DTO не равны сущностям.** JPA-сущности не выходят в API: запросы и ответы описываются DTO (`ItemDto`, `UpdateItemDto`, `CommentDto`), а преобразование выполняют мапперы — например, [`ItemMapper.java`](server/src/main/java/ru/practicum/shareit/item/ItemMapper.java). Это позволяет менять схему хранения, не ломая контракт API.

4. **Пакетная загрузка вместо N+1.** Данные списка вещей владельца собираются четырьмя запросами: вещи, два пакетных запроса бронирований (прошлые и будущие) и комментарии. Для бронирований используется `@EntityGraph(attributePaths = {"item", "booker"})`, а вещи для запросов загружаются одним `findByRequest_IdIn`. См. [`ItemServiceImpl.java`](server/src/main/java/ru/practicum/shareit/item/ItemServiceImpl.java) и [`BookingRepository.java`](server/src/main/java/ru/practicum/shareit/booking/BookingRepository.java).

5. **Пагинация с явным контрактом.** `from` и `size` валидируются в [`PageRequestUtils.java`](server/src/main/java/ru/practicum/shareit/util/PageRequestUtils.java): отрицательное смещение и нулевой размер дают `400`. Для отфильтрованных списков (вещи, поиск, бронирования) срез делается в памяти, для `/requests/all` — на уровне БД. Это сознательный компромисс учебного проекта; ограничение и план развития описаны ниже.

6. **Единый контракт ошибок.** В обоих сервисах есть `@RestControllerAdvice`; доменные исключения (`NotFoundException`, `ConflictException`, `ForbiddenException`) превращаются в `404`, `409`, `403`, а ошибки формата — в `400`. `gateway` ловит `HttpStatusCodeException` и возвращает клиенту тот же статус и JSON. См. [`ErrorHandler.java`](server/src/main/java/ru/practicum/shareit/exception/ErrorHandler.java).

7. **Схема и индексы под запросы.** `schema.sql` создаёт таблицы и индексы под внешние ключи и выборки по владельцу, вещи и арендатору; `ddl-auto=none` исключает неявные изменения схемы Hibernate. Миграций пока нет — это в планах.

## Тестирование и качество

| Модуль | Тестов | Что проверяют |
|---|---:|---|
| `gateway` | 136 | контроллеры через MockMvc, клиенты на `MockRestServiceServer`, валидацию DTO, `@JsonTest` |
| `server` | 166 | сервисы на Mockito, контроллеры через MockMvc, интеграционные тесты на H2, `@JsonTest`, `PageRequestUtils` |
| **Итого** | **302** | 30 тестовых классов, 0 падений |

Покрытие JaCoCo: **≈98% строк и ≈91% ветвей**. В сборке зафиксированы пороги, в том числе не менее 90% строк и 60% ветвей.

```bash
mvn test                         # 302 теста, PostgreSQL не нужен
mvn verify -P coverage           # тесты + отчёт и проверка JaCoCo
mvn verify -P check,coverage     # + Checkstyle и SpotBugs
```

Тесты `server` идут с профилем `test`: surefire подставляет `spring.profiles.active=test`, поднимается встроенная H2 в режиме PostgreSQL. Внешняя база для тестов не требуется.

Для ручной проверки API в [`postman/sprint.json`](postman/sprint.json) лежит коллекция с позитивными и негативными сценариями:

```bash
newman run postman/sprint.json
```

Коллекция ожидает API на `localhost:8080`; нужен установленный Newman. В `.github/workflows/api-tests.yml` подключён шаблонный workflow API-тестов курса для pull request'ов. Полноценного CI со сборкой, тестами и покрытием пока нет — это в планах.

## Структура проекта

```text
java-shareit/
├── gateway/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/ru/practicum/shareit/
│       │   ├── client/BaseClient.java
│       │   ├── booking/  item/  request/  user/
│       │   └── exception/ErrorHandler.java
│       └── test/java/...
├── server/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/ru/practicum/shareit/
│       │   ├── booking/  item/  request/  user/
│       │   ├── exception/
│       │   └── util/PageRequestUtils.java
│       ├── main/resources/
│       │   ├── application.properties
│       │   └── schema.sql
│       └── test/java/...
├── postman/sprint.json
├── docker-compose.yml
├── checkstyle.xml
├── suppressions.xml
└── pom.xml
```

## Ограничения

- **Аутентификация.** `X-Sharer-User-Id` — доверенный заголовок: любой клиент может назваться другим пользователем. Для учебного API это допустимо, для production нужен Spring Security и JWT.
- **Пересечения бронирований.** Не проверяются: одну вещь можно забронировать на пересекающиеся даты. Нужна проверка интервалов и ограничение на уровне БД.
- **Отмена и завершение.** Статус `CANCELED` объявлен в модели, но endpoint отмены не реализован. Отдельного `COMPLETED` нет: завершение определяется по `end < now`.
- **Пагинация.** Для вещей, поиска и бронирований список сначала загружается целиком и режется в памяти; для `/requests/all` используется `PageRequest`, поэтому `from`, не кратный `size`, округляется вниз до границы страницы.
- **Миграции.** Схема живёт в `schema.sql`; Flyway или Liquibase не подключены, изменения схемы выполняются вручную.
- **Тестовая БД.** Интеграционные тесты идут на H2 в режиме PostgreSQL и не проверяют PostgreSQL-специфичные ограничения и типы. Testcontainers — в планах.
- **Время.** `LocalDateTime` и `TIMESTAMP WITHOUT TIME ZONE` требуют единого часового пояса у клиента, gateway и server; подробности — в разделе [«Часовые пояса»](#быстрый-старт).
- **Доступ к запросам.** `GET /requests/{requestId}` не проверяет пользователя: заголовок необязателен и не влияет на доступ.
- **Инфраструктура.** Docker-образы собираются из готовых jar, multi-stage сборки нет; `docker compose` не ждёт healthcheck базы (`depends_on` без `condition`); OpenAPI/Swagger не подключён.

## Планы развития

1. **Spring Security + JWT:** получать пользователя из токена, а не из заголовка; добавить роли и ownership-проверки.
2. **Проверка пересечений:** валидация интервалов при создании бронирования и ограничение на уровне PostgreSQL.
3. **Отмена и завершение:** endpoint отмены для арендатора, статус `COMPLETED` или планировщик, который закрывает прошедшие бронирования.
4. **Миграции и Testcontainers:** Flyway/Liquibase и интеграционные тесты на реальном PostgreSQL.
5. **Пагинация в БД:** фильтрация по состоянию и `keyset pagination` вместо выгрузки списка в память.
6. **OpenAPI:** springdoc + Swagger UI как живая документация вместо Postman.
7. **Docker и CI:** multi-stage Dockerfile, Maven Wrapper, healthcheck-зависимости в Compose, полный CI с тестами, покрытием и сборкой образов.
