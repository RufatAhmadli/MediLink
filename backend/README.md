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
| `IDENTITY_URL` | lab, records, consent, booking | Where to fetch the public key that checks access tokens |
| `JWT_PRIVATE_KEY` | identity | Key that signs access tokens; generated per start when empty (local only) |
| `DEMO_LOGIN_ENABLED` | identity | One-click login into `.demo` accounts (default `true`) |
| `LIQUIBASE_CONTEXTS` | identity | `demo` (default) loads demo data, `prod` skips it |

## Security in the services

identity-service issues access tokens. Every other service checks them itself, through shared-lib
(`ServiceSecurityAutoConfiguration`), so a service needs no security code of its own:

- Every request needs `Authorization: Bearer <access token>`, except `/internal/**`, `/v3/api-docs/**` and health checks.
- The token is verified with identity's public key from `<IDENTITY_URL>/.well-known/jwks.json`.
- Restrict by role with `@PreAuthorize("hasRole('LAB_STAFF')")` (also `PATIENT`, `DOCTOR`).
- Get the caller by adding a `CurrentUser user` parameter: account id, role, person id and organization.
- In tests, `@Import(TestTokens.class)` from shared-lib's test fixtures creates tokens without identity running.

## Demo accounts

Loaded with the demo data. Every account's password is `healthtrail-demo`, or use one-click login:
`GET /api/auth/demo-accounts`, then `POST /api/auth/demo-login {"userId": "u-elshad"}`.

| Role | Accounts |
| --- | --- |
| Patient | `elshad@healthtrail.demo`, `aysel@healthtrail.demo`, `farid@healthtrail.demo`, `gunay@healthtrail.demo` |
| Doctor | `leyla.hasanova@healthtrail.demo`, `rauf.aliyev@healthtrail.demo`, `nigar.huseynova@healthtrail.demo` |
| Lab staff | `staff@nurlab.demo`, `staff@caspian.demo`, `staff@merkezlab.demo` |

## Identity API

| Method and path | Login | What it does |
| --- | --- | --- |
| `POST /api/auth/signup` | no | New patient; returns tokens |
| `POST /api/auth/login` | no | Email and password; returns tokens |
| `POST /api/auth/refresh` | no | New token pair; the old refresh token stops working |
| `POST /api/auth/logout` | no | Ends the login of that refresh token |
| `GET /api/me` | yes | The signed-in user, plus the full profile for patients |
| `GET /api/directory/...` | no | Clinics, labs and doctors |
| `GET /.well-known/jwks.json` | no | Public key for checking access tokens |
| `GET /internal/patients/{id}`, `?ids=` | private network | Patient names for other services |
