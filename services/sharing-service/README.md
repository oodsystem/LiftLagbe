# Sharing service

Spring Boot service for passenger seat allocation and sharing requests.

## Responsibilities

- Select the primary passenger seat
- Validate the 25-weight primary seat choices
- Configure offered seats
- Prevent rear-middle as the sole offered seat
- Create, approve, reject, and cancel sharing requests
- Prevent duplicate passenger and accepted seat assignments
- Maintain the passenger manifest

## Database

Database name: `liftlagbe_sharing_db`

## Main endpoints

- `GET /api/sharing/health`
- `GET /api/sharing/rides/{rideId}`
- `PATCH /api/sharing/rides/{rideId}/primary-seat`
- `PATCH /api/sharing/rides/{rideId}/configuration`
- `POST /api/sharing/rides/{rideId}/requests`
- `GET /api/sharing/rides/{rideId}/requests`
- `PATCH /api/sharing/rides/{rideId}/requests/{requestId}`
- `POST /api/sharing/rides/{rideId}/cancel`
