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
| `LAB_SIGNING_KEY` | lab | Key that signs lab results; generated per start when empty (local only) |
| `RECORDS_URL` | lab | Where published results are sent (records-service) |
| `DEMO_LOGIN_ENABLED` | identity | One-click login into `.demo` accounts (default `true`) |
| `LIQUIBASE_CONTEXTS` | identity, records, consent, booking | `demo` (default) loads demo data, `prod` skips it |
| `CONSENT_URL` | records | Where doctors' reads are checked and logged (consent-service) |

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
| `GET /internal/patients/{id}`, `?ids=`, `?number=` | private network | Patients for other services, also by card number |

## Lab API

| Method and path | Who | What it does |
| --- | --- | --- |
| `GET /api/lab/catalog` | anyone logged in | Tests, prices and the values each one measures |
| `GET /api/lab/patients?number=MDL-…` | lab staff | Find a patient by their card number (asks identity) |
| `POST /api/lab/results` | lab staff | Publish a signed result: `{patientId, testIds, values: {loinc: value}}` |
| `GET /api/lab/results`, `/{id}` | lab staff | Their own lab's results, newest first |
| `GET /api/lab/results/{id}/verify` | anyone logged in | `valid: false` if anything changed after signing |

Values are rounded to the catalog's decimals and marked `LOW`, `NORMAL` or `HIGH` from the reference range.
The result is signed (SHA256withRSA over a fixed text form, see `ResultSigner`) and saved together with an
`outbox_events` row. `OutboxRelay` sends due rows to `RECORDS_URL/internal/lab-results` every 5 seconds; if records
is down it retries after 5 s, 10 s, 20 s, … up to every 10 minutes, so no result is lost. Each message carries an
`X-Event-Id` header, so records can ignore one it already has. Design diagram: `docs/diagrams/lab-service.excalidraw`
(open it on excalidraw.com).

## Records API

| Method and path | Who | What it does |
| --- | --- | --- |
| `GET /api/records/me/timeline` | patient | Their lab results and visit summaries, newest first |
| `GET /api/records/me/trend?loinc=4548-4` | patient | One value over time across all labs, oldest first |
| `GET /api/records/patients/{id}/timeline`, `/trend` | doctor | The same for a patient who shared their record with them |
| `POST /api/records/patients/{id}/summaries` | doctor | Write a visit summary: reason, findings, ICD-10 diagnoses, treatment |
| `POST /internal/lab-results` | private network | lab-service's outbox delivers published results here |

A result keeps lab-service's report id, so a message delivered twice is stored once (201 the first time, 200 after).
Results published through lab-service are `verified` (signed); the demo history is imported and has no signature.
With the `demo` context, records loads two years of history for Elshad, seven months for Aysel, and one result each
for Farid and Gunay, dated relative to the day it is loaded.

## Consent API

| Method and path | Who | What it does |
| --- | --- | --- |
| `POST /api/consents` | patient | Share with a doctor: `{doctorId, scope: ALL or LAB_RESULTS, days}`; no `days` = until revoked |
| `GET /api/consents` | patient | Everything they shared, with status `ACTIVE`, `EXPIRED` or `REVOKED` |
| `DELETE /api/consents/{id}` | patient | Revoke: the doctor's next read is refused |
| `GET /api/consents/shared-with-me` | doctor | Patients whose record they may read now |
| `GET /api/access-log` | patient | Every read of their record: doctor, clinic, what and when |
| `POST /internal/access-checks` | private network | records-service asks before each doctor read; allowed reads are logged |

records-service asks consent-service before every doctor read. Without an active consent the doctor gets 403; with a
`LAB_RESULTS` consent the timeline leaves out visit summaries; if consent-service can't be reached, nothing is shown
(503). Sharing again with the same doctor replaces the earlier consent. Demo data: Elshad shares with Dr. Aliyev, and
his consent for Dr. Hasanova has expired, so the demo shows him sharing with her again.

## Booking API

| Method and path | Who | What it does |
| --- | --- | --- |
| `GET /api/bookings/visit-types?practitionerId=` | anyone logged in | What a doctor offers: duration, price in AZN, `INSTANT` or `REQUEST` |
| `GET /api/availability?visitTypeId=&from=&days=` | anyone logged in | Free times, day by day (`days` 1–21, default 7; `from` defaults to today) |
| `POST /api/bookings` | patient | Book `{visitTypeId, start}`: `INSTANT` visits are `BOOKED`, `REQUEST` visits `PENDING` |
| `GET /api/bookings` | patient | Their visits, latest first |
| `POST /api/bookings/{id}/cancel` | patient | Cancel a pending or booked visit before it starts |
| `GET /api/bookings/agenda?date=` | doctor | Their visits that day (default today), without cancelled or declined ones |
| `GET /api/bookings/requests` | doctor | Pending requests still ahead |
| `POST /api/bookings/{id}/approve`, `/decline` | doctor | Answer a pending request; declining frees the time |

Free times are every half hour within the doctor's working hours where the whole visit fits, at least an hour from
now, minus pending and booked visits. Dates and hours are in the doctor's time zone (Asia/Baku); `start` and the
slots are UTC instants. Booking locks the doctor's schedule row while it checks, so when two patients pick the same
time, one gets it and the other gets 409. With the `demo` context, booking loads the five demo doctors' hours, their
11 visit types and a few past and upcoming visits, dated relative to the day it is loaded.
