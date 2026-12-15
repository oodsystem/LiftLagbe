# Docker assets

Docker assets for LiftLagbe:

- `backend.Dockerfile`: multi-stage Java 21 build and runtime image
- `postgres/init/create-databases.sql`: creates five service databases and their dedicated login roles
- root `compose.yml`: complete local application stack

Before running the Compose stack, copy `.env.compose.example` to `.env.compose.local`
and replace the placeholder values. On first startup with a fresh PostgreSQL data
volume, the PostgreSQL entrypoint runs the initialization SQL automatically. It
creates one database and one least-privilege login role for each service. The
application services do not share database credentials.

Run the stack with:

```powershell
docker compose --env-file .env.compose.local -f compose.yml config
docker compose --env-file .env.compose.local -f compose.yml up --build
docker compose --env-file .env.compose.local -f compose.yml logs -f
docker compose --env-file .env.compose.local -f compose.yml down
```

PostgreSQL only runs initialization scripts when its data directory is empty.
Existing volumes are preserved and do not rerun the scripts. For a disposable
development database that you explicitly want to recreate, back up anything
important first, then run `docker compose --env-file .env.compose.local -f
compose.yml down -v` before starting the stack again. This removes the database
volume and all data in it.
