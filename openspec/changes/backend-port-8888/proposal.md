## Why

The management backend currently listens on port `8065`. The team wants to standardize on port `8888` for local development, Docker Compose, and direct API access. Frontend dev server stays on `3000` but must proxy to the new backend port, and user-facing docs that reference `8065` must stay accurate.

## What Changes

- Change Spring Boot `server.port` from `8065` to `8888` in backend application configuration.
- Update Vite dev proxy targets in `data-agent-frontend/vite.config.js` from `8065` to `8888` (frontend port `3000` unchanged).
- Update Docker runtime wiring: `docker-compose.yml` host mapping, `nginx.conf` upstream, `Dockerfile-backend` `EXPOSE` and healthcheck.
- Update documentation that cites backend URL `http://localhost:8065` (Quick Start, Docker Compose, Advanced Features, zh/en pairs).
- **BREAKING** for anyone bookmarking or scripting against `localhost:8065`; Docker host port mapping changes from `8065:8065` to `8888:8888`.

No REST API path or response contract changes.

## Capabilities

### New Capabilities

- `backend-runtime-config`: Default management backend listen port and related local/Docker exposure settings.

### Modified Capabilities

- `docker-compose-docs`: Documented default backend service URL SHALL reflect port `8888`.

## Impact

- **Backend config**: `application.yml`, `application-h2.yml`
- **Frontend dev**: `data-agent-frontend/vite.config.js`
- **Docker**: `docker-file/docker-compose.yml`, `docker-file/config/nginx.conf`, `docker-file/Dockerfile-backend`
- **Docs**: `docs/DOCKER_COMPOSE.md`, `docs/DOCKER_COMPOSE-en.md`, `docs/QUICK_START.md`, `docs/QUICK_START-en.md`, `docs/ADVANCED_FEATURES.md`, `docs/ADVANCED_FEATURES-en.md`
- **Out of scope**: Frontend production port `3000`, AgentScope/Langfuse internal ports, API route paths, MCP/SSE path semantics (only host port in examples changes)
