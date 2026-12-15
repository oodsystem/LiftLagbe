# Publish and deploy LiftLagbe with Docker Hub

The deployment bundle can contain only `compose.yml` and a deployment-specific
`.env`. The Compose file pulls prebuilt images from Docker Hub; it does not need
the application source, Gradle files, Dockerfiles, or database-init scripts.

## 1. Prepare Docker Hub

1. Create a Docker Hub account.
2. Create public repositories for these image names:
   - `liftlagbe-postgres`
   - `liftlagbe-api-gateway`
   - `liftlagbe-auth-service`
   - `liftlagbe-ride-service`
   - `liftlagbe-sharing-service`
   - `liftlagbe-payment-service`
   - `liftlagbe-notification-service`
   - `liftlagbe-frontend`
3. Keep the repositories public if recipients should not need Docker Hub
   credentials to download the images. For private repositories, every
   deployment host must run `docker login`.

Docker Hub stores the images; it does not run the Compose application. The
recipient still needs a machine with Docker Engine and Docker Compose v2.

## 2. Build and push the images

Run these commands from the repository root in PowerShell. Replace the Docker
Hub username and version tag with yours. Log in first with `docker login`.

```powershell
$dockerHubUser = "your-dockerhub-username"
$version = "1.0.0"
$modules = @(
  "api-gateway",
  "auth-service",
  "ride-service",
  "sharing-service",
  "payment-service",
  "notification-service"
)

foreach ($module in $modules) {
  $image = "{0}/liftlagbe-{1}:{2}" -f $dockerHubUser, $module, $version
  docker build --platform linux/amd64 --pull `
    -f .\docker\backend.Dockerfile `
    --build-arg "SERVICE_MODULE=$module" `
    -t $image .
  if ($LASTEXITCODE -ne 0) { throw "Build failed: $image" }

  docker push $image
  if ($LASTEXITCODE -ne 0) { throw "Push failed: $image" }
}

$postgresImage = "{0}/liftlagbe-postgres:{1}" -f $dockerHubUser, $version
docker build --platform linux/amd64 --pull `
  -f .\docker\postgres\Dockerfile `
  -t $postgresImage .
if ($LASTEXITCODE -ne 0) { throw "PostgreSQL image build failed" }
docker push $postgresImage
if ($LASTEXITCODE -ne 0) { throw "PostgreSQL image push failed" }

$frontendImage = "{0}/liftlagbe-frontend:{1}" -f $dockerHubUser, $version
docker build --platform linux/amd64 --pull `
  -f .\frontend\Dockerfile `
  -t $frontendImage .\frontend
if ($LASTEXITCODE -ne 0) { throw "Frontend image build failed" }
docker push $frontendImage
if ($LASTEXITCODE -ne 0) { throw "Frontend image push failed" }
```

The PostgreSQL image includes the SQL initializer, so the deployment does not
need the repository's `docker/postgres/init` directory. The frontend image uses
Nginx to forward `/api/` requests to the internal API gateway.

## 3. Prepare the deployment files

1. Copy `compose.yml` and `.env.compose.example` into a new deployment folder.
2. Rename `.env.compose.example` to `.env`.
3. Set `DOCKERHUB_USERNAME` to your Docker Hub username and `IMAGE_TAG` to the
   version just pushed.
4. Replace every placeholder password and key with unique, strong values:
   - `JWT_SECRET`: at least 32 bytes; shared by all backend services.
   - `NID_ENCRYPTION_KEY`: Base64 encoding of exactly 32 random bytes.
   - Database passwords and the admin password: unique, non-placeholder
     values.
5. Securely give the recipient only `compose.yml` and their own `.env`.

Do not put real `.env` secrets in a public repository or in a Docker image. Do
not reuse your own production `.env` for unrelated deployments. Keep the same
`NID_ENCRYPTION_KEY` and database passwords when redeploying an existing
database volume; changing them without a planned rotation can make stored data
unavailable.

For private Docker Hub repositories, the recipient must also authenticate with
`docker login`; do not store a Docker Hub password or access token in `.env`.

## 4. Start the deployment

From the folder containing `compose.yml` and `.env`, the recipient runs:

```powershell
docker compose pull
docker compose up -d
docker compose ps
```

Open `http://localhost:3000`. Only the frontend port is published to the host;
the database and backend services remain on Compose's internal network.

To inspect startup errors:

```powershell
docker compose logs --tail=100
```

To stop containers without deleting the database:

```powershell
docker compose down
```

The named `postgres-data` volume persists across normal stops and upgrades.
Do not run `docker compose down -v` unless you intentionally want to delete the
database contents.

## 5. Publish an update

Use a new version such as `1.0.1` in the build commands, push all eight images,
then update `IMAGE_TAG` in the deployment `.env`. On the deployment host run:

```powershell
docker compose pull
docker compose up -d
```
