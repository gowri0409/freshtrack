# FreshTrack: Smart Food Expiry Monitoring System

*Track Freshness. Reduce Waste.*

A full-stack web app for tracking food inventory and expiry dates. It sorts every item into
**Fresh**, **Expiring Soon** or **Expired**, and sends email alerts before food goes off.

| Layer | Technology |
|---|---|
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, Recharts, lucide-react icons |
| Backend | Java 21, Spring Boot 3.5, Spring Web (REST) |
| Database | MySQL 8, Spring Data JPA / Hibernate |
| Security | Spring Security, JWT (jjwt), BCrypt password hashing, Sign in with Google (OAuth2 ID token) |
| Notifications | Spring Mail (SMTP), Spring Scheduler |
| API docs | springdoc-openapi (Swagger UI), Postman collection |
| Tests | JUnit 5, Mockito, MockMvc, H2 |
| Build / deploy | Maven, npm, Docker, Docker Compose |

## Features by module

1. **Authentication**: register and log in (with a show/hide password toggle) or **Sign in with Google**; BCrypt-hashed passwords, stateless JWT. The **My profile** page edits name and mobile number, changes (or, for Google accounts, sets) the password, logs out, and deletes the account with all its data. Every query is scoped to the logged-in user, so nobody can see anyone else's food.
2. **Dashboard**: total, fresh, expiring and expired counts, a status chart, a "use these first" list and an expired list. Each card links to the filtered inventory.
3. **Food inventory**: add, edit, delete and view items, filtered by status, category or name. Items can be marked **Used** or **Wasted**, which drives the reports, and restored afterwards. Categories can be created, renamed and deleted; 8 defaults are seeded at sign-up.
4. **Expiry monitoring**: remaining days and status are computed live from the expiry date. Each user sets their own "expiring soon" window (1 to 30 days, default 3).
5. **Notifications**: an hourly scheduled job emails each user a digest. Emails are branded HTML (FreshTrack logo embedded inline, coloured expiring/expired sections, an *Open my kitchen* button) with a plain-text fallback. Each user chooses **Remind me**: once only, or every 1, 3, 6, 12 or 24 hours (default: every day). Reminders repeat until the item is marked Used or Wasted. An item always gets a fresh alert when it moves from expiring soon to expired. No automatic alerts are sent during quiet hours (22:00 to 07:00 by default). `notification_logs` keeps one row per *(item, alert type, channel)*, with the last sent time and a send count. Failed sends are not recorded, so they are retried on the next run. Changing an item's expiry date resets its alerts.
6. **Reports**: items tracked, consumed and wasted, waste rate, a category distribution by status, a monthly trend of consumed, wasted and expired-before-use items, and a list of expired items still in stock.

## Project layout

```
food-expiry-monitor/
├── backend/                 Spring Boot API
│   └── src/main/java/com/foodexpiry/
│       ├── config/          security, CORS, OpenAPI, typed app properties, Clock
│       ├── controller/      REST endpoints (/api/...)
│       ├── dto/             request/response records with validation
│       ├── entity/          JPA entities + enums
│       ├── exception/       global error handler -> consistent JSON errors
│       ├── notification/    email sender, alert digest, daily scheduler
│       ├── repository/      Spring Data repositories
│       ├── security/        JWT service and filter, UserDetails
│       └── service/         business logic (ExpiryService holds the status rules)
├── frontend/                React + TS + Tailwind SPA
│   └── src/{api,components,context,pages}
├── docs/postman_collection.json
├── docker-compose.yml
└── .env.example
```

## Running it

Step-by-step instructions and a test checklist for every module: [RUN_AND_TEST.md](RUN_AND_TEST.md).

### Option A: Docker Compose (everything)

```bash
cp .env.example .env
```

The defaults work for local testing. For a real deployment, set your own `JWT_SECRET` in `.env`. Then:

```bash
docker compose up --build
```

- App: http://localhost:3000
- API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/swagger-ui.html

### Option B: Local development

Prerequisites: Java 21, Maven 3.9+, Node 20+, and a MySQL 8 server.

1. Create a database user, or use root. The app creates the `food_expiry` schema and its tables on first start.

2. Start the backend:

   ```bash
   cd backend
   ```

   ```bash
   DB_USERNAME=root DB_PASSWORD=yourpassword mvn spring-boot:run
   ```

3. Start the frontend in another terminal. Vite proxies `/api` to `localhost:8080`:

   ```bash
   cd frontend
   ```

   ```bash
   npm install
   ```

   ```bash
   npm run dev
   ```

   Open http://localhost:5173.

### Tests

```bash
cd backend && mvn test
```

There are 47 tests: the status rules (unit), phone number formats, the notification, reminder and quiet-hours logic (Mockito), the HTML email template, and API integration tests (food, Google sign-in, password change, account deletion) with security and JPA on in-memory H2.

## Configuration

All settings are environment variables; see `backend/src/main/resources/application.yml` and `.env.example`.

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | localhost / root / root | MySQL connection |
| `JWT_SECRET` | dev-only value | **Override in production**; at least 32 characters |
| `JWT_EXPIRATION_MS` | 86400000 (24h) | Token lifetime |
| `EXPIRY_THRESHOLD_DAYS` | 3 | Default "expiring soon" window for new users |
| `NOTIFICATION_CRON` | `0 0 * * * *` | How often alerts and reminders are checked (hourly) |
| `QUIET_HOURS_START`, `QUIET_HOURS_END` | 22 / 7 | No automatic alerts in this window (server time) |
| `DEFAULT_COUNTRY_CODE` | `+91` | Added to phone numbers typed without a country code |
| `EMAIL_ENABLED` | false | Turn on SMTP email alerts |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | Gmail SMTP | SMTP settings. For Gmail, use an [App Password](https://support.google.com/accounts/answer/185833) |
| `MAIL_SMTP_AUTH`, `MAIL_STARTTLS` | true / true | Set both false for a local test server such as MailHog |
| `CORS_ALLOWED_ORIGINS` | localhost:5173, :3000 | Allowed frontend origins |
| `APP_NAME` | FreshTrack | Sender name in emails |
| `APP_URL` | http://localhost:5173 | Where email buttons link to |
| `GOOGLE_CLIENT_ID` | (none) | Enables **Sign in with Google**; see below |

### Sign in with Google

1. Open [Google Cloud Console](https://console.cloud.google.com/) → create (or pick) a project.
2. **APIs & Services → OAuth consent screen**: choose *External*, fill in the app name (FreshTrack) and your email, and add yourself as a test user.
3. **APIs & Services → Credentials → Create credentials → OAuth client ID**, type **Web application**.
   Under *Authorized JavaScript origins* add `http://localhost:5173` (and `http://localhost:3000` for Docker). No redirect URI is needed.
4. Copy the Client ID (`…apps.googleusercontent.com`) and start the backend with `GOOGLE_CLIENT_ID` set to it.

The frontend asks `/api/auth/config` for the Client ID and only shows the Google button when it is set.
The backend checks the Google ID token's signature, issuer, audience and expiry, and requires a verified email.
A Google user whose email matches an existing account is logged into that account; otherwise a new account is created.

While email is disabled, the app works normally and simply sends no alerts.
The Settings page says whether the server has email configured. Its **Check & send now**
button runs the expiry check immediately, so you can test without waiting for the schedule.

## REST API

All endpoints except `/api/auth/*` need `Authorization: Bearer <token>`.

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | Create an account, returns a JWT |
| POST | `/api/auth/login` | Log in, returns a JWT |
| POST | `/api/auth/google` | Log in / sign up with a Google ID token (`{ credential }`) |
| GET | `/api/auth/config` | App name and Google Client ID for the login page |
| GET / PUT / DELETE | `/api/users/me` | Profile and alert preferences / delete account and all data |
| PUT | `/api/users/me/password` | Change (or set) the password |
| GET / POST | `/api/categories` | List / create categories |
| PUT / DELETE | `/api/categories/{id}` | Rename / delete (its items become uncategorized) |
| GET | `/api/foods?status=&categoryId=&q=&disposition=` | List items, sorted by expiry |
| POST | `/api/foods` | Add an item |
| GET / PUT / DELETE | `/api/foods/{id}` | View / update / delete an item |
| PATCH | `/api/foods/{id}/consume` \| `/waste` \| `/restore` | Change an item's disposition |
| GET | `/api/dashboard/summary` | Dashboard counts and lists |
| GET | `/api/reports?months=6` | Statistics, distribution and trends |
| GET | `/api/notifications` | Alert history |
| GET | `/api/notifications/channels` | Which channels the server has configured |
| POST | `/api/notifications/check` | Run the expiry check for yourself now |

Errors use one JSON shape: `{ status, error, message, fieldErrors }`.

To try the API in Postman, import `docs/postman_collection.json`. Running **Register** or
**Login** stores the token for every other request.

## Status rules

With `d = expiryDate − today` and the user's threshold `t`:

- `d < 0`: **Expired**
- `0 ≤ d ≤ t`: **Expiring Soon** (an item expiring today counts as expiring soon)
- `d > t`: **Fresh**

Status is computed when it is read, never stored, so it is always current without a batch job.

## Production notes

- Set a strong `JWT_SECRET` and real database passwords.
- `spring.jpa.hibernate.ddl-auto=update` is convenient for development. For production, set `JPA_DDL_AUTO=validate` and manage the schema with Flyway or Liquibase.
- Swagger UI is public. To turn it off, set `SPRINGDOC_SWAGGER_UI_ENABLED=false` and `SPRINGDOC_API_DOCS_ENABLED=false`.
- The JWT is stored in `localStorage`, which keeps the SPA simple. For stricter XSS protection, move it to an HttpOnly cookie and add CSRF protection.
