# Run it on your PC and test every component

## Option A: Docker Desktop (easiest)

You only need **Docker Desktop** (Windows/Mac: https://www.docker.com/products/docker-desktop/).
On Windows, accept the WSL 2 option during install, then start Docker Desktop and wait until it says "running".

1. Unzip the project and open a terminal **in the `food-expiry-monitor` folder**.
2. Create your settings file (the defaults work as-is):
   - Windows (PowerShell / CMD): `copy .env.example .env`
   - Mac / Linux: `cp .env.example .env`
3. Start everything (the first run downloads and builds, about 5 to 10 minutes):
   `docker compose up --build`
4. Wait until the log shows `Started FoodExpiryApplication`. Then open:

| What | URL |
|---|---|
| The app | http://localhost:3000 |
| Test email inbox (Mailpit) | http://localhost:8025 |
| API docs (Swagger UI) | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |

To stop, press `Ctrl+C`, or run `docker compose down`. Your data is kept.
To wipe the database as well, run `docker compose down -v`.

**If a port is already in use** (e.g. you already have MySQL on 3306), stop that program,
or change the left-hand number of the port in `docker-compose.yml` (e.g. `"3307:3306"`).

## Option B: Without Docker

Install **Java 21 (JDK)**, **Maven 3.9+**, **Node.js 20+** and **MySQL 8**.

1. Backend, in a terminal in the `backend` folder:
   - Mac/Linux: `DB_USERNAME=root DB_PASSWORD=<your mysql password> mvn spring-boot:run`
   - Windows PowerShell:
     `$env:DB_USERNAME="root"; $env:DB_PASSWORD="<your mysql password>"; mvn spring-boot:run`
   The `food_expiry` database is created automatically.
2. Frontend, in a second terminal in the `frontend` folder: `npm install`, then `npm run dev`.
3. Open http://localhost:5173.

Email is off in this mode. To see alert emails, run Mailpit (https://mailpit.axllent.org)
and add `EMAIL_ENABLED=true MAIL_HOST=localhost MAIL_PORT=1025 MAIL_SMTP_AUTH=false MAIL_STARTTLS=false`
to the backend command.

## Test checklist: every module

Tip: to see all three statuses at once, add items with expiry dates of **yesterday**, **today or tomorrow**, and **two weeks from now**.

### 1. Authentication
- [ ] Register at `/register` → you land on the dashboard.
- [ ] Log out (bottom left) and log in again with the same details.
- [ ] Log in with a wrong password → "Invalid email or password".
- [ ] Register a second account in a private window and confirm it can't see the first account's food.

### 2. Inventory and categories
- [ ] **Inventory → Add food**: add 5+ items with the expiry dates from the tip above, in different categories.
- [ ] Edit an item and change its expiry date → its status badge updates.
- [ ] Filter by status (Fresh / Expiring soon / Expired), by category, and by searching a name.
- [ ] Click **Used** on one item and **Wasted** on another. They move to the "Consumed" / "Wasted" tabs, where **Restore** brings them back.
- [ ] **Categories**: add, rename and delete one. Its items become "Uncategorized"; they aren't deleted.

### 3. Dashboard and expiry monitoring
- [ ] The counts for Fresh / Expiring soon / Expired match your items. Clicking a card opens the filtered inventory.
- [ ] **Alerts & Settings**: change "Expiring soon means within" from 3 to 14 days and save → more items count as expiring soon on the dashboard.

### 4. Notifications
- [ ] **Alerts & Settings → Check & send now** → "Sent N alert(s) via EMAIL".
- [ ] Open http://localhost:8025 to see the email listing your expiring and expired items.
- [ ] Click **Check & send now** again → "No new alerts to send". Reminders repeat only after your **Remind me** interval.
- [ ] Set **Remind me** to *Every hour*. About an hour later (outside 22:00 to 07:00) you get a "Reminder:" email, and the history shows "sent 2×".
- [ ] Change an alerted item's expiry date and check again → it is alerted again for the new date.
- [ ] Automatic checks run every hour (`NOTIFICATION_CRON` in `.env`), except during quiet hours.

### 5. Reports
- [ ] **Reports** shows items tracked, consumed, wasted and the waste rate.
- [ ] The category chart shows a fresh / expiring / expired split per category.
- [ ] The wastage trend shows this month's used vs. wasted vs. expired counts; switch between 3, 6 and 12 months.

### 6. API (Swagger and Postman)
- [ ] Swagger: open http://localhost:8080/swagger-ui.html and run `POST /api/auth/login`. Copy the `token`,
      click **Authorize**, paste it, and try any endpoint.
- [ ] Postman: **Import** `docs/postman_collection.json`, run **Auth → Login**, then any other request.
      The token is filled in automatically.

### 7. Automated tests
- [ ] With Java 21 and Maven installed, run `mvn test` in the `backend` folder → `Tests run: 47, Failures: 0`.

### Optional: inspect the database
`docker compose exec mysql mysql -ufoodapp -pfoodapp food_expiry`
Then run `SHOW TABLES;`, `SELECT * FROM food_items;` and `SELECT * FROM notification_logs;`
