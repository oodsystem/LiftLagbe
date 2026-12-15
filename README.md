# LiftLagbe

**Gari jacche? Lift lagbe?** — a ride-sharing platform for coordinating everyday journeys.

LiftLagbe is a full-stack web application where passengers can find rides and request shared seats, drivers can manage rides, and administrators can review accounts. The project is built as a React frontend and independently deployable Spring Boot services.

> **Project status:** Under active development. The Docker and Azure files are deployment preparation, not a production deployment. The project is not yet ready for production use; see [Azure readiness](#azure-readiness).

## Features

- Account registration, login, JWT access tokens, and rotating refresh tokens
- Role-based passenger, driver, and administrator workflows
- Ride creation and lifecycle management, including driver availability
- Shared-seat configuration, requests, and passenger manifests
- In-app notifications for ride activity
- Payment records and fare allocation, including driver earnings and commission reporting
- Separate PostgreSQL databases owned by each backend service

**Payment note:** Payment settlement is currently application-side accounting and cash-payment confirmation. The project does not collect money through a payment provider.

## Technology

| Area | Technologies |
|---|---|
| Frontend | React, TypeScript, Vite |
| Backend | Java 21, Spring Boot, Spring Cloud Gateway, Gradle |
| Database | PostgreSQL |
| Containers | Docker, Docker Compose |
| Azure preparation | Bicep, Azure Container Apps, Azure Container Registry, PostgreSQL Flexible Server |

## Architecture

```text
React web app
    |
    v
API Gateway
    |
    +-- Authentication Service
    +-- Ride Service
    +-- Sharing Service
    +-- Payment Service
    `-- Notification Service

Each backend service owns its own PostgreSQL database.
```

See [the architecture guide](docs/architecture.md) for service responsibilities and communication details.

## Services and local ports

| Component | Port |
|---|---:|
| Frontend | 3000 |
| API Gateway | 8080 |
| Authentication Service | 8081 |
| Ride Service | 8082 |
| Sharing Service | 8083 |
| Payment Service | 8084 |
| Notification Service | 8085 |
| PostgreSQL | 5432 |

## Run locally

### Backend

Requirements: JDK 21 and PostgreSQL.

1. Copy `.env.example` to `.env` and set database credentials and strong local secrets.
2. Create the five service databases listed in the environment template, or use the PostgreSQL initialization setup described in [Docker documentation](docker/README.md).
3. In separate terminals, start the services:

   ```powershell
   .\gradlew.bat :services:auth-service:bootRun
   .\gradlew.bat :services:ride-service:bootRun
   .\gradlew.bat :services:sharing-service:bootRun
   .\gradlew.bat :services:payment-service:bootRun
   .\gradlew.bat :services:notification-service:bootRun
   .\gradlew.bat :services:api-gateway:bootRun
   ```

The Gradle `bootRun` tasks load values from the project-root `.env` file. Each service needs its own terminal and a reachable PostgreSQL database.

### Frontend

Requirements: Node.js 22 and npm.

```powershell
Set-Location .\frontend
npm ci
npm run dev
```

The development server is available at `http://localhost:3000`. The frontend's local API defaults point to the backend services on ports 8081–8085. **Browser integration caveat:** CORS is currently configured on the API Gateway, but the frontend defaults call the services directly; browser requests may be rejected. Route frontend API calls through the gateway (for example, with a development proxy) or configure service CORS before expecting the full browser workflows to work.

### Tests and checks

From the repository root, run backend tests:

```powershell
.\gradlew.bat test
```

Run frontend checks from `frontend/`:

```powershell
npm run lint
npm run build
```

## Docker

The repository includes a Docker Compose stack and container definitions. Compose uses published Docker Hub images; it does not build the application images from source. Follow [Docker deployment instructions](docker/README.md) and configure `.env.compose.local` from `.env.compose.example` before starting the stack.

## Azure readiness

**Not production-ready yet.** The current [Bicep template](azure/main.bicep) creates a starting set of shared resources, not a deployable application environment. It does not create the Container Apps for the frontend and services, the service databases, database connectivity rules, or the application secrets and deployment configuration.

Additional issues to resolve before an Azure deployment:

- Frontend API clients currently default to browser-visible `localhost` service URLs. Production needs reachable API URLs or a working same-origin gateway setup, plus the gateway's CORS allowlist must include the deployed frontend origin.
- Container Apps need per-service ingress target ports and correctly configured internal service URLs, health probes, and secret references.
- PostgreSQL needs the five databases, secure network access, and production credentials. Database schema changes currently use Hibernate `ddl-auto: update`; production migrations and an operational backup/recovery plan are still needed.
- Payment functionality is not connected to a payment processor.

The [Azure deployment guide](docs/azure/README.md) and [infrastructure notes](azure/README.md) describe the current preparation work and should be treated as a starting point, not a one-click deployment procedure.

## Documentation

- [Architecture](docs/architecture.md)
- [Docker setup](docker/README.md)
- [Azure deployment preparation](docs/azure/README.md)
- [Azure infrastructure preparation](azure/README.md)
