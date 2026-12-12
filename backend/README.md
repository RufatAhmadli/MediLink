# HealthTrail — backend

Java 21 microservices on Spring Boot 4.1, built with Gradle. Each service owns its own PostgreSQL database and is reached through the gateway.

| Module | Port | Responsibility |
| --- | --- | --- |
| `gateway` | 8080 | Single public entry point; routes `/api/**` and `/fhir/**` to the services |
| `identity-service` | 8081 | Logins and tokens, patients, doctors, clinics and labs, subscription plans |
| `lab-service` | 8082 | Incoming test orders, publishing digitally signed results |
| `records-service` | 8083 | Results, timeline, visit summaries, doctor's results inbox, FHIR endpoints |
| `consent-service` | 8084 | Access requests, QR share tokens, revoking access, tamper-evident access log |
| `booking-service` | 8085 | Availability, appointments, organic-booking commission, revenue report |
| `shared-lib` | — | Base entity, id generator, test helpers |

`buildSrc/` holds the build settings every module shares (Java version, Spring Boot version, common dependencies).

## Build and test

Tests start a real PostgreSQL in Docker (Testcontainers), so Docker must be running.

```bash
./gradlew build
```

## Run a service locally

```bash
docker compose up -d postgres          # from the repository root
./gradlew :identity-service:bootRun    # from backend/
```

Each service creates and updates its tables on startup with Liquibase. The changelog lives in `src/main/resources/db/changelog/`: `db.changelog-master.yaml` lists the change files in order.

## Container images

One Dockerfile builds any service:

```bash
docker build --build-arg SERVICE=identity-service -t healthtrail/identity-service .
```

## Configuration

Every service reads its settings from environment variables, with local defaults that match `docker-compose.yml`:

| Variable | Used by | Meaning |
| --- | --- | --- |
| `PORT` | all | HTTP port |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | services | The service's own database |
| `IDENTITY_URL`, `LAB_URL`, `RECORDS_URL`, `CONSENT_URL`, `BOOKING_URL` | gateway | Where each service is reachable |
