# Development guide

## Prerequisites

- **Docker 24+** with Compose v2
- **Java 17** (Temurin recommended)
- **Maven 3.9+**
- **Node 20+** (npm 10+)
- **Git** with a global user/email

For Apple Silicon: the Postgres image is `postgis/postgis:16-3.4`, which has an
`arm64` build — no Rosetta needed.

## First-time setup

```bash
git clone <repo-url> nearjobs
cd nearjobs
cp .env.example .env
docker compose -f infra/docker-compose.yml up --build
```

This brings up Postgres+PostGIS, Redis, MinIO, MailHog, Nginx, the backend,
and the frontend. Wait ~40 seconds for the backend health-check to flip to
UP, then visit:

| Surface          | URL                                                  |
|------------------|------------------------------------------------------|
| Frontend         | http://localhost:5173 (direct) or http://localhost   |
| Backend API      | http://localhost:8080                                |
| Swagger UI       | http://localhost:8080/swagger-ui.html                |
| MailHog          | http://localhost:8025                                |
| MinIO console    | http://localhost:9001 (`minioadmin` / `minioadmin`)  |

## Running tests

```bash
# Backend (JUnit + Testcontainers — needs Docker for PostGIS+Redis)
cd backend && ./mvnw verify     # or `mvn verify` if you don't use the wrapper

# Frontend unit + lint + type-check
cd frontend
npm install
npm run lint && npm run typecheck && npm test

# Frontend E2E (Playwright)
npx playwright install --with-deps chromium
npm run e2e
```

## Seeding demo data

```bash
./scripts/seed.sh   # registers demo users + posts a few jobs via the public API
./scripts/healthcheck.sh   # confirms the stack is reachable
```

## Day-to-day workflow

1. Branch off `main` using `feature/<scope>-<short-desc>`.
2. Backend changes require **JUnit + Testcontainers** tests (`backend/src/test`).
3. Frontend changes require **Playwright** tests (`frontend/tests/e2e`).
4. Conventional Commits — `feat:`, `fix:`, `refactor:`, `docs:`, `test:`, `chore:`.
5. Open a PR; CI must be green and one reviewer must approve.

## IDE tips

### IntelliJ / VS Code (Java)

- Import `backend/pom.xml` as a Maven project.
- Mark `src/main/java` as Sources, `src/test/java` as Test Sources.
- Enable annotation processing for MapStruct.

### VS Code (frontend)

Recommended extensions:
- `dbaeumer.vscode-eslint`
- `esbenp.prettier-vscode`
- `bradlc.vscode-tailwindcss`

## Common tasks

```bash
# Rebuild a single service
docker compose -f infra/docker-compose.yml up -d --build backend

# Tail backend logs
docker compose -f infra/docker-compose.yml logs -f backend

# Reset the whole stack (WARNING: drops volumes)
docker compose -f infra/docker-compose.yml down -v
```

## Troubleshooting

- **"connection refused on 5432"** — Postgres container hasn't passed its
  health-check yet. `docker compose ps` will show `(starting)`. Give it ~10s.
- **Backend Flyway error after schema change** — never edit a committed
  migration; add a new one (`V<N+1>__...sql`).
- **Playwright cannot find the dev server** — `npm run preview` runs on 5173;
  the `webServer` block in `playwright.config.ts` starts it for you in CI.
