#!/usr/bin/env bash
# Arrenca la build de build/ amb la configuracio del .env. La web queda a http://localhost:8080
# Abans: docker compose up -d  i  ./scripts/build-release.sh
set -euo pipefail
cd "$(dirname "$0")/.."

[ -f .env ] || { echo "Falta el .env (cp .env.example .env)"; exit 1; }
[ -f build/redline.jar ] || { echo "Falta la build: ./scripts/build-release.sh"; exit 1; }
set -a; . ./.env; set +a
mkdir -p "$REDLINE_STORAGE_DIR"

export REDLINE_FRONTEND_DIR="$PWD/build/frontend"
exec java -jar build/redline.jar
