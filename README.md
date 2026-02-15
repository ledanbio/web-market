# Web Shop REST API (Микросервисы)

REST API для онлайн-магазина на **Java 17**, **Spring Boot 3**, **PostgreSQL** в микросервисной архитектуре.

## Архитектура

```
                    ┌─────────────────┐
                    │   API Gateway   │  :8080
                    │  (Spring Cloud) │
                    └────────┬────────┘
                             │
         ┌───────────────────┼───────────────────┐
         │                   │                   │
         ▼                   ▼                   ▼
┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐
│ category-service│ │ product-service │ │  auth-service   │
│     :8081       │ │     :8082       │ │     :8083       │
└─────────────────┘ └────────┬────────┘ └────────┬────────┘
                             │                   │
                             │         ┌─────────┴─────────┐
                             │         │  order-service   │
                             └────────►│     :8084        │
                                       └──────────────────┘
```

### Сервисы

| Сервис | Порт | Описание |
|--------|------|----------|
| api-gateway | 8080 | Маршрутизация запросов |
| category-service | 8081 | Категории товаров |
| product-service | 8082 | Товары |
| auth-service | 8083 | Аутентификация (JWT, сессии, регистрация по телефону) |
| order-service | 8084 | Заказы |

## Запуск через Docker Compose

```bash
docker compose up -d --build
```

- **API Gateway:** http://localhost:8080/api
- **Auth:** http://localhost:8080/api/auth

## Auth Service (JWT, Refresh, Сессии)

### Регистрация по номеру телефона

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"phone":"+375291234567","password":"secret123","name":"Иван","email":"ivan@mail.ru"}'
```

### Логин

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"phone":"+375291234567","password":"secret123"}'
```

Ответ: `accessToken`, `refreshToken`, `expiresIn`, `user`.

### Обновление токена (Refresh)

```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refresh_token>"}'
```

### Выход (Logout)

```bash
curl -X POST http://localhost:8080/api/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refresh_token>"}'
```

### Список активных сессий

```bash
curl -X GET http://localhost:8080/api/auth/sessions \
  -H "Authorization: Bearer <access_token>" \
  -H "X-Refresh-Token: <refresh_token>"
```

### Отзыв сессии / всех сессий

```bash
curl -X DELETE http://localhost:8080/api/auth/sessions/1 \
  -H "Authorization: Bearer <access_token>"

curl -X DELETE http://localhost:8080/api/auth/sessions \
  -H "Authorization: Bearer <access_token>"
```

### Защищённые запросы

Добавляйте заголовок: `Authorization: Bearer <access_token>`

## Эндпоинты

### Категории
| Метод | URL | Описание |
|-------|-----|----------|
| GET | /api/categories | Список |
| GET | /api/categories/{id} | По ID |
| POST | /api/categories | Создать |
| PUT | /api/categories/{id} | Обновить |
| DELETE | /api/categories/{id} | Удалить |

### Товары
| Метод | URL | Описание |
|-------|-----|----------|
| GET | /api/products | Список (пагинация) |
| GET | /api/products/search?q=... | Поиск |
| GET | /api/products/category/{id} | По категории |
| GET | /api/products/{id} | По ID |
| POST | /api/products | Создать |
| PUT | /api/products/{id} | Обновить |
| DELETE | /api/products/{id} | Удалить |

### Auth
| Метод | URL | Описание |
|-------|-----|----------|
| POST | /api/auth/register | Регистрация по телефону |
| POST | /api/auth/login | Логин |
| POST | /api/auth/refresh | Обновить токены |
| POST | /api/auth/logout | Выход |
| GET | /api/auth/sessions | Активные сессии |
| DELETE | /api/auth/sessions/{id} | Отзыв сессии |
| DELETE | /api/auth/sessions | Отзыв всех сессий |
| GET | /api/auth/users/{id} | Пользователь по ID (для внутренних сервисов) |

### Заказы
| Метод | URL | Описание |
|-------|-----|----------|
| GET | /api/orders/user/{userId} | Заказы пользователя |
| GET | /api/orders/{id} | По ID |
| POST | /api/orders | Создать заказ |
| PATCH | /api/orders/{id}/status | Обновить статус |

## Примеры

```bash
# Регистрация (телефон обязателен)
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"phone":"+375291234567","password":"secret123","name":"Иван"}'

# Логин
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"phone":"+375291234567","password":"secret123"}'

# Создание категории
curl -X POST http://localhost:8080/api/categories \
  -H "Content-Type: application/json" \
  -d '{"name":"Электроника","description":"Техника"}'

# Создание заказа (userId из ответа register/login)
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"shippingAddress":"Минск, ул. Примерная 1","items":[{"productId":1,"quantity":2}]}'
```

## Конфигурация JWT

В `auth-service` (переменные окружения):

- `JWT_SECRET` — секрет для подписи (минимум 256 бит)
- `JWT_ACCESS_EXPIRATION_MS` — срок access токена (по умолчанию 15 мин)
- `JWT_REFRESH_EXPIRATION_MS` — срок refresh токена (по умолчанию 7 дней)

## Структура проекта

```
web-shop/
├── docker-compose.yml
├── init-databases.sql
├── frontend/              # Фронтенд (для размещения React, Vue и т.д.)
└── backend/
    ├── api-gateway/
    ├── auth-service/      # JWT, refresh, сессии, регистрация по телефону
    ├── category-service/
    ├── product-service/
    └── order-service/
```
