## Context

Observability services (Langfuse stack + AgentScope Studio) live under Docker Compose profile `observability`. Backend OTel→Langfuse export requires `LANGFUSE_ENABLED=true` plus host/keys; Studio requires `AGENTSCOPE_STUDIO_ENABLED=true`. Today both default to `false` in compose while `AGENTSCOPE_OBSERVABILITY_ENABLED` and `use-langfuse-tracer` already default to `true`.

User decision: **Docker Compose out-of-the-box** with **Langfuse and Studio both enabled** for side-by-side comparison.

## Goals / Non-Goals

**Goals:**

- Default `local-package-compose` startup activates `observability` profile and enables Langfuse + Studio env flags.
- Compose backend env defaults: `LANGFUSE_ENABLED=true`, `AGENTSCOPE_STUDIO_ENABLED=true`.
- Document new default URLs (Langfuse `:3100`, Studio `:5173`) and lightweight opt-out.
- Update zh/en docs consistently.

**Non-Goals:**

- Removing `observability` profile from compose (keeps opt-out via empty `COMPOSE_PROFILES`).
- Changing `application.yml` defaults for bare-metal IDE runs (compose env is source of truth for containers).
- Auto-starting Langfuse/Studio for non-Docker local backend dev.

## Decisions

### 1. Script-level default profile

**Decision:** In `local-package-compose.sh` and `.ps1`, if `COMPOSE_PROFILES` is unset, set it to `observability` before `docker compose`.

**Rationale:** Activates profiled services without removing profile mechanism; MQ profiles can still be appended (`observability,mq-kafka`).

**Opt-out:** `COMPOSE_PROFILES=` (empty) before running script.

### 2. Compose backend env defaults

**Decision:** Change docker-compose.yml:

- `LANGFUSE_ENABLED=${LANGFUSE_ENABLED:-true}`
- `AGENTSCOPE_STUDIO_ENABLED=${AGENTSCOPE_STUDIO_ENABLED:-true}`

Keys/host already have compose defaults.

### 3. Keep observability profile on services

**Decision:** Do not remove `profiles: [observability]` from Langfuse/Studio services.

**Rationale:** Lightweight users can skip profile; script default handles the common path.

### 4. Documentation

**Decision:** Update default service tables, profile docs (observability now default via script), opt-out section, ADVANCED_FEATURES "普通启动" wording, manual no-script flow includes `COMPOSE_PROFILES=observability`.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| Heavier first startup | Document opt-out; note RAM/image pull in proposal |
| Studio build from GitHub slow | Already existed; now default path hits it |
| User runs raw `docker compose up` without profile | Manual startup doc includes `COMPOSE_PROFILES=observability` |

## Migration Plan

1. Merge config/script/doc changes.
2. Users on old habit: run with `COMPOSE_PROFILES=` for previous lightweight default.
3. `docker compose down` then script restart pulls observability stack.

## Open Questions

- None.
