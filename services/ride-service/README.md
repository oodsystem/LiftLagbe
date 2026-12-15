# Ride service

Spring Boot ride service for ride requests and lifecycle management.

## Responsibilities

- Create ride requests
- List available rides
- Accept and reject ride requests
- Track ACTIVE, BUSY, and INACTIVE driver availability
- Open sharing after acceptance
- Start and complete rides
- Cancel permitted ride states
- Prevent two drivers or duplicate acceptance actions from changing the same ride

## Database

Database name: `liftlagbe_ride_db`

PostgreSQL configuration is supplied by `RIDE_DATABASE_URL`, `RIDE_DATABASE_USERNAME`, and `RIDE_DATABASE_PASSWORD`.

## Endpoints

All endpoints except `/api/rides/health` require a JWT.

- `POST /api/rides`
- `GET /api/rides/available`
- `GET /api/rides/passenger/history`
- `GET /api/rides/driver/history`
- `POST /api/rides/{rideId}/accept`
- `POST /api/rides/{rideId}/reject`
- `POST /api/rides/{rideId}/sharing`
- `POST /api/rides/{rideId}/start`
- `POST /api/rides/{rideId}/complete`
- `POST /api/rides/{rideId}/cancel`
- `PATCH /api/rides/availability`
