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

Without `BOT_TOKEN` the backend still runs; the bot just does not start.

Everything in Docker: `docker compose up --build`.

## Tests

```bash
./gradlew test                  # needs PostgreSQL on localhost:5432 (db "uzum", postgres/postgres)
```

GitHub Actions runs the tests on every push and pull request.

## Environment variables

| Name | What |
| --- | --- |
| `BOT_TOKEN` | Token from BotFather. Empty = bot off |
| `BOT_USERNAME` | Bot username, without @ |
| `WEBAPP_URL` | Public HTTPS URL of the mini app |
| `ENCRYPTION_KEY` | Secret for encrypting Uzum tokens (used from step 2) |
| `DATABASE_URL` | JDBC URL, default `jdbc:postgresql://localhost:5432/uzum` |
| `DATABASE_USER` / `DATABASE_PASSWORD` | DB login, default `postgres` / `postgres` |
| `CORS_ORIGINS` | Origins allowed to call `/api`, default `http://localhost:5173` |
| `PORT` | HTTP port, default 8080 |

## Structure

```
src/main/java/uz/sellerbot
  bot/      Telegram bot (/start, /help, menu button), texts in Uzbek and Russian
  config/   App settings, CORS
  web/      REST API (/api/health)
src/main/resources/db/migration   Flyway SQL (V1__init.sql = all MVP tables)
```

## Done so far (step 1)

- Spring Boot app with `GET /api/health`
- Database schema: users, shops, sku_stock, reviews, questions, alerts_log
- Bot: `/start` (Uzbek or Russian, "Open app" button), `/help`, menu button opens the mini app

Next: step 2, Telegram login (`initData` check) and saving the seller's Uzum token encrypted.
