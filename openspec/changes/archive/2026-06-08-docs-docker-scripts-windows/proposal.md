## Why

PowerShell scripts (`local-package-compose.ps1`, `verify-local-package-images.ps1`) were added under `docker-file/scripts/` for Windows users, but all user-facing documentation still shows only bash commands. Windows developers cannot discover the correct entry point, environment-variable syntax, or verification script without reading source code.

Additionally, running `docker compose -f docker-file/docker-compose.yml up --build` directly from the repo root fails when local artifacts are missing (`data-agent-frontend/dist/`, backend jar). The docs only mention this in one FAQ bullet and do not document how to start from root **without** the helper scripts using explicit manual commands.

## What Changes

- Add a **platform and script mapping** section to the primary Docker Compose documentation (Chinese and English), covering bash vs PowerShell script paths and verify scripts.
- Document **PowerShell environment-variable syntax** (`$env:NAME = 'value'`) alongside existing bash examples in the script-parameters section.
- Add **representative PowerShell examples** for common flows (default start, skip compose, force rebuild, observability profile) without duplicating every bash block in the repo.
- Update **Quick Start** Docker Compose sections (zh/en) with a one-line PowerShell entry and a link to the canonical doc.
- Optionally add a short cross-reference in **Advanced Features** observability sections (zh/en) or link to Docker Compose docs instead of duplicating full command blocks.
- Note Windows-specific caveats: execution policy, session-scoped env vars, and Git Bash/WSL continuing to use `.sh`.
- Add a **manual startup from repo root (no helper scripts)** section: step-by-step Maven + npm + `docker compose` commands from `DataAgent/` root, in bash and PowerShell, explaining that Dockerfiles copy pre-built artifacts and direct `up --build` alone is insufficient.
- Expand **FAQ / troubleshooting** to link the `COPY ... not found` build error to the manual startup section.

No application code, Dockerfiles, or script behavior changes are in scope. Docker images remain runtime-only (local jar + `dist/` required before build).

## Capabilities

### New Capabilities

- `docker-compose-docs`: User-facing documentation for local Docker Compose startup, including cross-platform script entry points (bash and PowerShell), manual root-directory startup without helper scripts, environment variables, profiles, troubleshooting, and verification.

### Modified Capabilities

- _(none — no existing OpenSpec capability specs in this repository)_

## Impact

- **Docs (primary)**: `docs/DOCKER_COMPOSE.md`, `docs/DOCKER_COMPOSE-en.md`
- **Docs (secondary)**: `docs/QUICK_START.md`, `docs/QUICK_START-en.md`
- **Docs (optional light touch)**: `docs/ADVANCED_FEATURES.md`, `docs/ADVANCED_FEATURES-en.md`
- **Out of scope**: `README.md`, inline comments in Dockerfiles/compose, bash verify script changes, new `docker-file/scripts/README.md` (Option C deferred)
