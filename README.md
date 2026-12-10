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

## API

| Method | Path | Description |
|---|---|---|
| GET | `/public/health-check` | Liveness check |

```json
{ "status": "OK", "app": "VILLO", "timestamp": "2026-12-10T09:00:00Z" }
```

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
