# Azure Container Apps configuration

The API Gateway is the only public backend ingress.
Backend Container Apps can use internal ingress and service URLs on the Container Apps environment.

## Frontend API configuration

The frontend is served by Nginx.
Build-time or runtime proxy configuration should forward `/api/*` to the public API Gateway URL.
Do not bake secrets into frontend environment variables.

## Database URLs

Each Spring service receives a JDBC URL for its own database:

```text
jdbc:postgresql://<postgres-host>:5432/liftlagbe_auth_db
jdbc:postgresql://<postgres-host>:5432/liftlagbe_ride_db
jdbc:postgresql://<postgres-host>:5432/liftlagbe_sharing_db
jdbc:postgresql://<postgres-host>:5432/liftlagbe_payment_db
jdbc:postgresql://<postgres-host>:5432/liftlagbe_notification_db
```

The host, username, and password must be supplied through Container App secrets and environment variables.

## JWT consistency

Every backend service that validates JWTs must receive the same `JWT_SECRET`.
The Auth Service also receives `JWT_EXPIRATION_MINUTES`.

## Suggested environment names

Use separate Container Apps environment variables for production:

- `SPRING_PROFILES_ACTIVE=production`
- `JWT_SECRET=<secret>`
- `NID_ENCRYPTION_KEY=<secret>`
- `ADMIN_USERNAME=<secret>`
- `ADMIN_PASSWORD=<secret>`
- `PLATFORM_COMMISSION_RATE=0.10`
- `PAYMENT_CURRENCY=BDT`
