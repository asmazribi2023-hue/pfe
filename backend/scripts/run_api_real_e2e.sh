#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BASE_URL="${BASE_URL:-http://localhost:8084/api/v1}"
LOG_FILE="${LOG_FILE:-$ROOT_DIR/target/api-real-e2e-backend.log}"
mkdir -p "$(dirname "$LOG_FILE")"

BACKEND_STARTED_BY_SCRIPT=0
BACKEND_PID=""

cleanup() {
  if [[ "$BACKEND_STARTED_BY_SCRIPT" -eq 1 && -n "$BACKEND_PID" ]]; then
    kill "$BACKEND_PID" >/dev/null 2>&1 || true
    wait "$BACKEND_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT

backend_reachable() {
  local code
  code="$(curl -sS -o /dev/null -w "%{http_code}" "$BASE_URL/auth/login" || true)"
  [[ "$code" != "000" ]]
}

if backend_reachable; then
  echo "Using existing backend at $BASE_URL"
else
  echo "Starting backend (logs: $LOG_FILE)"
  (
    cd "$ROOT_DIR"
    ./mvnw -q -DskipTests spring-boot:run >"$LOG_FILE" 2>&1
  ) &
  BACKEND_PID="$!"
  BACKEND_STARTED_BY_SCRIPT=1

  for _ in $(seq 1 120); do
    if backend_reachable; then
      echo "Backend is reachable at $BASE_URL"
      break
    fi
    sleep 2
  done

  if ! backend_reachable; then
    echo "Backend did not become reachable in time"
    echo "Last backend log lines:"
    tail -n 80 "$LOG_FILE" || true
    exit 1
  fi
fi

BASE_URL="$BASE_URL" "$ROOT_DIR/scripts/api_real_e2e.sh"
