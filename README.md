# Shine Autowerkz Server

Spring Boot 3.4 service built with Java 17 and Gradle 8.14. It exposes the business API consumed by the admin frontend and the AI assistant. The database is PostgreSQL. The existing Java namespace and database name are retained for compatibility.

## Configure

Copy the environment template and set unique local passwords and a JWT signing secret:

```bash
cp .env.example .env
```

Set `POSTGRES_PASSWORD`, `SPRING_DATASOURCE_PASSWORD`, and `JWT_SECRET` in `.env`. Use the same database password for the PostgreSQL container and Spring datasource. Generate the JWT value locally, for example with `openssl rand -base64 48`; do not commit it.

## Run with Docker Compose

The Compose file also builds the sibling frontend repository, so keep the five release folders side by side as delivered:

```bash
docker compose -f docker-compose.phase2.yml up --build
```

The API is exposed on host port 8081, PostgreSQL on 55432, and the frontend on 3001. The browser-facing frontend API URL is configured as `http://localhost:8081/api/`.

## Run the backend locally

Start the database container:

```bash
docker compose -f docker-compose.phase2.yml up -d db
```

Export values from `.env` for the Gradle process, then start Spring Boot:

```bash
set -a
. ./.env
set +a
./gradlew :bootRun
```

The local datasource URL in `.env.example` targets host port 55432. To build the executable jar:

```bash
./gradlew :bootJar
The executable jar is named `shine-autowerkz-server-<version>.jar`; run the non-`plain` jar from `build/libs/`.
```

For database initialization, migrations, and applying patches to an existing database, see [`database/README.md`](database/README.md). SQL migrations and initialization scripts are under `database/` and `src/main/resources/`. Tests use the separate `TEST_DATABASE_URL`, `TEST_DATABASE_USERNAME`, and `TEST_DATABASE_PASSWORD` settings from `.env`; point these at a disposable PostgreSQL test database before running `./gradlew test`.

## AI integration

Set `AI_INTEGRATION_TOKEN` in the server and the matching `AI_INTEGRATION_TOKEN` in `shine-assistant-ai`. The server integration endpoints are `/api/ai/catalog` and `/api/ai/appointments`; the route contract is unchanged.
