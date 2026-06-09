## Context

`default-observability-compose` enabled profile `observability` and set `AGENTSCOPE_STUDIO_ENABLED=true` / `LANGFUSE_ENABLED=true` by default. Runtime verification shows two independent failure modes:

1. **Backend**: `AgentScopeStudioManagerClientProvider` calls `StudioManager.init()...block()`. `StudioWebSocketClient` loads `io.socket.client.IO$Options`, which is not packaged in the fat jar. Reactor treats `NoClassDefFoundError` as fatal during `.block()`, aborting Spring context even when `fail-fast=false`.

2. **Langfuse**: Compose still uses Langfuse v2-style `S3_*` env names. Langfuse v3 worker validates `LANGFUSE_S3_EVENT_UPLOAD_BUCKET` (ZodError if undefined). Web runs ClickHouse migrations with `ON CLUSTER default` / `ReplicatedMergeTree` unless `CLICKHOUSE_CLUSTER_ENABLED=false`.

Upstream reference: [langfuse/docker-compose.yml](https://github.com/langfuse/langfuse/blob/main/docker-compose.yml).

## Goals / Non-Goals

**Goals:**

- Default `docker compose -f docker-file/docker-compose.yml up` (with `docker-file/.env` observability profile) starts backend, frontend, Langfuse web, and AgentScope Studio without crash loops.
- Backend with `AGENTSCOPE_STUDIO_ENABLED=true` includes Studio WebSocket client classes on the classpath.
- Langfuse compose env matches v3 single-node ClickHouse + MinIO layout.
- Document observed errors and fixes in zh/en Docker Compose guides.

**Non-Goals:**

- Upgrading Langfuse or AgentScope image tags.
- Changing OTLP export protocol or Observability Center UI.
- Making Studio/Langfuse mandatory for non-Compose local IDE runs.
- Adding Zookeeper or multi-node ClickHouse.

## Decisions

### 1. Explicit `socket.io-client` dependency

**Decision:** Add `io.socket:socket.io-client` to `data-agent-management/pom.xml` as a compile/runtime dependency (version aligned with what `agentscope` 2.0.0-RC1 expects, or latest stable 2.x if not pinned transitively).

**Rationale:** Studio integration is opt-in via env but enabled by default in Compose; missing optional transitive deps must not break default startup.

**Alternative considered:** Disable Studio by default again — rejected; reverses `default-observability-compose` intent.

### 2. Contain Studio init failures when `fail-fast=false`

**Decision:** If dependency alone does not prevent fatal Reactor errors, wrap Studio `.block()` in error handling that catches `Throwable` (including `Error` subclasses) and logs a warning without rethrowing when `fail-fast=false`.

**Rationale:** `catch (Exception)` does not cover `NoClassDefFoundError` surfaced as fatal through Reactor.

**Alternative:** Set `AGENTSCOPE_STUDIO_FAIL_FAST=false` only — insufficient per observed logs.

### 3. Langfuse env: mirror upstream v3 anchor

**Decision:** Replace legacy `S3_BUCKET_NAME`, `S3_ENDPOINT`, etc. in `&langfuse-env` with upstream names:

- `CLICKHOUSE_CLUSTER_ENABLED: false` (or `${CLICKHOUSE_CLUSTER_ENABLED:-false}`)
- `LANGFUSE_S3_EVENT_UPLOAD_*` (bucket `langfuse`, endpoint `http://langfuse-minio:9000`, keys `minio`/`miniosecret`, `FORCE_PATH_STYLE: true`, prefix `events/`)
- `LANGFUSE_S3_MEDIA_UPLOAD_*` (endpoint `http://localhost:19090` for host presign loopback per upstream dev note, or compose-appropriate host port)
- Keep existing Postgres/Redis/ClickHouse service names and init project keys.

**Rationale:** Minimizes drift from maintained upstream compose; fixes both ZodError and ClickHouse cluster migration errors.

**Alternative:** Pin older Langfuse v2 images — rejected; compose already uses `langfuse:3`.

### 4. Verification via compose smoke check

**Decision:** Tasks include: `docker compose up` with default `.env`, wait for `langfuse-web` and `backend` running, curl frontend `/api/` (non-502), Langfuse `:3100`, Studio `:5173`.

**Rationale:** Reproduces user path (option 1 from exploration).

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| `socket.io-client` version mismatch with agentscope | Pin version from agentscope BOM or dependency tree; add smoke test with Studio enabled |
| Langfuse upstream env renames again | Comment in compose pointing to upstream file; delta spec locks required vars |
| Stale jar still on 8065 | Tasks require `mvn package` before image build; healthcheck on 8888 |
| Studio init still flaky at runtime | `fail-fast=false` + docs: observability links may lag until Studio ready |

## Migration Plan

1. Merge pom + compose + optional provider hardening.
2. Rebuild backend jar and images (`local-package-compose` or manual mvn + compose build).
3. Users with failed Langfuse volumes: `docker compose down` then `up` (no schema migration needed if volumes empty).
4. Rollback: revert compose env to previous file; set `COMPOSE_PROFILES=` for lightweight stack.

## Open Questions

- None blocking; `LANGFUSE_S3_MEDIA_UPLOAD_ENDPOINT` host value should match published MinIO port (`19090`) in this compose file.
