# NearJobs — Production Architecture

**Source of truth:** [`SPEC.json`](../SPEC.json) (requirements) + [`ARCHITECTURE.json`](../ARCHITECTURE.json) (this plan, machine-readable).
This document is the human-readable summary. JSON wins on conflicts.

---

## 1. High-Level Architecture

```
                     ┌────────────────────────────────────────┐
                     │         Nginx Ingress + TLS            │
                     │     (cert-manager / Let's Encrypt)     │
                     └──────────────┬─────────────────────────┘
                                    │
                  ┌─────────────────┼─────────────────┐
                  │                                   │
        ┌─────────▼─────────┐               ┌─────────▼──────────┐
        │  Frontend (SPA)   │               │  Backend (REST+WS) │
        │  React+Vite+TS    │   /api,/ws    │  Spring Boot 3.2   │
        │  Nginx static     │◀─────────────▶│  Java 17           │
        └───────────────────┘               └─────────┬──────────┘
                                                      │
            ┌──────────────┬───────────────┬──────────┼──────────┬──────────────┐
            │              │               │          │          │              │
     ┌──────▼─────┐  ┌─────▼─────┐  ┌──────▼─────┐  ┌─▼────┐  ┌──▼──────┐  ┌────▼─────┐
     │ PostgreSQL │  │  Redis 7  │  │   S3 /     │  │ SMTP │  │ Twilio  │  │ Sentry / │
     │ + PostGIS  │  │  cache    │  │   MinIO    │  │ SES  │  │ MSG91   │  │ OTel /   │
     │ (Flyway)   │  │  OTP/RL   │  │  uploads   │  │      │  │ SMS     │  │ Loki     │
     └────────────┘  └───────────┘  └────────────┘  └──────┘  └─────────┘  └──────────┘
```

**Style:** Layered modular monolith (Controller → Service → Repository), modular by domain, ready for future microservice extraction.

**Modules:** `auth`, `user`, `job`, `application`, `notification`, `admin`, `storage`, `common`.

**Cross-cutting:** JWT auth filter, Bucket4j rate limit (Redis), `@Auditable` AOP aspect, OpenTelemetry traces, RFC 7807 error responses.

---

## 2. Database Design (PostgreSQL 16 + PostGIS 3.4)

Migrations are **forward-only** via Flyway, with compatibility windows (add-nullable → backfill → tighten in next release).

| File | Purpose |
|---|---|
| `V1__init_extensions.sql` | `pgcrypto`, `postgis`, `citext` |
| `V2__users_and_profiles.sql` | `users`, `jobseeker_profile`, `employer_profile` |
| `V3__auth.sql` | `otp_token`, `refresh_token` |
| `V4__jobs.sql` | `job` + `tsvector` + GIST/GIN indexes |
| `V5__applications.sql` | `application` + `status_history` JSONB |
| `V6__notifications.sql` | `notification`, `user_notification_prefs` |
| `V7__saved_jobs.sql` | `saved_job` |
| `V8__reports_and_audit.sql` | `report`, `audit_log` (monthly partitioned) |
| `V9__indexes_and_constraints.sql` | composite + partial indexes, FKs |
| `V10__functions_and_triggers.sql` | tsvector trigger, `updated_at` trigger |
| `V99__seed.sql` | demo data, **profile-gated** (`seed`), idempotent |

### Key indexes
- **Geospatial:** `GIST(job.location)`, `GIST(jobseeker_profile.current_location)`, `GIST(employer_profile.primary_location)`
- **Full-text:** `GIN(job.search_vector)` — weighted (title=A, description=B, skills=C)
- **Skills array:** `GIN(job.skills_required)`, `GIN(jobseeker_profile.skills)`
- **Listing:** `(job.status, job.published_at DESC)`
- **Lifecycle:** partial `idx_job_expires WHERE status = 'ACTIVE'`
- **Notifications:** partial `idx_notif_user_unread WHERE read_at IS NULL`

### Canonical nearby-search query
```sql
SELECT j.*,
       ST_Distance(j.location, ST_MakePoint(:lng,:lat)::geography) AS distance_m,
       ts_rank_cd(j.search_vector, plainto_tsquery('simple', :q))   AS text_rank
FROM   job j
WHERE  j.status = 'ACTIVE'
  AND  ST_DWithin(j.location, ST_MakePoint(:lng,:lat)::geography, :radiusM)
  AND  (:q IS NULL OR j.search_vector @@ plainto_tsquery('simple', :q))
ORDER BY ( 0.5 * (1 - LEAST(distance_m/:radiusM, 1))
         + 0.3 * COALESCE(text_rank, 0)
         + 0.2 * CASE WHEN j.published_at > now() - interval '7 days' THEN 1 ELSE 0 END
         ) DESC
LIMIT :size OFFSET :offset;
```

---

## 3. API Contract

- **Base path:** `/api/v1`
- **Spec:** OpenAPI 3.1 generated via `springdoc` at `/v3/api-docs`, UI at `/swagger-ui.html`
- **Errors:** RFC 7807 `application/problem+json` with `{ type, title, status, detail, instance, code, errors[] }`
- **Pagination:** `?page=&size=&sort=field,DESC` → `{ content, page, size, totalElements, totalPages, hasNext }`
- **Auth:** `Authorization: Bearer <accessToken>` (15-min); refresh via single-use rotated token (30-day)
- **Realtime:** `WS /ws/notifications` (STOMP/SockJS, JWT handshake → `/user/queue/notifications`)

### Endpoint groups (full list in `ARCHITECTURE.json → api_contract`)

| Group | Highlights |
|---|---|
| `auth` | `/otp/request`, `/otp/verify`, `/refresh` (rotation), `/logout`, `/password/reset/*`, `/me` |
| `users` | `/me` GET/PATCH/DELETE, `/me/avatar`, public `/users/{id}` |
| `jobseekers` | profile, resume upload, applications, saved-jobs, recommendations |
| `employers` | profile, logo, KYC docs, jobs, applications, dashboard |
| `jobs` | `/search` (geo+full-text), `/{id}`, `/by-slug`, CRUD, `/status`, `/view`, `/featured`, `/nearby` |
| `applications` | apply, get, status (employer), withdraw (jobseeker) |
| `notifications` | list, mark-read, unread-count, **WS** |
| `admin` | users, jobs moderate, employer verify, reports, analytics, audit-logs |
| `reports` | submit abuse/fraud reports |
| `uploads` | `POST /uploads/presigned-url` (S3 PUT URL) |

### Rate limits (Bucket4j + Redis)

| Scope | Limit |
|---|---|
| Global per IP | 100 req/min |
| `/auth/*` | 10 req/min per IP |
| OTP request | 3/hour per phone, 5/hour per IP |
| Search | 60 req/min per IP |
| Upload presign | 30 req/min per user |

---

## 4. Frontend Map

**Stack:** React 18 + Vite + TypeScript + Tailwind + shadcn/ui + RTK Query + react-hook-form + zod + react-i18next + Leaflet.

### Route tree (lazy-loaded, role-guarded)

| Path | Access | Page |
|---|---|---|
| `/` | public | Landing (nearby preview + city search) |
| `/jobs` | public | Search with map + filters |
| `/jobs/:slug` | public | Job detail + apply CTA |
| `/employers/:id` | public | Employer profile |
| `/login`, `/login/verify`, `/register` | public | OTP auth |
| `/dashboard`, `/profile`, `/applications`, `/saved-jobs` | JOBSEEKER | Jobseeker area |
| `/notifications` | user | Bell + history (WS-live) |
| `/employer/dashboard`, `/employer/jobs`, `/employer/jobs/new`, `/employer/jobs/:id/edit`, `/employer/jobs/:id/applications`, `/employer/profile` | EMPLOYER | Employer area (kanban pipeline + map picker wizard) |
| `/admin`, `/admin/users`, `/admin/jobs`, `/admin/employers`, `/admin/reports`, `/admin/audit-logs` | ADMIN | Admin console |

### Feature slices
`features/{auth, jobs, applications, notifications, employer, admin, uploads}` — each owns RTK Query slice, components, hooks.

### Cross-cutting
- Axios client with **single-flight refresh interceptor** (queues concurrent requests during `/auth/refresh`)
- `useGeolocation` (permission-aware, manual override fallback)
- `useWebSocketNotifications` (SockJS+STOMP, exponential backoff reconnect)
- `usePresignedUpload` (request URL → PUT to S3 → submit metadata)
- i18n in `en`, `hi` from day one
- WCAG 2.1 AA: focus management, keyboard kanban, axe-core in CI

---

## 5. Test Plan

### Backend — JUnit 5 + Mockito + AssertJ + Testcontainers (PostGIS + Redis)
**Mandatory** for every backend change. Coverage gate: **≥80% line / ≥70% branch** (JaCoCo, Maven fail threshold).

- **Unit:** OtpService, JwtService, RefreshTokenService, JobSearchSpec, ApplicationStateMachine, RateLimiter, MapStruct mappers
- **Slice:** `@WebMvcTest` (controllers), `@DataJpaTest` (repos with Testcontainers PostGIS for geo queries)
- **Integration:** `@SpringBootTest` for full auth flow, job lifecycle, geo-search correctness, WebSocket delivery, rate-limit
- **Security:** JWT tampering, RBAC, cross-tenant IDOR, OTP brute-force lockout, SQLi probes, server-side XSS sanitization

### Frontend — Vitest + RTL (units), Playwright (E2E)
**Mandatory** for every UI change. Coverage gate: **≥75% statements**.

E2E specs (chromium + firefox + webkit):
- `auth.spec.ts` — OTP flow
- `jobseeker-search.spec.ts` — search, filter, save
- `jobseeker-apply.spec.ts` — apply, view, withdraw
- `employer-post.spec.ts` — wizard with map picker
- `employer-pipeline.spec.ts` — kanban status transitions
- `admin-moderation.spec.ts`, `admin-reports.spec.ts`
- `notifications.spec.ts` — realtime WS push
- `a11y.spec.ts` — axe-core, 0 critical violations
- `visual-regression.spec.ts` — screenshots for top pages

### Performance — k6
- Search: 200 vus, 5 min, **p95 < 300ms**
- Auth (OTP req+verify): 50 vus, p95 < 250ms
- Apply: 100 vus, p95 < 400ms
- Run on demand; break build on >20% p95 regression vs baseline.

### Security in CI
Trivy (HIGH/CRITICAL fail), OWASP dep-check (CVSS≥7 fail), gitleaks, CodeQL (java + javascript).

### Definition of Done (per change)
Green CI · coverage gates · OpenAPI updated · migration tested · no HIGH/CRITICAL vulns · staging smoke green.

---

## 6. Deploy Plan

### Environments
| Env | Stack | URL |
|---|---|---|
| local | docker-compose (postgres+postgis, redis, minio, mailhog, backend, frontend) | http://localhost |
| staging | Kubernetes (single small cluster) | staging.nearjobs.example |
| production | Kubernetes HA | nearjobs.example |

### Containers
- **Backend Dockerfile:** multi-stage `maven:3.9-eclipse-temurin-17` → `eclipse-temurin:17-jre-jammy`, non-root, layered jar, tini PID 1, `HEALTHCHECK /actuator/health/liveness`
- **Frontend Dockerfile:** `node:20-alpine` build → `nginx:1.27-alpine`, custom `nginx.conf` with SPA fallback + gzip + cache headers

### Kubernetes (manifests in `infra/k8s/`, Helm in `infra/charts/nearjobs/`)
- Deployments: backend (≥2 staging, ≥3 prod), frontend (≥2)
- Ingress: Nginx + cert-manager; routes `/` → frontend, `/api` → backend, `/ws` → backend (websocket annotations + sticky session)
- HPA: backend min=2 max=10, target CPU 70% + custom rps metric
- PDB: `minAvailable=1` on backend
- NetworkPolicy: deny-all default, explicit allow rules
- ServiceMonitor (Prometheus Operator) scraping `/actuator/prometheus`
- CronJobs: nightly `pg_dump → S3`, hourly job-expiry safety net
- Secrets: sealed-secrets / external-secrets (never committed)

### CI/CD (GitHub Actions)
| Workflow | Trigger | Action |
|---|---|---|
| `backend-ci.yml` | PR / push | mvn verify (Testcontainers), JaCoCo → Codecov, build & push image |
| `frontend-ci.yml` | PR / push | lint, tsc, vitest, build, Playwright (3 browsers), build & push |
| `security.yml` | PR / nightly | Trivy, OWASP dep-check, gitleaks, CodeQL |
| `deploy-staging.yml` | push to `develop` | helm upgrade `--install` against `nearjobs-staging`, smoke tests |
| `deploy-prod.yml` | tag `v*.*.*` + manual approval | Flyway migrate (init container) → helm upgrade → smoke + synthetic → auto-rollback on failed readiness |

### Backup / DR
- **RPO 15 min** via WAL archiving · **RTO 1 hr**
- Nightly `pg_dump` to S3 (encrypted, 30-day retention) + 7-day PITR
- Quarterly restore-to-staging drill, runbook in `docs/DEPLOYMENT.md`

---

## 7. Implementation Phases & Task Graph

```
P0 ─► P1 ─► P2 ─► P3 ─► P4 ─► P5 ─► P6 ─► P7 ─► P12 ─► P13 ─► P14
            │                                          ▲
            └─► P8 ─► P9                               │
                  └─► P10 ──────────────────────────┐  │
                  └─► P11 ──────────────────────────┴──┘
```

| # | Phase | Branch | Depends |
|---|---|---|---|
| P0 | Foundation & repo scaffolding | `feature/nearjobs-foundation` | — |
| P1 | DB schema & migrations | (cont. of P0) | P0 |
| P2 | Auth (OTP + JWT + refresh rotation) | `feature/nearjobs-auth` | P1 |
| P3 | User profiles & uploads (S3 presigned) | `feature/nearjobs-user-profiles` | P2 |
| P4 | Jobs + geo & full-text search | `feature/nearjobs-jobs-geosearch` | P3 |
| P5 | Applications (state machine) | `feature/nearjobs-applications` | P4 |
| P6 | Notifications (DB + email + SMS + WS) | `feature/nearjobs-notifications` | P5 |
| P7 | Admin moderation, reports, analytics, audit | `feature/nearjobs-admin` | P6 |
| P8 | Frontend public + auth + layout | `feature/nearjobs-frontend-public` | P2 |
| P9 | Frontend jobseeker | `feature/nearjobs-frontend-jobseeker` | P5, P8 |
| P10 | Frontend employer | `feature/nearjobs-frontend-employer` | P7, P8 |
| P11 | Frontend admin | `feature/nearjobs-frontend-admin` | P7, P8 |
| P12 | Observability, perf, hardening | (subset of deploy) | P7, P11 |
| P13 | Deployment (Docker, k8s, Helm, CI/CD) | `feature/nearjobs-deploy` | P12 |
| P14 | Docs, seed data, release | `feature/nearjobs-platform` (final integration) | P13 |

**Critical path:** P0 → P1 → P2 → P3 → P4 → P5 → P6 → P7 → P12 → P13 → P14
**Parallelizable:** P8 starts when P2 is in review; P9/P10/P11 run in parallel after their backend deps land; docs (P14) authored incrementally.

Each phase has its own `qa_gates` (in `ARCHITECTURE.json → implementation_phases[*].qa_gates`) — green CI + JUnit (BE) + Playwright (UI) + coverage thresholds + no HIGH/CRITICAL vulns + OpenAPI updated.

---

## 8. Risk Register

| Risk | Mitigation |
|---|---|
| PostGIS perf at scale | GIST + composite indexes; k6 + EXPLAIN ANALYZE on 100k seed; query-plan tests |
| OTP SMS cost / abuse | per-phone + per-IP limits; hCaptcha after threshold (flag-gated) |
| WebSocket multi-instance | start with simple broker; documented path to RabbitMQ/Redis broker relay |
| PII in logs | Logback masking patterns; review checklist; CodeQL custom queries |
| Resume malware | MIME + magic-byte checks; 5MB cap; ClamAV hook for prod |
| Migration drift | Flyway forward-only with compat windows; CI runs against staging schema snapshot |
| IDOR / cross-tenant | service-layer ownership checks + dedicated security tests per resource |

---

## 9. Global Rules — Acknowledged

- ✅ Feature branch only · no direct push to `main`
- ✅ Preserve existing architecture · work only on assigned task
- ✅ JUnit required for backend changes · Playwright required for UI changes
- ✅ QA must pass before merge
- ✅ No destructive ops (drop/truncate/force-push/etc.) without explicit human approval
- ✅ No secrets / `.env` printed
- ✅ Every agent outputs JSON first

---

## 10. Handoff

**Next agent:** `nearjobs-worker`
**Instruction:** Implement phases P0..P14 in order (with allowed parallelization per `task_graph`) on dedicated feature branches that all merge into `feature/nearjobs-platform`. Output JSON status first. Do not reduce scope.

**Sources of truth:**
- [`/Users/nanofactory/ai-sdlc-factory/projects/nearjobs/SPEC.json`](../SPEC.json)
- [`/Users/nanofactory/ai-sdlc-factory/projects/nearjobs/ARCHITECTURE.json`](../ARCHITECTURE.json)
- This document (summary)
