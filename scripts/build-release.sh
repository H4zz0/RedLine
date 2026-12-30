#!/usr/bin/env bash
# Genera la build de la release a build/: el frontend compilat i el jar del backend.
# Us, des de l'arrel:  ./scripts/build-release.sh
set -euo pipefail
cd "$(dirname "$0")/.."

rm -rf build
mkdir -p build

# Frontend: dependencies exactes del package-lock i build a build/frontend.
(cd frontend && npm ci && npm run build -- --outDir ../build/frontend --emptyOutDir)

# Backend: les proves es passen a part amb run-tests.sh (necessiten les bases en marxa).
(cd backend && sh ./mvnw -q -DskipTests package)
cp backend/target/redline-*.jar build/redline.jar

echo "Build feta a build/: build/redline.jar i build/frontend/"
