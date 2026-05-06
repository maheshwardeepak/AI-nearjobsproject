#!/usr/bin/env bash
# Quickly verifies the local stack is reachable and reports per-service status.
# Usage:
#   ./scripts/healthcheck.sh
set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
FRONT_BASE="${FRONT_BASE:-http://localhost:5173}"

probe() {
  local label="$1" url="$2" pattern="$3"
  local code body
  if ! body=$(curl -s -m 5 -o /tmp/njhc.body -w '%{http_code}' "$url" 2>/dev/null); then
    echo "  [FAIL] $label  (unreachable: $url)"
    return 1
  fi
  code=$body
  if [[ "$code" -ge 200 && "$code" -lt 400 ]]; then
    if [[ -z "$pattern" ]] || grep -q "$pattern" /tmp/njhc.body; then
      echo "  [ OK ] $label  ($url -> $code)"
    else
      echo "  [WARN] $label  ($url -> $code, body did not match /$pattern/)"
    fi
  else
    echo "  [FAIL] $label  ($url -> $code)"
  fi
}

echo "NearJobs healthcheck"
probe "Backend liveness"  "$API_BASE/actuator/health/liveness"  '"status":"UP"'
probe "Backend readiness" "$API_BASE/actuator/health/readiness" '"status":"UP"'
probe "Backend health"    "$API_BASE/api/v1/health"             '"status":"UP"'
probe "Swagger UI"        "$API_BASE/swagger-ui.html"            ''
probe "Frontend"          "$FRONT_BASE"                          ''
