# e-seller backend

Backend and Telegram bot for the Uzum seller mini app: stock alerts, and one inbox for reviews and buyer questions.
The mini app (React) lives in a separate repo.

**Stack:** Java 21, Spring Boot 3.5, TelegramBots 10, PostgreSQL 16, Flyway, Gradle.

## 1. Create the bot (once)

1. Open [@BotFather](https://t.me/BotFather) → `/newbot` → pick a name and username. Copy the token.
2. The mini app needs a public **HTTPS** URL. For local testing use a tunnel (for example `cloudflared tunnel --url http://localhost:5173` or ngrok) and put that URL in `WEBAPP_URL`.
3. Optional: BotFather → `/mybots` → your bot → *Bot Settings* → *Configure Mini App* → same URL.
   The backend also sets the chat menu button to `WEBAPP_URL` on start.

## 2. Run locally

Needs Java 21 and PostgreSQL 16 (or Docker).

```bash
cp .env.example .env            # fill BOT_TOKEN, WEBAPP_URL, ENCRYPTION_KEY
docker compose up -d db         # or your own PostgreSQL with a database "uzum"
export $(grep -v '^#' .env | xargs)
./gradlew bootRun               # http://localhost:8080/api/health
```

`BOT_TOKEN` is needed for mini app login (it signs Telegram `initData`). Without it the bot does not start and every `/api` call except health returns 401.
The app does not start without `ENCRYPTION_KEY`.

Everything in Docker: `docker compose up --build`.

## Tests

```bash
./gradlew test                  # needs PostgreSQL on localhost:5432 (db "uzum", postgres/postgres); uses the "test" profile, no real tokens
```

GitHub Actions runs the tests on every push and pull request.

## Environment variables

| Name | What |
| --- | --- |
| `BOT_TOKEN` | Token from BotFather. Empty = bot off |
| `BOT_USERNAME` | Bot username, without @ |
| `WEBAPP_URL` | Public HTTPS URL of the mini app |
| `ENCRYPTION_KEY` | **Required**, 32+ characters. Encrypts sellers' Uzum tokens. Generate: `openssl rand -base64 32` |
| `BOT_ENABLED` | `false` keeps the bot off but still checks logins with `BOT_TOKEN`. Default `true` |
| `UZUM_API_URL` | Uzum OpenAPI base URL, default `https://api-seller.uzum.uz/api/seller-openapi` |
| `DATABASE_URL` | JDBC URL, default `jdbc:postgresql://localhost:5432/uzum` |
| `DATABASE_USER` / `DATABASE_PASSWORD` | DB login, default `postgres` / `postgres` |
| `CORS_ORIGINS` | Origins allowed to call `/api`, default `http://localhost:5173` |
| `PORT` | HTTP port, default 8080 |

## API

All `/api` calls except `/api/health` need the header `X-Telegram-Init-Data` with `window.Telegram.WebApp.initData`.
The backend checks its signature with the bot token. Bad, missing or older than 24 hours → `401`.

| Method | Path | What |
| --- | --- | --- |
| GET | `/api/health` | `{"status":"ok"}`, no login |
| GET | `/api/me` | User (created on first call, language from Telegram) and their shops |
| GET | `/api/shops` | Shops of the user |
| POST | `/api/shops/connect` | Body `{"apiToken":"..."}`. Checks the token with Uzum `GET /v1/shops`, saves every shop it opens, token encrypted. Errors: `400 invalid_token`, `400 no_shops`, `502 uzum_unavailable` |
| DELETE | `/api/shops/{id}` | Removes the shop, its token and all its data. `404` if not yours |

Tokens never leave the server: responses only show shop id, name, threshold and status.

## Structure

```
src/main/java/uz/sellerbot
  auth/     Telegram initData check, login filter, @CurrentUser
  bot/      Telegram bot (/start, /help, menu button), texts in Uzbek and Russian
  config/   App settings, CORS
  crypto/   AES-256-GCM encryption for Uzum tokens
  shop/     Connect / list / remove shops
  user/     Users, /api/me
  uzum/     Uzum OpenAPI client
  web/      /api/health
src/main/resources/db/migration   Flyway SQL (V1__init.sql = all MVP tables)
```

## Done so far (step 1)

- Spring Boot app with `GET /api/health`
- Database schema: users, shops, sku_stock, reviews, questions, alerts_log
- Bot: `/start` (Uzbek or Russian, "Open app" button), `/help`, menu button opens the mini app

## Done in step 2

- Mini app login with Telegram `initData` (HMAC check, 24 hour limit), user created on first visit
- Connect shop with Uzum API token: checked with Uzum, stored encrypted (AES-256-GCM)
- List and remove shops (removing deletes the token)

Next: step 3, stock list and low / out of stock alerts.
