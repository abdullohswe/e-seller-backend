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

## Test without Uzum (mock server)

The `dev` profile runs a fake Uzum server inside the backend, so you can try the whole app with no Uzum account and no Telegram.

```bash
docker compose up -d db
./gradlew bootRun --args='--spring.profiles.active=dev'
# or everything in Docker: SPRING_PROFILES_ACTIVE=dev docker compose up --build
```

Then start the mini app (`npm run dev` in e-seller-front) and open http://localhost:5173 in a normal browser.

What the `dev` profile does:

- Uzum calls go to `http://localhost:8080/mock-uzum/...` instead of the real Uzum.
- `/api` calls **without** Telegram `initData` log in as a test user (id `100000001`). With real `initData` you are still yourself.
- No `ENCRYPTION_KEY` or `BOT_TOKEN` needed. The bot stays off unless you set `BOT_TOKEN` and `BOT_ENABLED=true`.
- Fake data lives in memory. It resets when the app restarts.

**Never use the `dev` profile in production.** The backend logs a warning when it is on.

### Online demo (Render, free)

`render.yaml` + `demo/Dockerfile` put the mini app and the backend (dev profile, fake Uzum) in one service, with a free Postgres.
Open https://render.com/deploy?repo=https://github.com/abdullohswe/e-seller-backend/tree/claude/project-thread-57p75r, sign in with GitHub, click **Deploy Blueprint**.
When it is live, open the `e-seller-demo` URL on any phone or browser.

- Free services sleep after 15 minutes without visits. The first visit after that takes about a minute.
- Render deletes free databases after 30 days. Delete and deploy the Blueprint again if that happens.
- Fake data only, and everyone with the link is the same test user. Don't share it widely.

### Test tokens

| Token | Result when you connect a shop |
| --- | --- |
| `test-token` | 2 shops: "Demo Kiyim Do'koni" (1001), "Demo Gadgets" (1002) |
| `test-token-one` | 1 shop: "Kichik Do'kon" (1003) |
| `test-token-empty` | No shops → `no_shops` error |
| `test-token-down` | Uzum answers 503 → `uzum_unavailable` error |
| anything else | `404 Token not found` → `invalid_token` error |

Reviews and questions (unofficial cabinet API) use `Authorization: Bearer test-cabinet`.

Shops have products with SKUs in stock, low (≤ 5) and out of stock, plus some reviews (1 to 5 stars) and buyer questions in Uzbek and Russian.

### Fake Uzum endpoints

| Method | Path under `/mock-uzum` | What |
| --- | --- | --- |
| GET | `/api/seller-openapi/v1/shops` | Shops of the token |
| GET | `/api/seller-openapi/v1/product/shop/{shopId}?page&size&searchQuery` | Products with `skuList[].quantityActive` (FBO) and `quantityFbs` |
| GET / PUT | `/api/seller-openapi/v2/fbs/sku/stocks` | FBS stock of all SKUs / set it |
| GET | `/api/seller/product-reviews?shopId&page&size` | Reviews, newest first |
| POST | `/api/seller/product-reviews/{id}/reply` | Body `{"content":"..."}` |
| GET | `/api/seller/questions?shopId&page&size` | Buyer questions, newest first |
| POST | `/api/seller/questions/{id}/answer` | Body `{"content":"..."}` |

The OpenAPI shapes follow the community guide. The cabinet paths are our guess until we capture the real calls from the seller cabinet; update the mock and the client together then.

### Simulate events (for alerts)

```bash
curl localhost:8080/mock-uzum/control                                   # tokens, shops, counts
curl -X POST localhost:8080/mock-uzum/control/stock -H 'Content-Type: application/json' \
     -d '{"skuId":2001011,"fbo":0,"fbs":0}'                             # SKU runs out
curl -X POST localhost:8080/mock-uzum/control/reviews -H 'Content-Type: application/json' \
     -d '{"shopId":1001,"rating":1,"text":"Yomon sifat"}'                # new review
curl -X POST localhost:8080/mock-uzum/control/questions -H 'Content-Type: application/json' \
     -d '{"shopId":1002,"text":"Kafolat bormi?"}'                        # new question
curl -X POST localhost:8080/mock-uzum/control/reset                     # back to start
```

SKU ids are the product id plus one digit, for example product `200101` has SKUs `2001011` to `2001014`.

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
  mock/     Fake Uzum server, only with the "dev" profile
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
