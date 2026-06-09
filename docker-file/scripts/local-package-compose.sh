#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
COMPOSE_FILE="$ROOT_DIR/docker-file/docker-compose.yml"
BACKEND_JAR="$ROOT_DIR/data-agent-management/target/spring-ai-alibaba-data-agent-management-1.0.0-SNAPSHOT.jar"
FRONTEND_DIR="$ROOT_DIR/data-agent-frontend"
FRONTEND_DIST_INDEX="$FRONTEND_DIR/dist/index.html"
MAVEN_SETTINGS="${MAVEN_SETTINGS:-$ROOT_DIR/docker-file/config/aliyun-settings.xml}"
FORCE_LOCAL_PACKAGE="${FORCE_LOCAL_PACKAGE:-1}"
FORCE_IMAGE_BUILD="${FORCE_IMAGE_BUILD:-0}"
SKIP_LOCAL_PACKAGE="${SKIP_LOCAL_PACKAGE:-0}"
SKIP_COMPOSE="${SKIP_COMPOSE:-0}"
if [[ -z "${COMPOSE_PROFILES+x}" ]]; then
  COMPOSE_PROFILES="observability"
fi
export COMPOSE_PROFILES
BACKEND_IMAGE="saa-data-agent-backend:1.0.0-SNAPSHOT"
FRONTEND_IMAGE="saa-data-agent-frontend:1.0.0-SNAPSHOT"
IMAGE_BUILD_REQUIRED=0

log() {
  printf '[local-package-compose] %s\n' "$1"
}

fail() {
  printf '[local-package-compose] ERROR: %s\n' "$1" >&2
  exit 1
}

has_newer_input() {
  local artifact="$1"
  shift
  local inputs=()

  if [[ "$FORCE_LOCAL_PACKAGE" == "1" || ! -e "$artifact" ]]; then
    return 0
  fi

  for input in "$@"; do
    if [[ -e "$input" ]]; then
      inputs+=("$input")
    fi
  done

  if [[ "${#inputs[@]}" -eq 0 ]]; then
    return 1
  fi

  find "${inputs[@]}" -newer "$artifact" -print -quit | grep -q .
}

ensure_command() {
  local command_name="$1"
  command -v "$command_name" >/dev/null 2>&1 || fail "Missing required command: $command_name"
}

package_backend() {
  if ! has_newer_input \
    "$BACKEND_JAR" \
    "$ROOT_DIR/pom.xml" \
    "$ROOT_DIR/.mvn" \
    "$ROOT_DIR/mvnw" \
    "$ROOT_DIR/data-agent-management/pom.xml" \
    "$ROOT_DIR/data-agent-management/src"; then
    log "Backend jar is up to date; skipping Maven package."
    return
  fi

  [[ -x "$ROOT_DIR/mvnw" ]] || fail "mvnw is not executable"

  local mvn_cmd=("$ROOT_DIR/mvnw" -pl data-agent-management -am package -DskipTests -Djacoco.skip=true -Dspotless.skip=true)
  if [[ -f "$MAVEN_SETTINGS" ]]; then
    mvn_cmd+=(-s "$MAVEN_SETTINGS")
  fi

  log "Packaging backend jar locally."
  (cd "$ROOT_DIR" && "${mvn_cmd[@]}")
  [[ -f "$BACKEND_JAR" ]] || fail "Backend jar was not produced: $BACKEND_JAR"
  IMAGE_BUILD_REQUIRED=1
}

install_frontend_dependencies_if_needed() {
  ensure_command npm

  if [[ -f "$FRONTEND_DIR/package-lock.json" ]]; then
    if [[ ! -d "$FRONTEND_DIR/node_modules" || "$FRONTEND_DIR/package-lock.json" -nt "$FRONTEND_DIR/node_modules/.package-lock.json" ]]; then
      log "Installing frontend dependencies with npm ci."
      (cd "$FRONTEND_DIR" && npm ci)
    fi
    return
  fi

  if [[ ! -d "$FRONTEND_DIR/node_modules" ]]; then
    log "Installing frontend dependencies with npm install."
    (cd "$FRONTEND_DIR" && npm install)
  fi
}

package_frontend() {
  if ! has_newer_input \
    "$FRONTEND_DIST_INDEX" \
    "$FRONTEND_DIR/package.json" \
    "$FRONTEND_DIR/package-lock.json" \
    "$FRONTEND_DIR/index.html" \
    "$FRONTEND_DIR/vite.config.js" \
    "$FRONTEND_DIR/src"; then
    log "Frontend dist is up to date; skipping npm build."
    return
  fi

  install_frontend_dependencies_if_needed

  log "Packaging frontend dist locally."
  (cd "$FRONTEND_DIR" && npm run build)
  [[ -f "$FRONTEND_DIST_INDEX" ]] || fail "Frontend dist was not produced: $FRONTEND_DIST_INDEX"
  IMAGE_BUILD_REQUIRED=1
}

run_compose() {
  if [[ "$SKIP_COMPOSE" == "1" ]]; then
    log "SKIP_COMPOSE=1; local artifacts are ready."
    return
  fi

  ensure_command docker

  if [[ "$#" -eq 0 ]]; then
    if [[ "$FORCE_IMAGE_BUILD" == "1" || "$IMAGE_BUILD_REQUIRED" == "1" ]] || ! docker image inspect "$BACKEND_IMAGE" "$FRONTEND_IMAGE" >/dev/null 2>&1; then
      set -- up -d --build
    else
      set -- up -d
    fi
  fi

  log "Running: docker compose -f docker-file/docker-compose.yml $*"
  (cd "$ROOT_DIR" && docker compose -f "$COMPOSE_FILE" "$@")
}

if [[ "$SKIP_LOCAL_PACKAGE" != "1" ]]; then
  package_backend
  package_frontend
else
  log "SKIP_LOCAL_PACKAGE=1; using existing local artifacts."
fi

run_compose "$@"
