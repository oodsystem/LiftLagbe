# Azure deployment preparation

LiftLagbe remains deployable independently of Azure during local development.

## Recommended Azure resources

- Azure Resource Group
- Azure Container Registry
- Azure Container Apps environment
- Azure Database for PostgreSQL Flexible Server
- Separate PostgreSQL databases for Auth, Ride, Sharing, Payment, and Notification
- Azure Log Analytics workspace
- Azure Container Apps secrets for JWT, NID encryption, admin, and database credentials

## Container Apps

Deploy one Container App for each Spring service and one for the frontend.
The API Gateway should be the public ingress entry point.

| Container App | Internal port | Public ingress |
|---|---:|---|
| frontend | 3000 | Yes |
| api-gateway | 8080 | Yes |
| auth-service | 8081 | Internal |
| ride-service | 8082 | Internal |
| sharing-service | 8083 | Internal |
| payment-service | 8084 | Internal |
| notification-service | 8085 | Internal |

Container Apps use HTTPS service URLs in the gateway:

```text
AUTH_SERVICE_URL=https://liftlagbe-auth.internal.<environment-domain>
RIDE_SERVICE_URL=https://liftlagbe-ride.internal.<environment-domain>
SHARING_SERVICE_URL=https://liftlagbe-sharing.internal.<environment-domain>
PAYMENT_SERVICE_URL=https://liftlagbe-payment.internal.<environment-domain>
NOTIFICATION_SERVICE_URL=https://liftlagbe-notification.internal.<environment-domain>
```

## PostgreSQL

Create the Azure PostgreSQL server and databases:

- `liftlagbe_auth_db`
- `liftlagbe_ride_db`
- `liftlagbe_sharing_db`
- `liftlagbe_payment_db`
- `liftlagbe_notification_db`

Use Azure Container Apps secrets or Azure Key Vault references for database passwords.
Do not place database credentials in source control or images.

## Configuration

Use the environment variables documented in `.env.compose.example` and replace
host URLs with Azure PostgreSQL hostnames and Container Apps URLs.

Required secret variables:

- `JWT_SECRET`
- `NID_ENCRYPTION_KEY`
- `ADMIN_USERNAME`
- `ADMIN_PASSWORD`
- PostgreSQL usernames and passwords

## Image build and push

These commands require an Azure CLI login and an existing Container Registry:

```powershell
az acr login --name <registry-name>

$registry = "<registry-name>.azurecr.io"

docker build -f docker/backend.Dockerfile --build-arg SERVICE_MODULE=api-gateway -t $registry/liftlagbe-api-gateway:latest .
docker push $registry/liftlagbe-api-gateway:latest

docker build -f docker/backend.Dockerfile --build-arg SERVICE_MODULE=auth-service -t $registry/liftlagbe-auth-service:latest .
docker push $registry/liftlagbe-auth-service:latest

docker build -f docker/backend.Dockerfile --build-arg SERVICE_MODULE=ride-service -t $registry/liftlagbe-ride-service:latest .
docker push $registry/liftlagbe-ride-service:latest

docker build -f docker/backend.Dockerfile --build-arg SERVICE_MODULE=sharing-service -t $registry/liftlagbe-sharing-service:latest .
docker push $registry/liftlagbe-sharing-service:latest

docker build -f docker/backend.Dockerfile --build-arg SERVICE_MODULE=payment-service -t $registry/liftlagbe-payment-service:latest .
docker push $registry/liftlagbe-payment-service:latest

docker build -f docker/backend.Dockerfile --build-arg SERVICE_MODULE=notification-service -t $registry/liftlagbe-notification-service:latest .
docker push $registry/liftlagbe-notification-service:latest

docker build -t $registry/liftlagbe-frontend:latest ./frontend
docker push $registry/liftlagbe-frontend:latest
```

## Health checks

Configure Container Apps probes for:

- `/actuator/health` on the API Gateway
- `/api/auth/health`
- `/api/rides/health`
- `/api/sharing/health`
- `/api/payments/health`
- `/api/notifications/health`
