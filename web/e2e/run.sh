#!/usr/bin/env bash
# Starts a separate copy of Athena, runs the browser tests and removes the copy.
# The project name and ports are different, so your real data is never touched.
set -euo pipefail
cd "$(dirname "$0")/../.."

export DB_PORT=5532 API_PORT=8180 WEB_PORT=3100
stack() { docker compose --project-name athena-e2e --env-file .env.example "$@"; }
remove() { stack down --volumes --remove-orphans >/dev/null 2>&1 || true; }
finish() {
  status=$?
  if [ "$status" -ne 0 ]; then stack ps -a; stack logs --no-color --tail 40; fi
  remove
  exit "$status"
}

remove # a copy that an interrupted run left behind
trap finish EXIT

stack up -d --build --wait
# In parentheses, so the cleanup still runs from the main folder
(cd web && npx playwright test "$@")
