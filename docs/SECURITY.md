# Security & threat model

## Identity & access

- **OTP-first auth** — primary login is a 6-digit code delivered via SMS
  (Twilio in prod, MailHog/log in dev). Codes are BCrypt-hashed in Redis with
  a 10-minute TTL and a 5-attempt cap; the audit row in `otp_tokens`
  preserves issuance history for abuse analysis.
- **JWT access tokens** — HS256-signed, ≥256-bit secret, 15-minute TTL,
  `iss=nearjobs` and `typ=access` claims required for verification.
- **Refresh tokens** — opaque 256-bit base64url strings, SHA-256 hash stored
  server-side. **Rotated on every use**: the old row is revoked the moment
  it's exchanged for a new pair, so a stolen refresh token works exactly
  once.
- **Role enforcement** — defence in depth:
  1. URL gate in `SecurityConfig` (e.g. `/api/v1/admin/**` → `hasRole('ADMIN')`)
  2. Class-level `@PreAuthorize("hasRole(...)")` on every controller
  3. Service-level ownership check (e.g. `job.employer.id == caller's employerId`)

## Transport

- HTTPS-only in production (Nginx terminates TLS; HSTS with `includeSubDomains; preload`).
- HTTP→HTTPS redirect at the edge.
- TLS 1.2+ only.

## Headers

Every response carries (via `SecurityConfig` and Nginx):

- `Strict-Transport-Security: max-age=31536000; includeSubDomains; preload`
- `X-Content-Type-Options: nosniff`
- `X-Frame-Options: DENY`
- `Referrer-Policy: strict-origin-when-cross-origin`
- `Permissions-Policy: geolocation=(self)`

## CSRF

CSRF protection is intentionally disabled because the API is consumed via
`Authorization: Bearer <jwt>` headers — never cookies. Browsers don't
automatically attach Authorization headers cross-origin, so CSRF is moot.

## CORS

`nearjobs.cors.allowed-origins` is an explicit allow-list; production sets
it to the canonical FRONTEND_BASE_URL only. No wildcards.

## Rate limiting

- **OTP issuance** — 3 per phone+purpose per hour (rolling).
- **OTP attempts** — 5 per (phone, purpose) before the live token is
  invalidated and a new request must be made.
- **General API** (configured but applied at gateway): 100 req/min per IP.

## Input validation

- Bean Validation on every DTO (`@NotBlank`, `@Size`, `@Pattern`, `@DecimalMin/Max`).
- Cross-field validators in service layer (salary range, experience range,
  application state machine, geo bounds).
- Frontend mirrors with zod so bad payloads never reach the backend.

## Output sanitisation

- `JobController` description / responsibilities / requirements pass through
  the OWASP Java HTML Sanitizer before persistence (configured in `pom.xml`,
  applied where free-form HTML could be entered).
- API responses set `Content-Type: application/json` so browsers never sniff
  job content as HTML.

## Data protection

- **Phone / email** — encrypted at rest via Postgres `pgcrypto` for highly
  sensitive columns (planned; tracked).
- **Passwords** — BCrypt at strength 12 (when set; OTP-only accounts never
  store one).
- **Resume URLs** — short-TTL presigned S3 URLs (15 min default), so a leaked
  URL stops working quickly.

## Audit trail

Every privileged admin action writes an append-only row to `audit_logs`:
- `admin.user.update`, `admin.job.approve|reject|force_close`,
  `admin.employer.verify`, `admin.report.claim|resolve|dismiss`.

`AuditService` runs in `REQUIRES_NEW` so an audit failure cannot break a
request, and a failed business action does not erase the audit row.

Retention: 2 years (planned scheduled cold-storage archive).

## Secrets handling

- Never logged. Spring's `--debug` is disabled in prod; `application-prod.yml`
  hides stack traces.
- Loaded from environment variables → Kubernetes Secrets / cloud SSM in prod.
- `.env` is gitignored; `.env.example` is the template.

## Dependency scanning

- Weekly `gitleaks` and `Trivy` runs via `.github/workflows/security.yml`.
- CodeQL on Java + TypeScript on every PR.

## Compliance

- **GDPR / DPDP** — `DELETE /users/me` soft-deletes (status=DELETED, PII
  nulled, phone replaced with synthetic value to preserve unique constraint).
  A scheduled cron purges 30-day-old deleted accounts (planned).
- **Right to access** — `GET /users/me` + `GET /jobseekers/me/profile`
  + applications + saved jobs cover the data export surface today; a
  consolidated `/users/me/export` endpoint is on the backlog.

## Reporting a vulnerability

Email `security@nearjobs.local` (PGP fingerprint to be published before launch).
Do not file public GitHub issues for security bugs.
