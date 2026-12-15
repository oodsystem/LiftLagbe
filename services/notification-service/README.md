# Notification service

REST-based in-app notification service.

## Notification types

- Registration submitted, approved, or rejected
- Ride request, accepted, rejected, started, or completed
- Sharing request received, accepted, or rejected
- Payment successful or failed

## Endpoints

- `GET /api/notifications/health`
- `POST /api/notifications`
- `GET /api/notifications`
- `GET /api/notifications/unread`
- `GET /api/notifications/unread/count`
- `PATCH /api/notifications/{notificationId}/read`
- `PATCH /api/notifications/read-all`

## Database

Database name: `liftlagbe_notification_db`
