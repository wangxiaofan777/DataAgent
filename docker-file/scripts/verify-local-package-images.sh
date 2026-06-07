#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BACKEND_DOCKERFILE="$ROOT_DIR/docker-file/Dockerfile-backend"
FRONTEND_DOCKERFILE="$ROOT_DIR/docker-file/Dockerfile-frontend"
COMPOSE_FILE="$ROOT_DIR/docker-file/docker-compose.yml"
DOCKERIGNORE="$ROOT_DIR/.dockerignore"
LOCAL_PACKAGE_SCRIPT="$ROOT_DIR/docker-file/scripts/local-package-compose.sh"

fail() {
  printf 'FAIL: %s\n' "$1" >&2
  exit 1
}

assert_not_contains() {
  local file="$1"
  local pattern="$2"
  local label="$3"
  if grep -Eiq "$pattern" "$file"; then
    fail "$label still contains pattern: $pattern"
  fi
}

assert_contains() {
  local file="$1"
  local pattern="$2"
  local label="$3"
  if ! grep -Eiq "$pattern" "$file"; then
    fail "$label is missing pattern: $pattern"
  fi
}

assert_not_contains "$BACKEND_DOCKERFILE" ' AS build|maven|mvn |COPY --from=build|apt install .*git' 'backend Dockerfile'
assert_contains "$BACKEND_DOCKERFILE" 'COPY +data-agent-management/target/.*\.jar +/app/app\.jar' 'backend Dockerfile'

assert_not_contains "$FRONTEND_DOCKERFILE" 'node:|npm install|npm ci|npm run build| AS builder|COPY --from=builder' 'frontend Dockerfile'
assert_contains "$FRONTEND_DOCKERFILE" 'COPY +data-agent-frontend/dist/ +/usr/share/nginx/html' 'frontend Dockerfile'

assert_contains "$COMPOSE_FILE" 'Dockerfile-backend' 'compose backend build'
assert_contains "$COMPOSE_FILE" 'Dockerfile-frontend' 'compose frontend build'
assert_contains "$COMPOSE_FILE" 'image: +saa-data-agent-backend:1\.0\.0-SNAPSHOT' 'compose backend image'
assert_contains "$COMPOSE_FILE" 'image: +saa-data-agent-frontend:1\.0\.0-SNAPSHOT' 'compose frontend image'
assert_contains "$DOCKERIGNORE" '^\*\*$' 'root dockerignore'
assert_contains "$DOCKERIGNORE" '^!data-agent-management/target/.*\.jar' 'root dockerignore backend artifact'
assert_contains "$DOCKERIGNORE" '^!data-agent-frontend/dist/\*\*' 'root dockerignore frontend artifact'
assert_contains "$LOCAL_PACKAGE_SCRIPT" '^FORCE_LOCAL_PACKAGE="\$\{FORCE_LOCAL_PACKAGE:-1\}"' 'local package script default packaging mode'

if [[ ! -x "$LOCAL_PACKAGE_SCRIPT" ]]; then
  fail 'local package compose script should exist at docker-file/scripts/local-package-compose.sh and be executable'
fi

if [[ -e "$ROOT_DIR/docker-file/local-package-compose.sh" || -e "$ROOT_DIR/docker-file/verify-local-package-images.sh" ]]; then
  fail 'Docker helper scripts should live under docker-file/scripts'
fi

if [[ -e "$ROOT_DIR/docker-file/Dockerfile-backend.dockerignore" || -e "$ROOT_DIR/docker-file/Dockerfile-frontend.dockerignore" ]]; then
  fail 'Dockerfile-specific dockerignore files should be merged into root .dockerignore'
fi

printf 'Local package image verification passed.\n'
