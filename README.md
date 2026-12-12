# HealthTrail

**Your medical history, wherever you go.**

HealthTrail connects private clinics and labs in Azerbaijan. Patients book doctor visits and lab tests, and their verified results and doctor summaries follow them from one provider to the next, shared only with the patient's permission.

> **All data is fictional.** Every patient, doctor, clinic, lab and result is invented. No real patient data is used.

## Repository layout

```
HealthTrail/
├── frontend/            React app: patient (mobile), doctor and lab (desktop) screens
├── backend/             Java microservices (Spring Boot, Gradle)
│   ├── gateway/             single entry point, routes /api/** to the services
│   ├── identity-service/    logins, patients, doctors, clinics and labs, subscription plans
│   ├── lab-service/         test orders, digitally signed results
│   ├── records-service/     results, timeline, visit summaries, FHIR endpoints
│   ├── consent-service/     access requests, QR sharing, access log
│   ├── booking-service/     appointments, booking commission
│   └── shared-lib/          code shared by the services
└── docker-compose.yml   runs the whole system on one machine
```

Details: [frontend/README.md](frontend/README.md) · [backend/README.md](backend/README.md)

## Run everything

Requires Docker.

```bash
docker compose --profile apps up --build
```

Open http://localhost:3000. The gateway is on http://localhost:8080 and PostgreSQL on port 5433.

## Develop one part

- **Frontend only:** `cd frontend && npm install && npm run dev`
- **Backend:** `docker compose up -d postgres`, then `cd backend && ./gradlew :identity-service:bootRun` (or any other service)

## Deployment

- **Frontend:** Vercel, with the project's Root Directory set to `frontend`.
- **Backend:** Railway, one service per microservice, each built from `backend/Dockerfile`.
