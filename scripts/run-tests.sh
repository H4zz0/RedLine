#!/usr/bin/env bash
# Passa totes les proves del backend amb la configuracio del .env.
# Les unitaries no necessiten res; RedlineApplicationTests necessita les dues bases (docker compose up -d).
set -euo pipefail
cd "$(dirname "$0")/.."

[ -f .env ] || { echo "Falta el .env (cp .env.example .env)"; exit 1; }
set -a; . ./.env; set +a
mkdir -p "$REDLINE_STORAGE_DIR"

cd backend
sh ./mvnw test
