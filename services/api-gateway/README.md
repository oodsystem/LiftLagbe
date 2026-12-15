# API gateway

Spring Cloud API Gateway entry point.

## Routes

| Path | Target |
|---|---|
| `/api/auth/**` | Auth Service |
| `/api/rides/**` | Ride Service |
| `/api/sharing/**` | Sharing Service |
| `/api/payments/**` | Payment Service |
| `/api/notifications/**` | Notification Service |

The gateway forwards Authorization headers unchanged and enables CORS for `http://localhost:3000`.

## Run

```powershell
.\gradlew.bat :services:api-gateway:bootRun
```

Gateway URL: `http://localhost:8080`
