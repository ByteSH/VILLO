# VILLO — Village House Booking System

REST backend for listing and booking village houses in rural India.
Built as a production-style learning project: real layered architecture, real DB, real logging.

## Tech Stack

| Layer | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2 (Spring Web MVC) |
| Persistence | Spring Data JPA / Hibernate |
| Database | MySQL 8 |
| Logging | SLF4J + Logback (console + rolling file) |
| Build | Maven (wrapper included) |
| Boilerplate | Lombok |

## Requirements

- Java 21+
- MySQL 8 running locally

## Database Setup

```sql
CREATE DATABASE villodb CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

## Running Locally

Configuration is fully environment-driven — no credentials in the repo.

**PowerShell (Windows):**

```powershell
$env:DB_HOST="localhost"
$env:DB_PORT="3306"
$env:DB_NAME="villodb"
$env:DB_USER="root"
$env:DB_PASS="your_password"
$env:APP_PORT="8080"

./mvnw spring-boot:run
```

Environment variables are only valid for the current terminal session.
In IntelliJ: *Run → Edit Configurations → Environment variables*.

| Variable | Default | Purpose |
|---|---|---|
| `DB_HOST` | `localhost` | MySQL host |
| `DB_PORT` | `3306` | MySQL port |
| `DB_NAME` | `villodb` | Database name |
| `DB_USER` | `root` | Database user |
| `DB_PASS` | *(empty)* | Database password |
| `APP_PORT` | `8080` | HTTP port |
| `LOG_PATH` | `logs` | Directory for log files |
| `JWT_SECRET` | dev secret | HS256 signing key (min 32 chars) |
| `SUPABASE_URL` | — | Supabase project URL |
| `SUPABASE_SERVICE_KEY` | — | Supabase service_role key (server side only) |
| `SUPABASE_BUCKET` | `villo-property-images` | Public storage bucket for property images |

## API

Full reference with request/response examples and test cases: [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md)

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/public/health-check` | — | Liveness check |
| GET | `/api/properties?city=` | — | Active properties list |
| GET | `/api/properties/{id}` | — | Property detail |
| GET | `/api/properties/{id}/reviews?page=&size=` | — | Paginated reviews |
| GET | `/api/properties/{id}/availability?checkIn=&checkOut=` | — | Date availability + price quote |
| POST | `/api/auth/register` | — | Register GUEST/HOST (sends OTP) |
| POST | `/api/auth/login` | — | Send LOGIN OTP |
| POST | `/api/auth/login/verify` | — | Verify OTP -> JWT |
| GET | `/api/auth/me` | JWT | Current user |
| POST | `/api/properties` | HOST | Create property (DRAFT) |
| PUT | `/api/properties/{id}` | HOST | Update own property |
| PATCH | `/api/properties/{id}/status` | HOST | Change status (DRAFT/ACTIVE/INACTIVE) |
| GET | `/api/host/properties` | HOST | Own properties incl. DRAFT |
| POST | `/api/properties/{id}/images` | HOST | Upload image (multipart `file`, JPEG/PNG/WEBP, max 5MB) |
| DELETE | `/api/properties/{id}/images/{imageId}` | HOST | Delete image (DB row + Supabase object) |
| PATCH | `/api/properties/{id}/images/{imageId}/cover` | HOST | Set cover image |
| POST | `/api/bookings` | JWT | Create booking (overlap check, PENDING) |
| GET | `/api/bookings/my` | JWT | My bookings |
| GET | `/api/bookings/{id}` | JWT | Booking detail (guest or host) |
| PATCH | `/api/bookings/{id}/cancel` | JWT | Guest cancels own booking |
| GET | `/api/host/bookings` | HOST | Bookings on own properties |
| PATCH | `/api/host/bookings/{id}/confirm` | HOST | Confirm or reject a PENDING booking |
| POST | `/api/bookings/{id}/review` | JWT | Review own COMPLETED booking (once) |
| GET | `/api/reviews/my` | JWT | Reviews written by me |
| GET | `/api/admin/stats` | ADMIN | Dashboard counts |
| PATCH | `/api/admin/properties/{id}/approve` | ADMIN | Approve property (set ACTIVE) |

## Logging

- Console + file (`logs/villo.log`)
- Size + time based rotation: 10MB per file, daily rollover, gzip, 30 days, 1GB cap
- Path configurable via `LOG_PATH` (e.g. `/var/log/villo` in Docker)

## Build & Test

```bash
./mvnw clean verify
```

`mvnw test` boots the full Spring context, so it needs the same MySQL environment variables as the app.
Run it from the same terminal where `DB_*` variables are set.

## Project Structure

```
src/main/java/com/connect/villo/
├── VilloApplication.java
├── config/          # startup hooks, web/security config
└── controller/      # REST endpoints
src/main/resources/
├── application.yaml
└── logback-spring.xml
```

## Roadmap

- [x] Project bootstrap, logging, health check
- [ ] Domain model: `User`, `Property`, `PropertyImage`, `Booking`, `Review`
- [ ] Property listing + detail APIs
- [ ] Image upload (Supabase Storage / S3 behind a `StorageService` interface)
- [ ] Authentication (JWT, roles: GUEST / HOST / ADMIN)
- [ ] Booking with date-overlap validation
- [ ] Metrics (Actuator + Prometheus) and Grafana dashboards
