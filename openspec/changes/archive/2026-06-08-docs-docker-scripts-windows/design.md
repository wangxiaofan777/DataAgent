## Context

`docker-file/scripts/` ships four helper scripts: bash (`.sh`) and PowerShell (`.ps1`) pairs for local packaging + Compose startup and for Dockerfile/compose verification. User documentation (`docs/DOCKER_COMPOSE*.md`, `docs/QUICK_START*.md`, `docs/ADVANCED_FEATURES*.md`) references only the bash paths and `VAR=value ./script.sh` syntax.

The user chose **Documentation Option B**: document platform mapping once at the top of the canonical doc, add PowerShell env-var guidance and a small set of representative examples, and avoid duplicating every bash code block across the repo.

## Goals / Non-Goals

**Goals:**

- Make Windows (native PowerShell) users able to follow existing docs without guessing script paths or env syntax.
- Keep `docs/DOCKER_COMPOSE.md` / `-en.md` as the single source of truth for script behavior and profiles.
- Maintain zh/en parity for all touched files.
- Preserve existing bash examples unchanged below the new platform sections.

**Non-Goals:**

- Per-example dual-platform blocks in every section (Option A).
- A separate `docker-file/scripts/README.md` (Option C).
- Changing script implementation, bash verify script, Dockerfiles, or compose YAML.
- Documenting WSL/Git Bash in depth beyond a one-line note that `.sh` applies there.

## Decisions

### 1. Canonical doc structure (Option B)

**Decision:** Extend `docs/DOCKER_COMPOSE.md` and `docs/DOCKER_COMPOSE-en.md` with:

1. **「平台与脚本」/ "Platform and scripts"** — table mapping OS/shell → script paths (compose + verify).
2. **Script location line** — list both `.sh` and `.ps1` paths.
3. **Environment variables** — add a second column or subsection for PowerShell `$env:NAME = 'value'` with note that vars are session-scoped.
4. **PowerShell examples block** — one fenced block covering: default start, `SKIP_COMPOSE`, `FORCE_IMAGE_BUILD`, `SKIP_LOCAL_PACKAGE`, `FORCE_LOCAL_PACKAGE=0`, observability profile, compose passthrough (`ps`, `logs`, `down`), and verify script.
5. **Windows notes** — execution policy (`RemoteSigned` or `-ExecutionPolicy Bypass -File`), path separators (`\` vs `/` both work in PowerShell for this repo).

**Rationale:** Minimizes churn in 15+ bash snippets while giving Windows users copy-pasteable commands for common flows.

**Alternatives considered:** Option A (every block duplicated) — rejected as high maintenance; Option C (scripts README) — deferred.

### 2. Quick Start touch pattern

**Decision:** In `docs/QUICK_START.md` / `-en.md` §5 Docker Compose:

- Add PowerShell one-liner next to the bash one-liner for the default start.
- Add one sentence pointing to Docker Compose doc for full PowerShell env/profile examples.
- Extend §5.2 troubleshooting bullets with PowerShell equivalents for the four env-var tips (or "see DOCKER_COMPOSE" if already covered upstream).

**Rationale:** Quick Start is an entry point; deep detail stays in DOCKER_COMPOSE.

### 3. Advanced Features touch pattern

**Decision:** In observability Docker Compose snippets (2 places per locale), add a compact PowerShell block **or** a single line: "Windows PowerShell: see [Docker Compose …](DOCKER_COMPOSE.md#平台与脚本)."

Prefer **link-only** if the DOCKER_COMPOSE observability PowerShell example is complete enough.

**Rationale:** Avoids a third copy of profile env vars; Advanced Features already links to DOCKER_COMPOSE for "more profiles."

### 4. Bilingual parity

**Decision:** Apply identical structural changes to zh and en pairs; translate section titles and prose, keep script paths and env var names identical.

### 5. Manual startup from repo root (no helper scripts)

**Decision:** Add **「无脚本启动（仓库根目录）」/ "Manual startup from repo root"** to `DOCKER_COMPOSE.md` / `-en.md` with a fixed three-step sequence run from `DataAgent/`:

1. **Backend jar** — `mvnw` / `mvnw.cmd` package (`data-agent-management`, skip tests, optional `-s docker-file/config/aliyun-settings.xml`).
2. **Frontend dist** — `npm ci` (or `npm install`) + `npm run build` in `data-agent-frontend/`.
3. **Compose** — `docker compose -f docker-file/docker-compose.yml up -d --build` from repo root.

Include bash and PowerShell blocks. State explicitly:

- Helper scripts automate the same three steps; they are recommended but optional.
- **Do not** run step 3 alone — Dockerfiles only `COPY` existing `target/*.jar` and `dist/` (matches screenshot error: `failed to compute cache key ... not found` on frontend `COPY`).
- Reuse existing artifact paths from scripts: `data-agent-management/target/spring-ai-alibaba-data-agent-management-1.0.0-SNAPSHOT.jar`, `data-agent-frontend/dist/index.html`.

**Rationale:** Users who avoid shell scripts (policy, IDE terminals, CI snippets) still need a documented path; no Dockerfile multi-stage revert required.

**Alternatives considered:** Multi-stage Dockerfiles that build inside the image — rejected (conflicts with current runtime-only image design and verify scripts).

### 6. Verification checklist (for implementer)

After edits, confirm:

- Every new anchor/heading has matching en/zh section.
- PowerShell examples use `.\docker-file\scripts\*.ps1` from repo root.
- No broken relative links between QUICK_START ↔ DOCKER_COMPOSE.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| Windows users on profile-heavy flows only see bash in "常用启动方式" | Observability PowerShell example in DOCKER_COMPOSE + platform table explains env translation |
| Execution policy blocks `.ps1` | Document Bypass one-liner in Windows notes |
| Docs drift if scripts renamed | Verify script already asserts both `.sh` and `.ps1` paths |
| zh/en sections get out of sync | Single PR editing all six files; tasks checklist per file |
| User skips manual steps 1–2 and hits COPY not found | FAQ bullet + manual section call out the error and required artifact paths |

## Migration Plan

Documentation-only change: merge updated markdown files. No deploy or rollback beyond git revert.

## Open Questions

- None blocking. Optional follow-up: extend `verify-local-package-images.sh` to assert `.ps1` exists (out of scope for this change).
