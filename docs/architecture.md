# LiftLagbe architecture

## System context

LiftLagbe is divided into focused services so that authentication, ride lifecycle management, seat sharing, payments, and notifications can be developed and deployed independently.

```text
React Web App
     |
     v
API Gateway
     |
     +--> Authentication Service
     +--> Ride Service
     +--> Ride Service
     +--> Sharing Service
     +--> Payment Service
     `--> Notification Service

             each service --> its own PostgreSQL database
             async events --> RabbitMQ
```

## Service responsibilities

### Web application

- React and TypeScript user interface
- Handles authentication state and API requests
- Communicates only with the API gateway

### API gateway

- Single external HTTP entry point
- Routes requests to backend services
- Applies CORS, authentication forwarding, and future rate limiting
- Does not contain business logic

### Authentication service

- User registration and login
- Password handling and JWT issuance
- User identity lookup
- Admin user management can block accounts, which prevents new logins and refreshes and revokes active refresh tokens
- Owns the `liftlagbe_auth_db` database

### Ride service

- Ride creation and ride-detail management
- Rider/passenger requests and ride status
- Provides passenger history including rides joined as an accepted sharing passenger and a complete admin ride history
- Prevents ride requests while a passenger is part of an active ride, including an accepted shared seat
- Keeps one active ride per driver and exposes the current ride to its participants
- Requires the assigned driver to start and end a ride
- Owns the `liftlagbe_ride_db` database
- Sends in-app notifications for ride requests and lifecycle changes

### Sharing service

- Manages passenger seat selection and sharing requests
- Limits each passenger to one pending or accepted seat request and releases it when the ride ends
- Checks Ride Service lifecycle status before releasing accepted requests
- Provides the accepted passenger roster used for per-rider fare allocation
- Retains accepted sharing-request history for passenger ride records
- Maintains the passenger manifest
- Owns the `liftlagbe_sharing_db` database

### Payment service

- Calculates normalized fare allocations
- Records passenger cash-payment confirmations
- Provides driver earnings and an admin-wide per-ride/total view of 10% commission receivables
- Calculates driver net earnings as 90% of the fare and platform commission as 10%; commission is reporting-only and is not collected by the app
- Prevents passengers with outstanding balances from requesting direct or shared rides
- Owns the `liftlagbe_payment_db` database

### Notification service

- Stores in-app notifications for riders and drivers
- Ride requests, acceptance, rejection, start, and completion create notifications
- Owns the `liftlagbe_notification_db` database

## Communication rules

1. The browser calls the API gateway, never services directly.
2. Services use synchronous HTTP only when the caller needs an immediate response.
3. Services use authenticated HTTP calls for synchronous ride, sharing, payment, and notification operations.
4. Each service owns its schema and database; cross-service database access is prohibited.
5. Shared contracts should be versioned and must not expose internal database models.
6. Authentication tokens are validated at the gateway and/or by services that require authorization.

## Proposed data ownership

| Service | Database | Docker database role | Primary entities |
|---|---|---|---|
| Auth | `liftlagbe_auth_db` | `liftlagbe_auth` | Users, credentials, roles |
| Ride | `liftlagbe_ride_db` | `liftlagbe_ride` | Rides, requests, ride statuses |
| Sharing | `liftlagbe_sharing_db` | `liftlagbe_sharing` | Seat reservations, manifests |
| Payment | `liftlagbe_payment_db` | `liftlagbe_payment` | Payment records, ledgers |
| Notification | `liftlagbe_notification_db` | `liftlagbe_notification` | Notifications, delivery state |

Local development and Docker Compose may share one PostgreSQL server, but each service owns a separate database. Docker Compose also provisions a dedicated login role for each service and revokes public connection access to those databases. Production services must not connect using the PostgreSQL bootstrap/superuser account or access another service's database. The shared local role in `.env.example` is only a development convenience.

## Local ports

| Component | Port |
|---|---:|
| React web app | 3000 |
| API gateway | 8080 |
| Authentication service | 8081 |
| Ride service | 8082 |
| Sharing service | 8083 |
| Payment service | 8084 |
| Notification service | 8085 |
| PostgreSQL | 5432 |
| RabbitMQ AMQP | 5672 |
| RabbitMQ management UI | 15672 |

## Docker Compose plan

The root `compose.yml` provides:

- a PostgreSQL container whose initialization SQL creates all service databases and dedicated database roles
- one RabbitMQ container for domain events
- separate containers for the gateway and backend services
- a Vite or Nginx container for the frontend
- a shared Compose network for service-name-based DNS
- health checks and startup dependencies

Services will use Compose DNS names such as `ride-service`, `auth-service`, and `rabbitmq` instead of `localhost`.

## Repository boundaries

```text
frontend/
  src/
  public/

services/
  api-gateway/
  auth-service/
  ride-service/
  sharing-service/
  payment-service/
  notification-service/

docs/
docker/
scripts/
```

Each backend service is an independent Gradle project with its own source set and tests. The frontend is an independent TypeScript and React project.

Authenticated profile, notification, payment, and ride-history pages are shared routes for passengers, drivers, and admins. The payment page displays passenger payment history, driver net earnings, or the admin-wide per-ride commission receivables. Protected routes wait for session restoration and preserve retryable auth-service failures instead of treating them as sign-outs. Blocking revokes refresh tokens and denies auth-service profile access, but already-issued access JWTs remain valid in downstream services until they expire.
