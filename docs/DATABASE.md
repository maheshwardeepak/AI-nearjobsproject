# Database schema

PostgreSQL 16 with PostGIS 3.4. Migrations live in
`backend/src/main/resources/db/migration` and are applied by Flyway on
backend startup.

## Migration policy

- **Forward only.** Never edit a committed migration.
- **One concern per migration.** Add columns, indexes and back-fills as
  separate `V<N>__*.sql` files.
- **Idempotent seed migrations** use `ON CONFLICT DO NOTHING`.

## Conventions

- Enums are stored as `VARCHAR` columns with a `CHECK (col IN (...))`
  constraint, not Postgres `ENUM` types. This keeps the JPA mapping
  portable (`EnumType.STRING`) and lets us add new enum values via a
  regular migration instead of a one-off `ALTER TYPE`.
- All timestamps are `TIMESTAMPTZ`, stored in UTC.
- IDs are `UUID` generated server-side via `gen_random_uuid()` (pgcrypto).
  Audit logs use `BIGSERIAL` because they're append-only and ordering is
  meaningful.

## Tables

| Table                | Purpose                                    | Notable indexes |
|----------------------|--------------------------------------------|-----------------|
| `users`              | Identity, role, status, prefs (JSONB)      | role, status, email |
| `jobseeker_profiles` | Skills, location, salary expectations      | GIST(current_location), GIN(skills), city |
| `employer_profiles`  | Company name, size, verification           | verified, company_name, GIST(primary_location) |
| `jobs`               | Job postings                               | GIST(location), GIN(search_vector), GIN(skills_required), (status, published_at), GIN(title trgm) |
| `applications`       | Jobseeker → job applications               | (job_id, jobseeker_id) UNIQUE, applied_at DESC |
| `saved_jobs`         | Jobseeker bookmarks                        | (jobseeker_id, job_id) UNIQUE |
| `notifications`      | In-app + email + SMS audit                 | (user_id, created_at) partial WHERE read_at IS NULL |
| `otp_tokens`         | OTP issuance audit (live tokens in Redis)  | phone, email, expires_at |
| `refresh_tokens`     | Hashed refresh tokens for JWT rotation     | user_id, expires_at |
| `reports`            | User-submitted moderation reports          | (status, created_at), (target_type, target_id) |
| `audit_logs`         | Append-only privileged-action history      | (actor_id, created_at), (entity_type, entity_id, created_at) |

## Generated `search_vector`

`jobs.search_vector` is a `tsvector` GENERATED ALWAYS column built from:

- title (weight A)
- skills_required (weight B)
- description (weight C)

Indexed with GIN. Searched via `plainto_tsquery('simple', :keyword)` and
scored with `ts_rank_cd` in `JobSearchRepositoryImpl`.

## Triggers

- `set_updated_at` — fires `BEFORE UPDATE` on `users`, `jobseeker_profiles`,
  `employer_profiles`, `jobs`, `applications` to refresh `updated_at`.
- `sync_application_count` — fires `AFTER INSERT|DELETE` on `applications`
  to keep `jobs.application_count` in sync.

## Geospatial query

The canonical job-search query (in `JobSearchRepositoryImpl`):

```sql
SELECT j.*, ST_Distance(j.location, ST_MakePoint(:lng, :lat)::geography) AS dist
FROM jobs j
JOIN employer_profiles e ON e.id = j.employer_id
WHERE j.status = 'ACTIVE'
  AND ST_DWithin(j.location, ST_MakePoint(:lng, :lat)::geography, :radiusMeters)
  AND (:keyword IS NULL OR j.search_vector @@ plainto_tsquery('simple', :keyword))
ORDER BY (
    0.4 * ts_rank_cd(j.search_vector, plainto_tsquery('simple', :keyword)) +
    0.4 * (1 - LEAST(ST_Distance(j.location, ST_MakePoint(:lng, :lat)::geography) / :radiusMeters, 1.0)) +
    0.2 * (1 / (1 + EXTRACT(EPOCH FROM (NOW() - j.published_at)) / 86400.0))
) DESC
LIMIT :limit OFFSET :offset;
```

Performance target: p95 < 300 ms with 100k active jobs and a 25 km radius.

## Backups

- Local / staging: `scripts/backup.sh` writes a gzipped `pg_dump` to
  `./backups/`. Cron at 6h cadence.
- Production: managed Postgres with point-in-time recovery via WAL
  archiving — RPO 15 min, RTO 1 hour per the SLO in
  [ARCHITECTURE.md](ARCHITECTURE.md).

## Restore

```bash
gunzip -c backups/nearjobs-20260506T100000Z.sql.gz \
  | psql -h <host> -U nearjobs -d nearjobs
```

For point-in-time recovery on managed Postgres, follow the cloud provider's
runbook (RDS: snapshot + restore-to-time; Cloud SQL: clone with
`pointInTime`).
