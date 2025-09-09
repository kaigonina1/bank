Bank Cards API — Документация

Краткое описание
Bank Cards API — REST-сервис для управления банковскими картами, пользователями и переводами между картами.  
Поддерживает регистрацию/аутентификацию через JWT, операции с картами (создание, изменение статуса, управление балансом), переводы и просмотр истории переводов.

Основные сущности
- **User** — пользователь системы (роли: USER, ADMIN).
- **Card** — банковская карта (id, зашифрованный номер, баланс, статус: ACTIVE/BLOCKED/EXPIRED, владелец).
- **Transfer** — запись перевода между картами (сумма, источник, цель, статус).

Возможности (high-level)
- Регистрация / логин (JWT).
- Создание карты для пользователя.
- Получение списка карт (для юзера и для админа).
- Изменение статуса карты (ADMIN ограничение).
- Пополнение/списание баланса карты.
- Перевод между картами (с проверками: активность карты, баланс, нельзя перевести на ту же карту).
- Получение маскированного номера карты.
- Проверка активности/истечения карты.

Авторизация
1. `POST /auth/login` — отправить JSON `{ "username": "...", "password": "..." }`
2. В ответе получить `token`. Для защищённых эндпоинтов добавлять заголовок:

Authorization: Bearer <token>

Важные эндпоинты
- `POST /auth/register` — регистрация
- `POST /auth/login` — логин, получение JWT
- `GET /cards` — (ADMIN) получить все карты (с пагинацией)
- `POST /cards` — создать карту (нужен токен)
- `GET /cards/user/{userId}` — получить карты пользователя
- `GET /cards/{id}` — получить карту по id
- `PUT /cards/{id}/status` — обновить статус карты (тело: статус + роль)
- `PUT /cards/{id}/balance` — обновить баланс (тело: amount)
- `GET /cards/{id}/masked` — получить маскированный номер
- `POST /cards/transfer` — перевод между картами (тело: fromCardId, toCardId, amount, userId, description)
- `GET /transfers` — список переводов (с пагинацией)

Примеры curl
Login:

curl -X POST "http://localhost:8080/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"user1","password":"secret"}'


Создать карту:

curl -X POST "http://localhost:8080/cards" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"cardHolder":"John Doe"}'


Сделать перевод:

curl -X POST "http://localhost:8080/cards/transfer" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"fromCardId":1,"toCardId":2,"amount":50,"userId":1,"description":"Payment"}'