#!/usr/bin/env bash
# Dumps the live PostgreSQL database to a timestamped .sql.gz under ./backups.
# Intended for local / staging use; production should use managed snapshots
# plus WAL archiving (see docs/DEPLOYMENT.md).
#
# Usage:
#   PG_HOST=localhost PG_USER=nearjobs PG_DB=nearjobs ./scripts/backup.sh
set -euo pipefail

PG_HOST="${PG_HOST:-localhost}"
PG_PORT="${PG_PORT:-5432}"
PG_USER="${PG_USER:-nearjobs}"
PG_DB="${PG_DB:-nearjobs}"
OUT_DIR="${OUT_DIR:-./backups}"

command -v pg_dump >/dev/null 2>&1 || { echo "pg_dump not found"; exit 1; }

mkdir -p "$OUT_DIR"
ts=$(date -u +'%Y%m%dT%H%M%SZ')
out="$OUT_DIR/nearjobs-$ts.sql.gz"

echo "Dumping $PG_DB from $PG_HOST:$PG_PORT to $out"
PGPASSWORD="${PG_PASSWORD:-}" pg_dump \
  -h "$PG_HOST" -p "$PG_PORT" -U "$PG_USER" \
  --no-owner --no-acl --format=plain "$PG_DB" \
  | gzip -9 > "$out"

# Keep only the last 14 backups.
ls -1t "$OUT_DIR"/nearjobs-*.sql.gz 2>/dev/null | tail -n +15 | xargs -r rm -f

echo "Done: $out"
