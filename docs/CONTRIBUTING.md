# Contributing to NearJobs

Thanks for your interest! This project follows a strict review process to
keep quality high.

## Branching

- Default branch is `main`. **Never** push directly.
- Branch from `main` using `feature/<scope>-<short-desc>`
  (e.g. `feature/employer-bulk-actions`).
- Bug-fix branches: `fix/<issue-id>-<desc>`.
- Documentation-only branches: `docs/<scope>`.

## Commit messages

We use [Conventional Commits](https://www.conventionalcommits.org/):

```
feat(applications): allow employers to bulk-shortlist
fix(auth): rotate refresh token on /me when it expires within 5 minutes
docs(deployment): document RDS failover steps
```

The first line is ≤72 characters. Multi-line bodies explain the *why*, not
the *what*.

## Required tests

| Change touches                         | Tests required                       |
|----------------------------------------|--------------------------------------|
| Backend Java (`backend/src/main`)      | JUnit (Testcontainers if DB-touching) |
| Backend SQL (`db/migration`)           | Repository test that hits the new column / table |
| Frontend UI (`frontend/src`)           | Playwright happy-path + key error path |
| Frontend pure helpers (`frontend/src/lib`) | Vitest unit tests              |

Coverage targets (backend): 80% line / 70% branch on touched packages.

## Review checklist

Before requesting review, confirm:

- [ ] CI is green (lint, type-check, unit, integration, build)
- [ ] No unrelated changes
- [ ] No `console.log`, `System.out.println`, or commented-out code
- [ ] No new placeholder methods / `return null` / `UnsupportedOperationException`
- [ ] DTOs use existing types from `frontend/src/api/types.ts`
- [ ] New endpoints documented with `@Operation` + Swagger tag
- [ ] SECURITY.md updated if you change auth, CORS, headers, or audit
- [ ] CHANGELOG.md updated under "Unreleased"

## Code style

- **Java** — Google Java style (4-space indent, 100-char lines, no wildcard imports).
- **TypeScript** — Prettier + ESLint (run `npm run format` before pushing).
- **SQL** — UPPERCASE keywords, snake_case identifiers, one statement per line.

## Adding a new backend feature

A *feature* is the full vertical slice:

1. **Migration** — `V<N>__<name>.sql` (Flyway never edits old migrations).
2. **Entity** — JPA in the right module.
3. **Repository** — Spring Data with derived queries (or custom JPQL).
4. **DTO** — request + response records (validated).
5. **Service** — business logic with `@Transactional`, no cross-module imports
   (use module ports if needed, like `JobseekerLocationLookup`).
6. **Controller** — thin; just maps HTTP to service. `@PreAuthorize` for role.
7. **Tests** — at least one `@SpringBootTest` integration test exercising the
   HTTP layer.

## Adding a new frontend feature

1. **Types** — extend `frontend/src/api/types.ts` if the backend DTO is new.
2. **API slice** — add endpoints to the matching `*Api.ts` (auth/jobs/...).
3. **Page component** — under `frontend/src/pages/<role>/`.
4. **Route** — register in `frontend/src/routes/router.tsx` with the right
   `<ProtectedRoute roles={...}>`.
5. **Validation** — zod schema in `frontend/src/lib/validators.ts`.
6. **Playwright test** — at least the happy path; mock the API via
   `frontend/tests/e2e/fixtures/mockApi.ts`.

## Reporting bugs

Open a GitHub issue with:

- expected vs actual behaviour
- steps to reproduce (curl / Playwright snippet preferred)
- environment (browser, OS, deployment target)
- relevant log snippet

For security issues, see `docs/SECURITY.md` — do not open a public issue.
