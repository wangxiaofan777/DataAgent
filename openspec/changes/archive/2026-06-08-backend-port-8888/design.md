## Context

DataAgent management backend (`data-agent-management`) binds `server.port: 8065` in `application.yml` and `application-h2.yml`. Local frontend dev (`vite.config.js`) proxies `/api`, `/nl2sql`, and `/uploads` to `http://localhost:8065`. Docker Compose publishes backend as `8065:8065`; nginx routes API traffic to `backend:8065`; Dockerfile healthcheck probes port `8065`.

User requirement: move backend to **8888**, keep frontend dev on **3000**.

## Goals / Non-Goals

**Goals:**

- Single consistent backend port `8888` across Spring config, Vite proxy, Docker, and docs.
- Frontend dev UX unchanged at `http://localhost:3000` (proxy-only update).
- Grep-verifiable: no stale `8065` references in scoped files except historical archive/changelog if any.

**Non-Goals:**

- Changing frontend container/dev port `3000`.
- Changing API routes, auth, or OpenAPI paths.
- Introducing environment-variable indirection for port unless already present (keep simple literal port change).
- Updating unrelated `3000` mentions (Studio, Langfuse, chart timeout values).

## Decisions

### 1. Port value: 8888 everywhere

**Decision:** Replace `8065` with `8888` in all backend listen and proxy targets.

**Rationale:** User-selected port; avoids partial migration.

**Alternatives:** `server.port` from env only — rejected for this small change; adds config surface without request.

### 2. Docker host mapping

**Decision:** Change compose to `"8888:8888"` (container listens on 8888 after Spring config change).

**Rationale:** Host and container ports stay aligned with current pattern.

### 3. Documentation sweep

**Decision:** Update only lines that document **management backend** URL/port (`localhost:8065`, compose backend table, MCP/SSE examples). Skip unrelated `3000` and `300000` ms timeouts.

**Files:** `docs/DOCKER_COMPOSE*.md`, `docs/QUICK_START*.md`, `docs/ADVANCED_FEATURES*.md` (backend-specific lines only).

### 4. Verification

**Decision:** After implementation, `rg 8065` on scoped paths should return zero matches (or only excluded paths documented in tasks).

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| External scripts/bookmarks use 8065 | Document **BREAKING** in proposal; update all in-repo docs |
| Missed reference in README/DEVELOPER_GUIDE | Task includes repo-wide grep for `8065` |
| Running containers still on old port | Tasks note `docker compose down` and rebuild after merge |

## Migration Plan

1. Update Spring `server.port` → restart backend on 8888.
2. Update Vite proxy → restart `npm run dev`.
3. Rebuild/restart Docker stack if using Compose.
4. Rollback: revert port literals to `8065`.

## Open Questions

- None. Port `8888` confirmed; frontend stays `3000`.
