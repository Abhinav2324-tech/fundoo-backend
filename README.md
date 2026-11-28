# Fundoo Notes Backend

The REST API for Fundoo Notes. It manages accounts, private notes, labels, scheduled email reminders, and Excel imports. The stack includes Java, Spring Boot, Spring Security, Spring Data JPA, Flyway, Spring Batch, and Apache POI.

[Browse the backend source on develop](https://github.com/Abhinav2324-tech/fundoo-backend/tree/develop) · [Frontend setup](https://github.com/Abhinav2324-tech/fundoo-frontend)

## Features

- Six-digit email verification and password reset codes, plus token-based sign-in. Codes are single-use, expire after 10 minutes, and allow up to five wrong guesses.
- An optional admin email alert for repeated failed sign-ins and code attempts. The server also slows repeated attempts against the same account.
- Note creation and editing, colors, pinning, labels, keyword search, Archive, and Trash.
- Scheduled email reminders with optional RabbitMQ dispatch and optional Redis caching for revoked session tokens.
- Excel imports with a downloadable template, background processing, and row-level validation results.

## Quick start

Install Java 17 or later and set `JAVA_HOME`. The repository includes Maven Wrapper. Use Docker Compose to run Mailpit, or run a local SMTP test server on port `1025`. GitHub access is required to clone the private repository. The source is on `develop`.

~~~powershell
git clone --branch develop https://github.com/Abhinav2324-tech/fundoo-backend.git
cd fundoo-backend
docker compose up -d mailpit
.\mvnw.cmd spring-boot:run
~~~

On macOS or Linux, use `./mvnw spring-boot:run`. The API listens on `http://localhost:8080/api`. Flyway applies the database migrations on startup. The default H2 database is stored locally under `data/`.

Start the [frontend](https://github.com/Abhinav2324-tech/fundoo-frontend) and register an account. Open the verification email in [Mailpit](http://127.0.0.1:8025/) and enter the six-digit code before signing in.

### Use MySQL locally

From the backend directory, start MySQL and Mailpit. Wait for MySQL to finish initializing before starting Spring Boot. The credentials below match the local Compose defaults.

~~~powershell
docker compose up -d mysql mailpit
$env:FUNDOO_DB_URL = 'jdbc:mysql://127.0.0.1:3306/fundoo_notes'
$env:FUNDOO_DB_USER = 'fundoo'
$env:FUNDOO_DB_PASSWORD = 'fundoo-local-db'
.\mvnw.cmd spring-boot:run
~~~

Use the host port and password you configured in Compose if you changed `FUNDOO_LOCAL_MYSQL_PORT` or `FUNDOO_LOCAL_DB_PASSWORD`.

### Send emails to a real inbox

Mailpit captures local verification, password reset, and reminder messages. To deliver them to Gmail or another real inbox, configure an SMTP provider instead of Mailpit. Set the host, port, credentials, and encryption options your provider supplies, and set `FUNDOO_MAIL_FROM` to a sender address the provider authorizes. Keep real credentials in environment variables or a secret manager.

To enable admin alerts, set `FUNDOO_ADMIN_EMAIL` to the address that should receive them. The backend sends one alert per source and activity when five failures occur within 15 minutes. The sign-in throttle limits repeated failures for the same source and account. These counters are held in memory on each backend instance.

## Environment variables

| Variable | Default | Purpose |
| --- | --- | --- |
| `FUNDOO_DB_URL` | Local H2 file under `./data/fundoo` | JDBC URL |
| `FUNDOO_DB_USER`, `FUNDOO_DB_PASSWORD` | `sa`, empty | Database credentials |
| `FUNDOO_WEB_ORIGIN` | `http://localhost:5173` | Frontend origin for CORS and email links |
| `FUNDOO_SMTP_HOST`, `FUNDOO_SMTP_PORT` | `localhost`, `1025` | SMTP service |
| `FUNDOO_SMTP_USER`, `FUNDOO_SMTP_PASSWORD` | Empty | SMTP credentials |
| `FUNDOO_SMTP_AUTH`, `FUNDOO_SMTP_STARTTLS` | `false`, `false` | SMTP authentication and required STARTTLS when enabled |
| `FUNDOO_SMTP_SSL` | `false` | Use implicit TLS if required by the provider |
| `FUNDOO_ADMIN_EMAIL` | Empty | Email address for repeated authentication failure alerts |
| `FUNDOO_MAIL_FROM` | `notes@fundoo.local` | Outgoing sender |
| `FUNDOO_REMINDER_WORKER_ENABLED`, `FUNDOO_REMINDER_POLL_INTERVAL` | `true`, `PT20S` | Enable email reminder processing and set its polling interval |
| `FUNDOO_RABBITMQ_ENABLED` | `false` | Dispatch due reminder jobs through RabbitMQ |
| `FUNDOO_RABBITMQ_HOST`, `FUNDOO_RABBITMQ_PORT` | `localhost`, `5672` | RabbitMQ connection |
| `FUNDOO_RABBITMQ_USER`, `FUNDOO_RABBITMQ_PASSWORD` | `guest`, `guest` | RabbitMQ credentials |
| `FUNDOO_REDIS_ENABLED` | `false` | Use Redis to cache revoked sessions |
| `FUNDOO_REDIS_HOST`, `FUNDOO_REDIS_PORT` | `localhost`, `6379` | Redis connection |
| `FUNDOO_IMPORT_WORKER_ENABLED` | `true` | Enable background Excel import processing |
| `FUNDOO_LOG_LEVEL` | `INFO` | Log level for application classes |

To try the optional Redis and RabbitMQ integrations, run `docker compose up -d redis rabbitmq` and set both enable flags to `true`. For the supplied broker, use `fundoo` and `fundoo-local-queue` unless you changed `FUNDOO_LOCAL_RABBITMQ_PASSWORD`. When RabbitMQ is disabled, the reminder worker sends email directly. In-app pop-ups and the chime run in the signed-in frontend.

## API reference

All paths below are relative to `/api`. Login returns a `token`, `expiresIn` in seconds, and the user's profile. Send `Authorization: Bearer <token>` on protected requests.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/auth/register` | Create an account using `displayName`, `email`, and `password` |
| POST | `/auth/verify-email`, `/auth/resend-verification` | Verify with `email` and six-digit `code`, or request a new code with `email` |
| POST | `/auth/forgot-password`, `/auth/reset-password` | Request a code with `email`, or reset with `email`, `code`, and a new `password` |
| POST | `/auth/login`, `/auth/logout` | Start or revoke a session |
| GET | `/auth/me` | Get the signed-in profile |
| GET, POST | `/notes` | List notes or create a note using `title`, `content`, and optional `color` |
| GET, PUT, DELETE | `/notes/{id}` | Read, edit, or permanently delete a note. Permanent deletion requires it to be in Trash. |
| PATCH | `/notes/{id}/state` | Apply an `action` such as `PIN`, `UNPIN`, `ARCHIVE`, `UNARCHIVE`, `TRASH`, or `RESTORE` |
| GET, POST | `/labels` | List labels or create a label using `name` |
| PUT, DELETE | `/labels/{id}` | Rename or remove a label |
| PUT | `/notes/{id}/labels` | Replace a note's labels with an array of `labelIds` |
| GET | `/notes/reminders` | List notes with scheduled or sent reminders |
| PUT, DELETE | `/notes/{id}/reminder` | Schedule with a future ISO 8601 `at` timestamp or clear the reminder |
| GET, POST | `/imports` | List recent imports or upload a `.xlsx` workbook using multipart field `file` |
| GET | `/imports/{id}`, `/imports/template` | View an import result or download the Excel template |

`GET /notes` accepts `status` (`ACTIVE`, `ARCHIVED`, or `TRASHED`), `q` for a keyword, and `labelId`. The default status is `ACTIVE`. Excel uploads support up to 2 MB and 500 note rows. Completed imports can include row errors alongside successfully added notes.

## Build and test

~~~powershell
.\mvnw.cmd clean verify
~~~

On macOS or Linux, use `./mvnw clean verify`. The integration tests use an in-memory H2 database and a test mail sender. The executable JAR is built under `target/`.

## Project layout

- `src/main/java/com/bridgelabz/fundoonotes/` contains controllers, DTOs, services, models, repositories, security, and configuration.
- `src/main/resources/application.yml` defines defaults and environment variable bindings.
- `src/main/resources/db/migration/` contains Flyway migrations.
- `src/test/` contains integration tests. `compose.yml` defines the local supporting services.

## Git workflow

Start work from the latest `develop`. Create a branch such as `feature/UC1/account-authentication-api`, commit with the `[Abhinav]:` prefix, push the branch, and merge its pull request into `develop`. The default `main` branch holds this README.
