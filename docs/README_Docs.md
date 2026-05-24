# Документация API

## 📖 Обзор

Документация API системы управления банковскими картами. API построен на REST принципах, использует JWT для аутентификации и возвращает данные в формате JSON.

**Базовый URL:** `http://localhost:8080/api`

**Swagger UI:** `http://localhost:8080/api/swagger-ui.html`

**OpenAPI спецификация:** `http://localhost:8080/api/api-docs`

---

## 🔐 Аутентификация

API использует **JWT (JSON Web Token)** для аутентификации.

### Схема авторизации
Authorization: Bearer <your-jwt-token>

### Процесс аутентификации

1. Регистрация нового пользователя (`POST /auth/register`)
2. Логин (`POST /auth/login`) → получение JWT токена
3. Добавление токена в заголовок Authorization для всех защищённых запросов

---

## 📋 DTO Схемы

### RegisterRequest

Запрос на регистрацию нового пользователя.

```json
{
  "email": "user@example.com",
  "password": "password123",
  "fullName": "John Doe"
}
```
## AuthenticationRequest
Запрос на аутентификацию.
```json
{
  "email": "user@example.com",
  "password": "password123"
}
```
## AuthenticationResponse
Ответ после успешной аутентификации.
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJyb2xlIjoiUk9MRV9VU0VSIiwidXNlcklkIjoyLCJzdWIiOiJqb2huQGV4YW1wbGUuY29tIiwiaWF0IjoxNzM3NjYwMDAwLCJleHAiOjE3Mzc3NDY0MDB9.xxx",
  "email": "user@example.com",
  "role": "ROLE_USER"
}
```
## CardRequest
Запрос на создание карты (только для ADMIN).
```json
{
  "cardNumber": "4532015112830366",
  "cardHolderName": "JOHN DOE",
  "expiryDate": "2028-12-31",
  "initialBalance": 1000.00
}
```
## CardResponse
Ответ с данными карты.
```json
{
  "id": 1,
  "cardNumberMasked": "**** **** **** 0366",
  "cardHolderName": "JOHN DOE",
  "expiryDate": "2028-12-31",
  "status": "ACTIVE",
  "balance": 1000.00,
  "createdAt": "2026-05-24T10:30:00Z",
  "isExpired": false,
  "canTransact": true
}
```
## CardStatusUpdateRequest
Запрос на обновление статуса карты.
```json
{
  "status": "BLOCKED"
}
```
## TransferRequest
Запрос на перевод средств между своими картами.
```json
{
  "fromCardId": 1,
  "toCardId": 2,
  "amount": 100.00,
  "description": "Monthly transfer"
}
```
## TransferResponse
Ответ с данными перевода.
```json
{
  "id": 1,
  "fromCardId": 1,
  "fromCardMasked": "**** **** **** 0366",
  "toCardId": 2,
  "toCardMasked": "**** **** **** 4444",
  "amount": 100.00,
  "transferDate": "2026-05-24T10:35:00Z",
  "description": "Monthly transfer"
}
```
## UserResponse
Ответ с данными пользователя (только для ADMIN).
```json
{
  "id": 1,
  "email": "user@example.com",
  "fullName": "John Doe",
  "role": "ROLE_USER",
  "enabled": true,
  "createdAt": "2026-05-24T10:00:00Z",
  "cardsCount": 2
}
```
## PageResponse
Ответ с пагинированным списком.
```json
{
  "content": [],
  "pageNumber": 0,
  "pageSize": 10,
  "totalElements": 25,
  "totalPages": 3,
  "first": true,
  "last": false
}
```
## ErrorResponse
Ответ с ошибкой.
```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid input parameters",
  "path": "/api/cards",
  "timestamp": "2026-05-24T10:30:00Z",
  "validationErrors": {
    "cardNumber": "Card number must be 16 digits"
  }
}
```
## 🎯 Статусы
### Статусы карт (CardStatus)
| Статус | Значение | Описание |
|------------|--------|------------|
| ACTIVE | "ACTIVE" | Основной язык программирования |
| BLOCKED | "BLOCKED" | Карта заблокирована, переводы запрещены |
| EXPIRED | 	"EXPIRED" | Срок действия истёк, операции запрещены |

### Роли пользователей (Role)
| Роль | Значение | Описание |
|------------|--------|------------|
| ROLE_USER | "ROLE_USER" | Обычный пользователь |
| ROLE_ADMIN | "ROLE_ADMIN" | Администратор |

## 🔢 HTTP Статус коды
| Роль | Значение |
|------|----------|
|200| OK - Запрос выполнен успешно|
|204| No Content - Запрос выполнен, тело ответа пусто|
|400| Bad Request - Неверные параметры запроса или ошибка валидации|
|401| Unauthorized - Отсутствует или неверный JWT токен|
|403| Forbidden - Недостаточно прав для доступа к ресурсу|
|404| Not Found - Запрашиваемый ресурс не найден|
|409| Conflict - Конфликт данных (email уже существует и т.д.)|
|500| nternal Server Error - Внутренняя ошибка сервера|

## 📝 Параметры пагинации и сортировки
### Для эндпоинтов, возвращающих списки, доступны следующие параметры:
| Параметр | Тип     | По умолчанию | Описание |
|------|---------|---|----------|
| page | integer | 0 | Номер страницы (начиная с 0)|
| size | integer | 10 | Количество элементов на странице|
| sortBy | string | createdAt | Поле для сортировки|
| direction | string | desc | Направление сортировки (asc/desc)|

## ✅ Валидация
### Номера карт
Номера карт проходят проверку по алгоритму Луна (Luhn).

Примеры валидных номеров:

- Visa: 4532015112830366

- MasterCard: 5555555555554444

- American Express: 378282246310005

- Discover: 6011111111111117

Примеры невалидных номеров:

- Любой номер, не проходящий Luhn проверку

- Номера с буквами или спецсимволами

- Номера длиной не 16 цифр

### Суммы переводов

| Параметр | Минимум | Максимум   |
|------|--------|------------|
|Максимум| 0.01 | 1,000,000  |

## 🔒 Ограничения и правила

1. Карты могут быть созданы только администратором

2. Блокировку карты может запросить владелец, разблокировку - только администратор

3. Баланс карты не может быть отрицательным

4. Срок действия карты должен быть в будущем

5. Пользователь должен быть активен для выполнения операций

## 📌 Примечания

- JWT токен действителен 24 часа

- Токен должен передаваться в заголовке Authorization: Bearer <token>

- Номера карт хранятся в зашифрованном виде (AES/GCM)

- В ответе всегда возвращается маскированный номер карты

- Все эндпоинты, кроме /auth/*, требуют аутентификации