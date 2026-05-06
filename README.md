# NearJobs

> Production-ready, location-aware job marketplace connecting jobseekers with nearby employers.

[![Backend CI](https://github.com/nearjobs/nearjobs/actions/workflows/backend-ci.yml/badge.svg)](.github/workflows/backend-ci.yml)
[![Frontend CI](https://github.com/nearjobs/nearjobs/actions/workflows/frontend-ci.yml/badge.svg)](.github/workflows/frontend-ci.yml)
[![Security](https://github.com/nearjobs/nearjobs/actions/workflows/security.yml/badge.svg)](.github/workflows/security.yml)

NearJobs is a full-stack platform built around **OTP-based auth**, **PostGIS geospatial discovery**,
**application lifecycle management**, **real-time notifications**, and **admin moderation**.

- **Backend:** Java 17 · Spring Boot 3.2 · PostgreSQL 16 + PostGIS · Redis 7 · Flyway · JWT + OTP
- **Frontend:** React 18 · TypeScript · Vite · Redux Toolkit + RTK Query · TailwindCSS · Leaflet
- **Infra:** Docker · docker-compose · Kubernetes + Helm · GitHub Actions · Prometheus/Grafana/Loki/Sentry

---

## Architecture at a glance

```mermaid
flowchart LR
    user([Jobseeker / Employer / Admin]) -->|HTTPS| nginx[Nginx Ingress]
    nginx --> fe[React SPA]
    nginx --> api[Spring Boot API]
    api --> pg[(PostgreSQL + PostGIS)]
    api --> redis[(Redis)]
    api --> s3[(S3 / MinIO)]
    api --> smtp[SMTP]
    api --> sms[Twilio SMS]
    api -. WebSocket .- fe
    api --> prom[Prometheus]
    api --> sentry[Sentry]
```

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the full architecture, data flows, and C4 diagrams.

---

## Quickstart (local)

### Prerequisites

- Docker 24+ and Docker Compose v2
- Java 17 (only required for non-Docker dev)
- Node 20+ (only required for non-Docker dev)
- Maven 3.9+ (only required for non-Docker dev)

### 1. Clone & configure

```bash
git clone <repo-url> nearjobs
cd nearjobs
cp .env.example .env
# edit .env if you need to override defaults
```

### 2. Run the full stack

```bash
docker compose -f infra/docker-compose.yml up --build
```

Services exposed:

| Service     | URL                          | Notes                              |
|-------------|------------------------------|------------------------------------|
| Frontend    | http://localhost:5173        | Vite dev server (hot reload)       |
| Backend API | http://localhost:8080        | Spring Boot                        |
| Swagger UI  | http://localhost:8080/swagger-ui.html | OpenAPI explorer          |
| MailHog     | http://localhost:8025        | Catches outbound dev email         |
| MinIO       | http://localhost:9001        | S3-compatible storage console      |
| Postgres    | localhost:5432               | user `nearjobs`, db `nearjobs`     |
| Redis       | localhost:6379               |                                    |

### 3. Seed demo data (optional)

```bash
./scripts/seed.sh
```

### 4. Run tests

```bash
# Backend (JUnit + Testcontainers)
cd backend && ./mvnw verify

# Frontend (Vitest + Playwright)
cd frontend && npm test
cd frontend && npm run e2e
```

---

## Project layout

```
nearjobs/
├── backend/                Spring Boot API (Java 17, Maven)
│   ├── src/main/java/com/nearjobs/
│   │   ├── auth/           OTP, JWT, security
│   │   ├── user/           Users, jobseeker & employer profiles
│   │   ├── job/            Job CRUD + geospatial search
│   │   ├── application/    Application lifecycle
│   │   ├── notification/   In-app, email, SMS, WebSocket
│   │   ├── admin/          Moderation, reports, analytics, audit
│   │   ├── storage/        S3 presigned URLs
│   │   └── common/         Config, exceptions, audit, rate-limit
│   └── src/main/resources/db/migration   Flyway SQL
├── frontend/               React 18 + Vite + TypeScript
│   ├── src/features/       Feature slices (auth, jobs, ...)
│   ├── src/components/     UI / layout / maps
│   ├── src/pages/          Route components
│   └── tests/              Vitest unit + Playwright e2e
├── infra/
│   ├── docker-compose.yml  Local dev stack
│   ├── nginx/              Reverse-proxy config
│   ├── k8s/                Raw manifests
│   ├── charts/nearjobs/    Helm chart
│   ├── prometheus/         Scrape config
│   └── grafana/            Dashboards
├── .github/workflows/      CI/CD
├── docs/                   ARCHITECTURE, API, DEPLOYMENT, SECURITY, ...
└── scripts/                seed, backup, healthcheck
```

---

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [API reference](docs/API.md)
- [Database schema](docs/DATABASE.md)
- [Development guide](docs/DEVELOPMENT.md)
- [Deployment runbook](docs/DEPLOYMENT.md)
- [Security & threat model](docs/SECURITY.md)
- [Contributing](docs/CONTRIBUTING.md)
- [QA report](docs/QA_REPORT.md)
- [Delivery report](docs/DELIVERY_REPORT.md)
- [Changelog](CHANGELOG.md)

---

## Contributing

1. Branch from `main` using `feature/<scope>-<short-desc>`.
2. Follow [Conventional Commits](https://www.conventionalcommits.org/).
3. Backend changes require JUnit tests; UI changes require Playwright tests.
4. Open a PR; CI must be green and at least one reviewer must approve.

See [`docs/CONTRIBUTING.md`](docs/CONTRIBUTING.md) for the full process.

---

## License

[MIT](LICENSE)
