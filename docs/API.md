# API reference

The canonical contract is the OpenAPI 3.1 document served at runtime:

- **Swagger UI:** `/swagger-ui.html`
- **OpenAPI JSON:** `/v3/api-docs`

This file is a *route map* for humans. Every endpoint has a `@Operation`
summary in the source.

All paths are prefixed with `/api/v1`.

## Errors

Every error is a [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807) `application/problem+json`
envelope:

```json
{
  "type":      "https://nearjobs.local/errors/conflict",
  "title":     "Conflict",
  "status":    409,
  "detail":    "You have already applied to this job",
  "instance":  "/api/v1/jobs/abc/apply",
  "code":      "conflict",
  "timestamp": "2026-05-06T14:23:00Z"
}
```

For `validation_failed`, the body also contains an `errors` array:

```json
{
  "code": "validation_failed",
  "errors": [{"field": "phone", "message": "must match \"^\\+?...\"", "code": "Pattern"}]
}
```

## Status codes

| Code                     | When                                                |
|--------------------------|-----------------------------------------------------|
| `unauthorized`           | Missing / invalid / expired token (401)             |
| `forbidden`              | Authenticated but not allowed (403)                 |
| `not_found`              | Entity does not exist or not visible to caller (404) |
| `conflict`               | State precondition failed (e.g. duplicate apply)    |
| `validation_failed`      | Bean Validation rejected the payload (400)          |
| `bad_request`            | Cross-field validation failed (400)                 |
| `rate_limit_exceeded`    | OTP send / attempt rate exceeded (429)              |
| `internal_error`         | Unhandled exception — opaque (500)                  |

## Endpoint groups

### Authentication (`/auth`)

| Method | Path                  | Notes |
|--------|-----------------------|-------|
| POST   | `/auth/otp/request`   | Public; sends OTP |
| POST   | `/auth/otp/verify`    | Public; returns access+refresh tokens |
| POST   | `/auth/register`      | Public; jobseeker or employer only |
| POST   | `/auth/login`         | Public; password fallback |
| POST   | `/auth/refresh`       | Public; rotates the refresh token |
| POST   | `/auth/logout`        | Public; revokes the supplied refresh token |
| GET    | `/auth/me`            | Bearer; returns the calling user |

### Users (`/users`)

| Method | Path             | Notes |
|--------|------------------|-------|
| GET    | `/users/me`      | Bearer |
| PATCH  | `/users/me`      | Bearer; updates fullName / email / locale |
| DELETE | `/users/me`      | Bearer; soft-deletes |
| GET    | `/users/{id}`    | Bearer; **redacted** projection (no phone/email) |

### Jobseeker profile (`/jobseekers`)

| Method | Path                                | Role       |
|--------|-------------------------------------|------------|
| GET    | `/jobseekers/me/profile`            | JOBSEEKER  |
| PUT    | `/jobseekers/me/profile`            | JOBSEEKER  |
| GET    | `/jobseekers/me/applications`       | JOBSEEKER  |
| GET    | `/jobseekers/me/saved-jobs`         | JOBSEEKER  |
| POST   | `/jobseekers/me/saved-jobs/{jobId}` | JOBSEEKER  |
| DELETE | `/jobseekers/me/saved-jobs/{jobId}` | JOBSEEKER  |

### Employer profile (`/employers`)

| Method | Path                            | Role     |
|--------|---------------------------------|----------|
| GET    | `/employers/me/profile`         | EMPLOYER |
| PUT    | `/employers/me/profile`         | EMPLOYER |
| GET    | `/employers/me/jobs`            | EMPLOYER |
| GET    | `/employers/me/applications`    | EMPLOYER |
| GET    | `/employers/{id}`               | Bearer; public projection |

### Jobs (`/jobs`)

Public:

| Method | Path                          | Notes |
|--------|-------------------------------|-------|
| GET    | `/jobs/search`                | Geo + full-text + filters + pagination |
| GET    | `/jobs/nearby`                | Alias for `/search` with no keyword |
| GET    | `/jobs/{slug}/by-slug`        | Increments view count for ACTIVE |

Authenticated:

| Method | Path             | Role              |
|--------|------------------|-------------------|
| GET    | `/jobs/{id}`     | Any; jobseeker gets `distanceMeters` |

Employer:

| Method | Path                          | Role     |
|--------|-------------------------------|----------|
| POST   | `/jobs`                       | EMPLOYER |
| PUT    | `/jobs/{id}`                  | EMPLOYER (owner) |
| POST   | `/jobs/{id}/publish`          | EMPLOYER (owner) |
| POST   | `/jobs/{id}/pause`            | EMPLOYER (owner) |
| POST   | `/jobs/{id}/resume`           | EMPLOYER (owner) |
| POST   | `/jobs/{id}/close`            | EMPLOYER (owner) |

### Applications (`/applications`, `/jobs/{jobId}/...`)

| Method | Path                                  | Role             |
|--------|---------------------------------------|------------------|
| POST   | `/jobs/{jobId}/apply`                 | JOBSEEKER        |
| GET    | `/jobs/{jobId}/applications`          | EMPLOYER (owner) |
| POST   | `/applications/{id}/withdraw`         | JOBSEEKER (owner)|
| POST   | `/applications/{id}/status`           | EMPLOYER (owner) |
| GET    | `/applications/{id}`                  | Either side; auto-flips SUBMITTED→VIEWED for the employer |

### Notifications (`/notifications`)

| Method | Path                              | Role      |
|--------|-----------------------------------|-----------|
| GET    | `/notifications`                  | Bearer    |
| GET    | `/notifications/unread-count`     | Bearer    |
| POST   | `/notifications/{id}/read`        | Bearer    |
| POST   | `/notifications/read-all`         | Bearer    |

### Reports

| Method | Path             | Role       |
|--------|------------------|------------|
| POST   | `/reports`       | Bearer (any role) |

### Admin (`/admin`, ADMIN role only)

| Method | Path                                        | Notes |
|--------|---------------------------------------------|-------|
| GET    | `/admin/users`                              | role+status+q filters |
| GET    | `/admin/users/{id}`                         |       |
| PATCH  | `/admin/users/{id}`                         | mutate status/role/verification |
| POST   | `/admin/users/{id}/suspend`                 |       |
| POST   | `/admin/users/{id}/reactivate`              |       |
| GET    | `/admin/jobs`                               | status filter |
| POST   | `/admin/jobs/{id}/approve`                  | honours 2-active rule |
| POST   | `/admin/jobs/{id}/reject`                   | with moderation notes |
| POST   | `/admin/jobs/{id}/close`                    | force-close |
| POST   | `/admin/employers/{id}/verify`              | toggle verification |
| GET    | `/admin/reports`                            | status/target filters |
| POST   | `/admin/reports/{id}/claim`                 | OPEN→REVIEWING |
| POST   | `/admin/reports/{id}/resolve`               | resolve or dismiss |
| GET    | `/admin/analytics`                          | counts snapshot |
