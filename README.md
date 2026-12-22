# Опросы с аналитикой (TypeScript + Scala + PWA + Web Push)

* **frontend/** — клиент: TypeScript, React, Vite, Recharts, PWA (Service Worker, офлайн, push)
* **backend/** — сервер: Scala 3, http4s, Doobie, PostgreSQL, Flyway, JWT, Web Push (VAPID)
* **docker-compose.yml** — PostgreSQL

## Требования
JDK 17+, sbt, Node.js 20+, Docker.

## Запуск

### 1. База данных
```bash
docker compose up -d db
```

### 2. VAPID-ключи для push (один раз)
```bash
npx web-push generate-vapid-keys
```
Скопируйте Public и Private Key. Без них всё работает, кроме push-уведомлений.

### 3. Сервер
```bash
cd backend
export VAPID_PUBLIC="<public key>"
export VAPID_PRIVATE="<private key>"
sbt run
```
Windows PowerShell: `$env:VAPID_PUBLIC="..."`. В IntelliJ IDEA переменные задаются в Run Configuration → Environment variables.
Миграции БД применяются автоматически (Flyway). Сервер: http://localhost:8080/api/health

Переменные окружения (все необязательны, кроме VAPID для push):
`PORT`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `VAPID_PUBLIC`, `VAPID_PRIVATE`, `VAPID_SUBJECT`.

### 4. Клиент
```bash
cd frontend
npm install
npm run dev          # разработка: http://localhost:5173 (запросы /api проксируются на :8080)
```

### 5. Проверка PWA и push
Service Worker активен только в production-сборке:
```bash
npm run build
npm run preview      # http://localhost:5173
```
1. Зарегистрируйтесь, создайте опрос, нажмите «Опубликовать».
2. На панели «Мои опросы» нажмите «Включить push-уведомления» и разрешите их.
3. Откройте ссылку опроса (/s/<slug>) в другом окне/режиме инкогнито и отправьте ответ — владельцу придёт push.
4. Офлайн: откройте опрос, в DevTools → Network включите Offline, отправьте ответ — он сохранится в IndexedDB и уйдёт при появлении сети.
5. Установка: иконка «Установить» в адресной строке (DevTools → Application → Manifest).

## Открытие в IntelliJ IDEA
* **backend**: File → Open → папка `backend` (плагин Scala, импорт sbt).
* **frontend**: File → Open → папка `frontend` (или добавьте как модуль: File → Project Structure → Modules).
  Включите Node.js и TypeScript в Settings → Languages & Frameworks.

## REST API
| Метод | Путь | Описание |
|---|---|---|
| POST | /api/auth/register, /api/auth/login | регистрация, вход (JWT) |
| GET/POST | /api/surveys | свои опросы / создать |
| GET/DELETE | /api/surveys/{id} | опрос / удалить |
| POST | /api/surveys/{id}/publish, /close | опубликовать / закрыть |
| GET | /api/surveys/{id}/analytics | аналитика |
| GET | /api/surveys/{id}/export.csv | выгрузка CSV |
| GET | /api/public/surveys/{slug} | опрос для респондента |
| POST | /api/public/surveys/{slug}/responses | отправить ответ |
| GET | /api/push/key | публичный VAPID-ключ |
| POST | /api/push/subscribe, /unsubscribe | push-подписка |
| GET/POST | /api/notifications, /api/notifications/read | уведомления |

## Структура БД
`users`, `surveys`, `questions`, `responses`, `answers`, `push_subscriptions`, `notifications` — см. `backend/src/main/resources/db/migration/V1__init.sql`.
