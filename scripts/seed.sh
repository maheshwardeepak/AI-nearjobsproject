#!/usr/bin/env bash
# =====================================================================
# NearJobs - seed demo data into a running local stack.
# Idempotent: re-running is safe (uses curl + the public OTP/register API).
#
# Usage:
#   API_BASE=http://localhost:8080/api/v1 ./scripts/seed.sh
#
# Requires: curl, jq.
# =====================================================================
set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080/api/v1}"

require() { command -v "$1" >/dev/null 2>&1 || { echo "Missing: $1"; exit 1; }; }
require curl
require jq

echo "Seeding NearJobs demo data against $API_BASE"

register() {
  local phone="$1" name="$2" role="$3" email="$4"
  local payload
  payload=$(jq -nc --arg phone "$phone" --arg name "$name" --arg role "$role" --arg email "$email" \
                  '{phone:$phone, fullName:$name, role:$role, email:$email}')
  local code
  code=$(curl -s -o /tmp/njseed.body -w '%{http_code}' \
              -X POST "$API_BASE/auth/register" \
              -H 'Content-Type: application/json' \
              -d "$payload" || true)
  case "$code" in
    201) jq -r '.accessToken' /tmp/njseed.body ;;
    409) echo "  - $phone already exists ($role); skipping" >&2; echo "" ;;
    *)   echo "  ! Registration failed for $phone (HTTP $code): $(cat /tmp/njseed.body)" >&2; echo "" ;;
  esac
}

# Cities for diversity (roughly Mumbai, Bangalore, Delhi, Pune, Hyderabad).
register "+919900000001" "Aarav Sharma"  "JOBSEEKER" "aarav@nj.demo"
register "+919900000002" "Diya Iyer"     "JOBSEEKER" "diya@nj.demo"
register "+919900000003" "Vihaan Kumar"  "JOBSEEKER" "vihaan@nj.demo"

EMP_TOKEN=$(register "+919900000101" "Acme Hiring"   "EMPLOYER"  "acme@nj.demo")
register "+919900000102" "Globex Corp"    "EMPLOYER"  "globex@nj.demo" >/dev/null
register "+919900000103" "Initech"        "EMPLOYER"  "initech@nj.demo" >/dev/null

if [[ -z "$EMP_TOKEN" ]]; then
  echo "Acme Hiring already seeded; skipping job creation."
  exit 0
fi

echo "Posting demo jobs as Acme Hiring…"
post_job() {
  local title="$1" lat="$2" lng="$3" type="$4" mode="$5"
  curl -s -o /dev/null -w '  - created %{http_code}: '"$title"'\n' \
       -X POST "$API_BASE/jobs" \
       -H "Authorization: Bearer $EMP_TOKEN" \
       -H 'Content-Type: application/json' \
       -d "$(jq -nc --arg t "$title" --arg type "$type" --arg mode "$mode" --argjson lat "$lat" --argjson lng "$lng" \
        '{title:$t,
          description:"Sample job posting created by the seed script.",
          jobType:$type, workMode:$mode,
          experienceMin:1, experienceMax:8,
          salaryMin:30000, salaryMax:60000,
          salaryPeriod:"MONTHLY", currency:"INR",
          location:{latitude:$lat, longitude:$lng},
          city:"Mumbai", vacancies:1
        }')"
}

post_job "Senior React Engineer"       19.0760 72.8777 FULL_TIME ONSITE
post_job "Backend Java Developer"      19.0760 72.8777 FULL_TIME REMOTE
post_job "Cashier — South Mumbai"      18.9220 72.8347 PART_TIME ONSITE

echo "Done."
