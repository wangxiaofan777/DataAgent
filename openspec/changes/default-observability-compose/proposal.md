## Why

DataAgent already integrates AgentScope tracing, OpenTelemetry, Langfuse OTLP export, and AgentScope Studio, but Docker Compose starts only the core stack by default. Operators must remember `COMPOSE_PROFILES=observability` and flip `LANGFUSE_ENABLED` / `AGENTSCOPE_STUDIO_ENABLED` before they can compare traces in Langfuse and Studio or use Observability Center links. Enabling observability by default for Compose improves out-of-the-box troubleshooting without changing REST API contracts.

## What Changes

- Make the Docker Compose **default startup** include the full `observability` profile: Langfuse stack (web, worker, ClickHouse, MinIO, Redis, Postgres) **and** AgentScope Studio.
- Set compose/backend defaults to **`LANGFUSE_ENABLED=true`** and **`AGENTSCOPE_STUDIO_ENABLED=true`** so OpenTelemetry export to Langfuse and Studio integration are active when the stack is up.
- Keep local in-process trace (`SessionTraceStore` / chat `Trace` button) unchanged; this change wires external observability on by default for Compose.
- Update `local-package-compose` scripts and documentation so the recommended one-command startup matches the new default; document how to opt out to a lightweight stack (disable profile or set env flags to false).
- **BREAKING** for Compose users who expect a minimal default: first `up` pulls more images, uses more RAM/disk, and exposes ports `3100` (Langfuse) and `5173` (Studio). Provide a documented lightweight escape hatch.

Primary target: **Docker Compose out-of-the-box**. IDE-only backend startup is secondary (may inherit env defaults but is not required to auto-start Langfuse/Studio containers).

## Capabilities

### New Capabilities

- `observability-compose-default`: Default Docker Compose observability stack (Langfuse + Studio + OTel export enabled) and opt-out behavior.

### Modified Capabilities

- `docker-compose-docs`: Default service table, startup commands, and troubleshooting SHALL reflect observability enabled by default for Compose.
- `backend-runtime-config`: Compose-oriented Langfuse/Studio enablement defaults SHALL align with observability-on-by-default behavior.

## Impact

- **Compose**: `docker-file/docker-compose.yml` (profile defaults or service placement, backend env defaults)
- **Scripts**: `docker-file/scripts/local-package-compose.sh`, `local-package-compose.ps1` (default `COMPOSE_PROFILES` / env if not set)
- **Backend config**: `application.yml` defaults only where safe for Compose; compose env remains source of truth for container runs
- **Docs**: `docs/DOCKER_COMPOSE*.md`, `docs/QUICK_START*.md`, `docs/ADVANCED_FEATURES*.md` (zh/en)
- **Out of scope**: Changing OTLP protocol, Langfuse image versions, Studio build source, frontend Observability Center UI structure, production deployment hardening
