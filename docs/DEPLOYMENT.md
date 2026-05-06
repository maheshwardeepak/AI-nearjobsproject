# Deployment runbook

## Targets supported

| Target                     | Path                                    |
|----------------------------|-----------------------------------------|
| Local single-host          | `infra/docker-compose.yml`              |
| Production single-host     | `infra/docker-compose.prod.yml`         |
| Kubernetes (raw manifests) | `infra/k8s/*.yaml`                      |
| Kubernetes (Helm)          | `infra/charts/nearjobs/`                |

## Image registry

Images are published to GitHub Container Registry by the GitHub Actions
workflows in `.github/workflows/deploy-staging.yml` and `.github/workflows/deploy-prod.yml`:

- `ghcr.io/<org>/nearjobs-backend:<tag>`
- `ghcr.io/<org>/nearjobs-frontend:<tag>`

Tags:

- `staging` — rolling tag for the latest `main` build
- `latest` and a tag like `v1.0.0` — production releases (manually-triggered)
- 7-character SHA — every commit, useful for rollbacks

## Helm install (recommended)

```bash
helm upgrade --install nearjobs ./infra/charts/nearjobs \
  --namespace nearjobs --create-namespace \
  --set backend.image.tag=v1.0.0 \
  --set frontend.image.tag=v1.0.0 \
  --set global.domain=nearjobs.example.com \
  --set secrets.postgresPassword=$POSTGRES_PASSWORD \
  --set secrets.redisPassword=$REDIS_PASSWORD \
  --set secrets.jwtSecret=$JWT_SECRET \
  --set secrets.s3SecretKey=$S3_SECRET_KEY \
  --set secrets.twilioAuthToken=$TWILIO_AUTH_TOKEN \
  --set secrets.smtpPassword=$SMTP_PASSWORD
```

For repeatable deploys, keep a `values-staging.yaml` / `values-prod.yaml` per
environment and pass `-f values-prod.yaml`.

## Required secrets

| Secret                 | Source                                        |
|------------------------|-----------------------------------------------|
| `POSTGRES_PASSWORD`    | DBA-generated, ≥24 chars                      |
| `REDIS_PASSWORD`       | random, ≥24 chars                             |
| `JWT_SECRET`           | 256-bit random (e.g. `openssl rand -base64 48`) |
| `S3_SECRET_KEY`        | IAM credentials with PutObject + GetObject scoped to bucket |
| `TWILIO_AUTH_TOKEN`    | Twilio console                                |
| `SMTP_PASSWORD`        | transactional email provider (SES/Mailgun/Postmark) |

## Verification

After upgrade, run:

```bash
kubectl rollout status deploy/nearjobs-backend -n nearjobs --timeout=180s
kubectl rollout status deploy/nearjobs-frontend -n nearjobs --timeout=180s
kubectl exec -n nearjobs deploy/nearjobs-backend -- \
  wget -qO- http://localhost:8080/actuator/health
```

External health probe (from outside the cluster):

```bash
curl -fsSL https://nearjobs.example.com/actuator/health
curl -fsSL https://nearjobs.example.com/api/v1/health
```

## Rollback

The Helm release retains revision history (`helm history nearjobs -n nearjobs`).

```bash
helm rollback nearjobs <REVISION> -n nearjobs
```

## Database

- **Migrations** apply on backend startup via Flyway. Forward-only — never
  edit a committed migration.
- **Backups** — production Postgres should run on a managed service (RDS,
  Cloud SQL, Aiven). Self-hosted: cron `scripts/backup.sh` every 6h and
  ship to S3 versioned bucket.
- **Restore RPO** — 15 min via WAL archiving in production. Local restore:
  `gunzip -c backups/<file>.sql.gz | psql -h ... -U nearjobs nearjobs`.

## Observability

- `/actuator/prometheus` is scraped by Prometheus (config in
  `infra/prometheus/prometheus.yml`).
- Loki/Grafana stack: ship JSON logs (logback config emits JSON in
  staging+prod profiles) to Loki via Promtail or Vector.
- Sentry: set `SENTRY_DSN` and `VITE_SENTRY_DSN` via secrets to enable.

## Zero-downtime upgrades

`helm upgrade` rolls the backend Deployment one pod at a time
(`maxUnavailable=25%` by default). Spring Boot's graceful shutdown drains
in-flight requests for 30 seconds before exit; the readiness probe flips
DOWN immediately so the ingress stops routing new traffic to the pod.

## Disaster recovery

| Scenario                         | RTO   | Action                                 |
|----------------------------------|-------|----------------------------------------|
| Backend pod crash                | < 1m  | Auto-recovered by HPA / Deployment     |
| Backend bad release              | 5m    | `helm rollback`                        |
| Postgres node failure (managed)  | 5m    | Failover to read-replica               |
| Postgres data corruption         | 1h    | Restore latest WAL-archived snapshot   |
| Region failure                   | 30m   | DNS failover to standby region (manual)|
