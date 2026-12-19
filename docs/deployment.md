# Deployment

| Part | Where | Deploys when |
| --- | --- | --- |
| Frontend | Vercel | every push to `main` |
| Backend (gateway + 5 services) | Railway | every push to `main`, **after CI passes** |

CI (`.github/workflows/ci.yml`) runs on every push and pull request: frontend lint and build, backend build and tests. Only the parts that changed are checked.

## Vercel (frontend)

Project → Settings → Build and Deployment → **Root Directory**: `frontend`.

## Railway (backend), one-time setup

1. **Project:** New Project → Deploy from GitHub repo → this repository.
2. **Database:** add one PostgreSQL. Open its query tab and run `backend/docker/postgres/01-create-databases.sql` **with your own strong passwords** in place of the local ones.
3. **Services:** create 6 services from the repo: `gateway`, `identity-service`, `lab-service`, `records-service`, `consent-service`, `booking-service`. For each one:

   | Setting | Value |
   | --- | --- |
   | Root Directory | `/backend` |
   | Builder | Dockerfile (`Dockerfile`) |
   | Watch Paths | `/backend/<service>/**`, `/backend/shared-lib/**`, `/backend/buildSrc/**`, `/backend/gradle/**`, `/backend/*.kts`, `/backend/Dockerfile` |
   | Healthcheck Path | `/actuator/health/readiness` |
   | Wait for CI | **on** |
   | Variables | `SERVICE=<service>`, `BUILD_ONLY=<service>`, `PORT=8080` |

4. **Database variables** (each business service, its own database and user):

   ```
   DB_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/identity
   DB_USER=identity
   DB_PASSWORD=<the password you chose for identity>
   ```

   lab, records, consent and booking also need identity's address, to check access tokens:

   ```
   IDENTITY_URL=http://identity-service.railway.internal:8080
   ```

   identity-service also needs:

   ```
   JWT_PRIVATE_KEY=<RSA private key, PKCS#8 PEM>   # without it, every restart logs everyone out
   DEMO_LOGIN_ENABLED=true                         # one-click demo login; set false with real data
   LIQUIBASE_CONTEXTS=demo                         # loads demo data; use prod to skip it
   ```

   records-service also needs:

   ```
   CONSENT_URL=http://consent-service.railway.internal:8080   # doctors' reads are checked and logged here
   LIQUIBASE_CONTEXTS=demo                                   # loads the demo medical history; use prod to skip it
   ```

   consent-service also needs:

   ```
   LIQUIBASE_CONTEXTS=demo   # loads demo consents and access log; use prod to skip them
   ```

   booking-service also needs:

   ```
   LIQUIBASE_CONTEXTS=demo   # loads the demo doctors' hours, visit types and appointments; use prod to skip them
   ```

   lab-service also needs:

   ```
   RECORDS_URL=http://records-service.railway.internal:8080   # published results are sent here
   LAB_SIGNING_KEY=<RSA private key, PKCS#8 PEM>               # without it, results stop verifying after a restart
   ```

   Create each key once (a different one for identity and lab) and paste the whole output, including the BEGIN/END
   lines:

   ```
   openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048
   ```

5. **Gateway variables**, using Railway's private network:

   ```
   IDENTITY_URL=http://identity-service.railway.internal:8080
   LAB_URL=http://lab-service.railway.internal:8080
   RECORDS_URL=http://records-service.railway.internal:8080
   CONSENT_URL=http://consent-service.railway.internal:8080
   BOOKING_URL=http://booking-service.railway.internal:8080
   ```

6. **Public access:** generate a public domain for the **gateway only**. The other services stay private.
7. **Connect the frontend:** in `frontend/vercel.json`, forward `/api` and `/fhir` to the gateway's domain.

## Recommended on GitHub

Settings → Branches → protect `main` and require the **CI passed** check before merging.
