# Authentication service

Spring Boot authentication service for LiftLagbe.

## Responsibilities

- User registration and approval
- Login and JWT issuance
- BCrypt password hashing
- Passenger and driver role authorization
- Driver vehicle profiles
- AES-GCM encryption for NID values at rest
- Masked NID values in API responses

## Main endpoints

| Method | Path | Access |
|---|---|---|
| GET | `/api/auth/health` | Public |
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated |
| PATCH | `/api/auth/users/{userId}/vehicle` | Driver or admin |
| GET | `/api/auth/admin/pending` | Admin |
| PATCH | `/api/auth/admin/users/{userId}/approval` | Admin |

JWTs are sent with `Authorization: Bearer <token>`.

## Database

Database name: `liftlagbe_auth_db`

PostgreSQL configuration is supplied by `AUTH_DATABASE_URL`, `AUTH_DATABASE_USERNAME`, and `AUTH_DATABASE_PASSWORD`.
