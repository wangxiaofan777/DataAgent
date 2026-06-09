## Why

The `default-observability-compose` change made Langfuse and AgentScope Studio the default Docker Compose startup path, but the default `docker compose up` stack still fails: the backend crashes when Studio integration initializes (missing `socket.io-client` on the classpath), and Langfuse v3 web/worker exit because compose env vars lag behind upstream (missing `LANGFUSE_S3_*` and `CLICKHOUSE_CLUSTER_ENABLED=false`). Operators cannot use the documented one-command startup until these gaps are closed.

## What Changes

- Add `io.socket:socket.io-client` (or equivalent) to the management backend so AgentScope Studio WebSocket integration can load when `AGENTSCOPE_STUDIO_ENABLED=true`.
- Harden Studio initialization so a Studio connectivity failure does not abort Spring Boot startup when `fail-fast` is false (Reactor fatal errors during `.block()` must be contained).
- Align `docker-file/docker-compose.yml` Langfuse services with upstream Langfuse v3 compose: `CLICKHOUSE_CLUSTER_ENABLED=false`, `LANGFUSE_S3_EVENT_UPLOAD_*`, `LANGFUSE_S3_MEDIA_UPLOAD_*`, and related MinIO defaults.
- Document troubleshooting for the two observed failure modes (backend `NoClassDefFoundError: io/socket/client/IO$Options`, Langfuse ZodError / ClickHouse Zookeeper migration errors) in zh/en Docker Compose docs.
- Add verification steps: default observability stack reaches running backend, frontend API proxy, Langfuse web on `:3100`, and Studio on `:5173`.

## Capabilities

### New Capabilities

- `observability-compose-startup`: Langfuse v3 compose configuration and default observability stack startup health requirements.

### Modified Capabilities

- `backend-runtime-config`: Studio-enabled Compose startup must not crash the application; runtime must include Studio WebSocket client dependencies.
- `docker-compose-docs`: Troubleshooting and verification for default observability stack startup failures (zh/en).

## Impact

- **Maven**: `data-agent-management/pom.xml` (new dependency, possibly version alignment with `agentscope` 2.0.0-RC1)
- **Backend**: `AgentScopeStudioManagerClientProvider` or Studio init path if graceful-degradation code change is required
- **Compose**: `docker-file/docker-compose.yml` Langfuse `langfuse-env` anchor
- **Docs**: `docs/DOCKER_COMPOSE.md`, `docs/DOCKER_COMPOSE-en.md` (and Quick Start cross-links if needed)
- **Out of scope**: Changing Langfuse/Studio image versions, OTLP protocol, frontend Observability Center UI, production hardening
