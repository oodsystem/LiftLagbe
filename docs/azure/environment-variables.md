# Azure environment variables

## Shared

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | Secret shared by Auth and JWT-validating services |
| `JWT_EXPIRATION_MINUTES` | Auth token lifetime |
| `NID_ENCRYPTION_KEY` | Base64-encoded 32-byte AES key |
| `PLATFORM_COMMISSION_RATE` | Decimal commission rate, default `0.10` |
| `PAYMENT_CURRENCY` | ISO-style ledger currency, default `BDT` |
| `ADMIN_USERNAME` | Initial administrator username |
| `ADMIN_PASSWORD` | Initial administrator password |

## Service database variables

| Service | URL | Username | Password |
|---|---|---|---|
| Auth | `AUTH_DATABASE_URL` | `AUTH_DATABASE_USERNAME` | `AUTH_DATABASE_PASSWORD` |
| Ride | `RIDE_DATABASE_URL` | `RIDE_DATABASE_USERNAME` | `RIDE_DATABASE_PASSWORD` |
| Sharing | `SHARING_DATABASE_URL` | `SHARING_DATABASE_USERNAME` | `SHARING_DATABASE_PASSWORD` |
| Payment | `PAYMENT_DATABASE_URL` | `PAYMENT_DATABASE_USERNAME` | `PAYMENT_DATABASE_PASSWORD` |
| Notification | `NOTIFICATION_DATABASE_URL` | `NOTIFICATION_DATABASE_USERNAME` | `NOTIFICATION_DATABASE_PASSWORD` |

## Gateway service URLs

The API Gateway requires:

- `AUTH_SERVICE_URL`
- `RIDE_SERVICE_URL`
- `SHARING_SERVICE_URL`
- `PAYMENT_SERVICE_URL`
- `NOTIFICATION_SERVICE_URL`

Use internal HTTPS Container Apps URLs for production.
