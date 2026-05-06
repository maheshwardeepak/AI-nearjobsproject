# Changelog

All notable changes to NearJobs are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Integration & deployment artefacts (P12–P14):
  - `infra/docker-compose.yml` and `infra/docker-compose.prod.yml`.
  - Kubernetes raw manifests under `infra/k8s/` and Helm chart under `infra/charts/nearjobs/`.
  - Nginx reverse-proxy configs (dev + prod TLS).
  - GitHub Actions workflows: `backend-ci`, `frontend-ci`, `security` (CodeQL + Trivy + Gitleaks), `deploy-staging`, `deploy-prod`.
  - Run scripts: `scripts/seed.sh`, `scripts/healthcheck.sh`, `scripts/backup.sh`.
  - Documentation: DEVELOPMENT, DEPLOYMENT, SECURITY, CONTRIBUTING, API, DATABASE, QA_REPORT, DELIVERY_REPORT.
  - Prometheus scrape config + Grafana datasource provisioning stub.

### Fixed
- Defensive null guards on `JobResponse.from`, `ApplicationResponse.from`, `JobseekerProfileResponse.from`, `NotificationResponse.from` for collection / map fields when entities load with null payloads.

## [Pre-foundation]

### Added
- Initial repository scaffold (P0 foundation):
  - Backend Maven project (Spring Boot 3.2, Java 17) with module structure.
  - Frontend Vite + React 18 + TypeScript project with Tailwind, RTK Query, i18n.
  - PostgreSQL + PostGIS Flyway baseline migration.
  - Redis-backed rate limiting and OTP cache configuration.
  - Docker Compose dev stack (Postgres, Redis, MinIO, MailHog, backend, frontend).
  - Multi-stage production Dockerfiles for backend and frontend.
  - Kubernetes manifests + Helm chart skeleton.
  - GitHub Actions workflows: backend-ci, frontend-ci, security, deploy-staging, deploy-prod.
  - Documentation: README, ARCHITECTURE, API, DATABASE, DEVELOPMENT, DEPLOYMENT, SECURITY, CONTRIBUTING.
  - `.env.example` covering all 30+ runtime variables.
  - Test scaffolding (JUnit + Testcontainers, Vitest, Playwright).
