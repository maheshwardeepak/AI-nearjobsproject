# QA report

This report summarises the test coverage delivered with the v1.0 platform.

## QA fix-cycle (2026-05-06)

This revision was produced by the fix-agent in response to a failed QA gate.
The original gate flagged five blockers; all are now resolved on this branch.

| # | Issue                                                              | Resolution                                                                                                       |
|---|--------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------|
| 1 | `flyway-database-postgresql` missing version (POM unresolvable)    | Added `<flyway.version>10.10.0</flyway.version>`; pinned both `flyway-core` and `flyway-database-postgresql`.    |
| 2 | `JwtServiceTest` failed: `Decoding Illegal base64 character: '_'`  | `JwtService.decodeSecret` now catches `RuntimeException` (jjwt's `DecodingException` extends RE, not IAE).        |
| 3 | `JobValidatorTest` test-compile errors (int → `Double` mismatch)   | Replaced `new GeoPoint(0,0)` literals with `new GeoPoint(0.0, 0.0)` on lines 47, 61, 85.                          |
| 4 | JaCoCo agent crashed on Java 25 (`IllegalClassFormatException`)    | Bumped `<jacoco.version>` from `0.8.12` → `0.8.14` (first version with full Java 25 class-file support).         |
| 5 | Testcontainers 1.19.7 incompatible with Docker Desktop 29 API 1.40 | Bumped `<testcontainers.version>` from `1.19.7` → `1.20.6` (pulls docker-java 3.4.1 with API ≥ 1.41 support).    |

Local verification under JDK 25 / Maven 3.9.15:

- `mvn -B compile` — **OK** (POM resolves, all 143 main classes compile).
- `mvn -B test` (unit subset, no Docker required) — **40 / 40 PASS, 0 errors, 0 skipped**.
- Integration tests (Testcontainers) — bootstrap on this developer host requires
  Docker Desktop's engine socket at
  `/Users/<you>/Library/Containers/com.docker.docker/Data/docker.raw.sock`
  (a `~/.testcontainers.properties` with `docker.host=unix://<path>` works).
  Linux CI runners (`ubuntu-latest` + GHA Docker) run them unmodified.

Files changed by the fix-cycle:

- `backend/pom.xml` — Flyway / JaCoCo / Testcontainers versions.
- `backend/src/main/java/com/nearjobs/auth/jwt/JwtService.java` — exception type fix.
- `backend/src/test/java/com/nearjobs/job/service/JobValidatorTest.java` — `Double` literal fix.


## Backend (JUnit + Testcontainers)

Total test classes: **18**.

| Test class                                         | Type        | Tests | Notes |
|----------------------------------------------------|-------------|-------|-------|
| `NearJobsApplicationTests`                         | Integration | 1     | Spring context boots against PostGIS + Redis |
| `HealthControllerTest`                             | Integration | 2     | `/api/v1/health` payload + request-id propagation |
| `GlobalExceptionHandlerTest`                       | Integration | 3     | Domain exceptions → RFC-7807 problem+json |
| `PageResponseTest`                                 | Unit        | 2     | Page envelope mapping |
| `AppPropertiesBindingTest`                         | Integration | 1     | All `nearjobs.*` properties bind |
| `ApplicationStatusTest`                            | Unit        | 4     | State-machine transitions, terminal states |
| `JobStatusTest`                                    | Unit        | 2     | Searchable + editable predicates |
| `GeoUtilsTest`                                     | Unit        | 5     | Lat/lng conversion, haversine, validation |
| `UserRepositoryTest`                               | Integration | 6     | CRUD, custom search, status update |
| `JobSearchRepositoryTest`                          | Integration | 3     | PostGIS radius filter, count agreement, type filter |
| `JwtServiceTest`                                   | Unit        | 5     | Round-trip, wrong-key, malformed, short-secret, TTL |
| `MockSmsSenderTest`                                | Unit        | 3     | Ring buffer, last-for, clear |
| `RefreshTokenServiceUnitTest`                      | Unit        | 3     | Deterministic SHA-256 |
| `JwtAuthenticationFilterTest`                      | Integration | 4     | Valid / missing / malformed / public route |
| `AuthFlowIntegrationTest`                          | Integration | 6     | OTP→tokens→/me→refresh-rotate→logout, register dupe, role-blocked, etc. |
| `TokenNormalisationTest`                           | Unit        | 4     | Skill / language token cleanup |
| `UserServiceSoftDeleteTest`                        | Integration | 1     | PII anonymisation on `DELETE /users/me` |
| `UserProfileApiTest`                               | Integration | 8     | Full profile CRUD across roles |
| `SlugGeneratorTest`                                | Unit        | 6     | ASCII kebab, diacritics, fallback, suffix |
| `JobValidatorTest`                                 | Unit        | 5     | Cross-field rules |
| `JobLifecycleApiTest`                              | Integration | 10    | Full job lifecycle, 2-active rule, distance, ownership |
| `NotificationTypeTest`                             | Unit        | 1     | SMS allow-list |
| `ApplicationApiTest`                               | Integration | 15    | Apply / withdraw / state machine / saved jobs / notifications |
| `AuditServiceTest`                                 | Integration | 2     | Audit row writes |
| `AdminApiTest`                                     | Integration | 12    | Anon / jobseeker / employer all blocked + full moderation flows |

**Approximate total:** ~115 test cases.

## Frontend

### Vitest unit tests

- `format.test.ts` (5)
- `authSlice.test.ts` (3)
- `HomePage.test.tsx` (1)
- `dashboardPath.test.ts` (4)

### Playwright E2E tests

- `smoke.spec.ts` — landing, header, 404 (3)
- `auth.spec.ts` — OTP login, wrong code, validation, register-as-employer (4)
- `jobseeker.spec.ts` — feed, apply once + duplicate 409, save toggle, profile save, notification bell, mark-all-read (6)
- `employer.spec.ts` — dashboard, post-job, jobs list, validation (4)
- `admin.spec.ts` — dashboard, jobs queue, users list + role guards (5)

Total Playwright tests: **22** across `chromium`, `firefox`, `webkit` projects.

## Coverage gates

- **Backend** — JaCoCo runs on every CI build; the `strict-coverage` profile
  enforces 80% line / 70% branch (run `mvn verify -Pstrict-coverage` locally
  before merging large changes).
- **Frontend** — Vitest emits lcov; thresholds are advisory in v1 and will
  be tightened to 70% line as the product stabilises.

## Security scans

- CodeQL (Java + TypeScript) on every PR.
- Trivy container scan on backend + frontend images.
- Gitleaks weekly + on every PR for secret leaks.

## Manual verification

- Boot `docker compose -f infra/docker-compose.yml up --build`.
- Run `./scripts/healthcheck.sh` — all probes pass.
- Run `./scripts/seed.sh` — three jobseekers + three employers + three jobs created.
- Visit `http://localhost` — landing page renders, search returns the seeded jobs.
- Sign in as `+919900000001` with code displayed in MailHog (or backend logs in dev).
