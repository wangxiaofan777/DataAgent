# Docker Compose Local Startup Guide

This document explains how to start the DataAgent Docker Compose stack from local build artifacts and how to use the profiles defined in `docker-compose.yml`.

## Platform and Scripts

| Platform / Shell | Startup script | Verify script |
|------------------|----------------|---------------|
| Linux / macOS / Git Bash | `docker-file/scripts/local-package-compose.sh` | `docker-file/scripts/verify-local-package-images.sh` |
| Windows PowerShell | `docker-file\scripts\local-package-compose.ps1` | `docker-file\scripts\verify-local-package-images.ps1` |

Git Bash and WSL users can keep using the `.sh` scripts. For PowerShell, set environment variables as `$env:NAME = 'value'` (current session only) instead of the bash inline prefix form.

## Recommended Entry Point

Run this from the repository root:

```bash
./docker-file/scripts/local-package-compose.sh
```

Windows PowerShell:

```powershell
.\docker-file\scripts\local-package-compose.ps1
```

The script does four things:

1. Rebuilds the backend jar locally by default.
2. Rebuilds the frontend `dist/` locally by default.
3. Enables the `observability` profile by default (Langfuse + AgentScope Studio) with OTel export and Studio integration on.
4. Starts Docker Compose and runs `up -d --build` after local artifacts are updated.

Default URLs:

| Service | URL | Description |
|---------|-----|-------------|
| Frontend | http://localhost:3000 | DataAgent Web UI |
| Backend | http://localhost:8888 | Management API service |
| AgentScope Studio | http://localhost:5173 | AgentScope debugging UI (enabled by default) |
| Langfuse | http://localhost:3100 | LLM trace analysis (enabled by default; see account below) |
| Management MySQL | container `mysql:3306` | Default backend database |
| Sample MySQL | container `mysql-data:3306` | Sample data source |
| Sample PostgreSQL | container `postgres-data:5432` | Sample data source |

Default Langfuse account: `admin@dataagent.local` / `dataagent-local`.

## Manual Startup from Repository Root (No Helper Scripts)

The helper scripts automate the three steps below. To start without them, run these from the repository root:

**bash / Git Bash:**

```bash
# 1. Package backend jar
./mvnw -pl data-agent-management -am package -DskipTests -Djacoco.skip=true -Dspotless.skip=true \
  -s docker-file/config/aliyun-settings.xml

# 2. Package frontend dist
cd data-agent-frontend && npm ci && npm run build && cd ..

# 3. Start Docker Compose (with observability; docker-file/.env sets the profile by default)
docker compose -f docker-file/docker-compose.yml up -d --build
```

If `docker-file/.env` is not used, set the profile explicitly:

```bash
COMPOSE_PROFILES=observability docker compose -f docker-file/docker-compose.yml up -d --build
```

**Windows PowerShell:**

```powershell
# 1. Package backend jar
.\mvnw.cmd -pl data-agent-management -am package -DskipTests -Djacoco.skip=true -Dspotless.skip=true `
  -s docker-file/config/aliyun-settings.xml

# 2. Package frontend dist
Push-Location data-agent-frontend
npm ci
npm run build
Pop-Location

# 3. Start Docker Compose (with observability; docker-file/.env sets the profile by default)
docker compose -f docker-file/docker-compose.yml up -d --build
```

**Important:** Backend and frontend Dockerfiles only copy pre-built artifacts (`data-agent-management/target/*.jar`, `data-agent-frontend/dist/`). They do not run Maven or npm during image build. Running `docker compose ... up --build` alone (skipping steps 1–2) causes `failed to compute cache key` or `COPY ... not found` errors. Prefer the [Recommended Entry Point](#recommended-entry-point) helper scripts, which run these steps automatically.

## Script Options

Script paths:

- bash: `docker-file/scripts/local-package-compose.sh`
- PowerShell: `docker-file/scripts/local-package-compose.ps1`

Common environment variables:

| Variable | bash usage | PowerShell usage |
|----------|------------|------------------|
| `FORCE_LOCAL_PACKAGE=1` | Force backend jar and frontend `dist/` rebuilds; default | `$env:FORCE_LOCAL_PACKAGE = '1'` |
| `FORCE_LOCAL_PACKAGE=0` | Timestamp-based incremental packaging | `$env:FORCE_LOCAL_PACKAGE = '0'` |
| `FORCE_IMAGE_BUILD=1` | Force backend and frontend Docker image rebuilds | `$env:FORCE_IMAGE_BUILD = '1'` |
| `SKIP_LOCAL_PACKAGE=1` | Skip local packaging; reuse existing jar / `dist/` | `$env:SKIP_LOCAL_PACKAGE = '1'` |
| `SKIP_COMPOSE=1` | Package locally without starting Docker Compose | `$env:SKIP_COMPOSE = '1'` |
| `MAVEN_SETTINGS` | Override Maven settings; default `docker-file/config/aliyun-settings.xml` | `$env:MAVEN_SETTINGS = 'D:\path\settings.xml'` |
| `COMPOSE_PROFILES` | Enable one or more profiles; script defaults to `observability` when unset | `$env:COMPOSE_PROFILES = 'observability,mq-kafka'`; lightweight: `$env:COMPOSE_PROFILES = ''` |

Examples:

```bash
# Produce local artifacts only
SKIP_COMPOSE=1 ./docker-file/scripts/local-package-compose.sh

# Explicitly force local packaging and Docker image rebuilds
FORCE_LOCAL_PACKAGE=1 FORCE_IMAGE_BUILD=1 ./docker-file/scripts/local-package-compose.sh

# Use timestamp-based incremental packaging
FORCE_LOCAL_PACKAGE=0 ./docker-file/scripts/local-package-compose.sh

# Reuse existing local artifacts and restart containers
SKIP_LOCAL_PACKAGE=1 ./docker-file/scripts/local-package-compose.sh
```

Common PowerShell examples (from repository root; set env vars then run the script):

```powershell
# Default startup
.\docker-file\scripts\local-package-compose.ps1

# Produce local artifacts only
$env:SKIP_COMPOSE = '1'
.\docker-file\scripts\local-package-compose.ps1

# Force local packaging and image rebuilds
$env:FORCE_LOCAL_PACKAGE = '1'
$env:FORCE_IMAGE_BUILD = '1'
.\docker-file\scripts\local-package-compose.ps1

# Timestamp-based incremental packaging
$env:FORCE_LOCAL_PACKAGE = '0'
.\docker-file\scripts\local-package-compose.ps1

# Reuse local artifacts and restart containers
$env:SKIP_LOCAL_PACKAGE = '1'
.\docker-file\scripts\local-package-compose.ps1

# Lightweight startup (no observability)
$env:COMPOSE_PROFILES = ''
$env:LANGFUSE_ENABLED = 'false'
$env:AGENTSCOPE_STUDIO_ENABLED = 'false'
.\docker-file\scripts\local-package-compose.ps1

# Forward Docker Compose arguments
.\docker-file\scripts\local-package-compose.ps1 ps
.\docker-file\scripts\local-package-compose.ps1 logs -f backend
.\docker-file\scripts\local-package-compose.ps1 down

# Development verification
.\docker-file\scripts\verify-local-package-images.ps1
```

## Windows Notes

- **Execution policy:** If PowerShell blocks `.ps1` files, run `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`, or use `powershell -ExecutionPolicy Bypass -File .\docker-file\scripts\local-package-compose.ps1`.
- **Environment variables:** `$env:NAME = 'value'` applies to the current PowerShell session only. Set variables before running the script; do not mix with bash inline-prefix syntax.
- **Git Bash / WSL:** Continue using `local-package-compose.sh`; no need to switch to `.ps1`.

The script also forwards Docker Compose arguments:

```bash
./docker-file/scripts/local-package-compose.sh ps
./docker-file/scripts/local-package-compose.sh logs -f backend
./docker-file/scripts/local-package-compose.sh down
```

When no arguments are passed, the script decides whether to run `up -d` or `up -d --build`. When you pass `up`, `logs`, `down`, or other Compose arguments yourself, they are forwarded unchanged.

## Lightweight Startup (Disable Observability)

To skip Langfuse and Studio (save memory and startup time):

```bash
COMPOSE_PROFILES= LANGFUSE_ENABLED=false AGENTSCOPE_STUDIO_ENABLED=false \
  ./docker-file/scripts/local-package-compose.sh
```

PowerShell:

```powershell
$env:COMPOSE_PROFILES = ''
$env:LANGFUSE_ENABLED = 'false'
$env:AGENTSCOPE_STUDIO_ENABLED = 'false'
.\docker-file\scripts\local-package-compose.ps1
```

## Profiles

`docker-file/docker-compose.yml` uses profiles for optional components. The recommended startup script **enables `observability` by default** (Langfuse + Studio). Queue profiles are still appended manually.

| Profile | Components | Required environment variables | Purpose |
|---------|------------|--------------------------------|---------|
| none (lightweight) | `frontend`, `backend`, `mysql`, `mysql-data`, `postgres-data` | Set `COMPOSE_PROFILES=` and disable observability env | Minimal business stack |
| `observability` | `agentscope-studio`, `langfuse-*` | Defaults `AGENTSCOPE_STUDIO_ENABLED=true`, `LANGFUSE_ENABLED=true` | Studio + Langfuse (script default) |
| `mq-kafka` | `kafka` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka` | Use Kafka as the runtime stream queue |
| `mq-rabbitmq` | `rabbitmq` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rabbitmq` | Use RabbitMQ as the runtime stream queue |
| `mq-rocketmq` | `rocketmq-namesrv`, `rocketmq-broker` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rocketmq` | Use RocketMQ as the runtime stream queue |

## Common Commands

### Default Startup (with Observability)

```bash
./docker-file/scripts/local-package-compose.sh
```

### Use Kafka Queue

```bash
COMPOSE_PROFILES=observability,mq-kafka \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka \
./docker-file/scripts/local-package-compose.sh
```

Kafka external port: `localhost:19092`.

### Use RabbitMQ Queue

```bash
COMPOSE_PROFILES=observability,mq-rabbitmq \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rabbitmq \
./docker-file/scripts/local-package-compose.sh
```

RabbitMQ endpoints:

| Service | URL | Default account |
|---------|-----|-----------------|
| AMQP | `localhost:5672` | `guest` / `guest` |
| Management UI | http://localhost:15672 | `guest` / `guest` |

### Use RocketMQ Queue

```bash
COMPOSE_PROFILES=observability,mq-rocketmq \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rocketmq \
./docker-file/scripts/local-package-compose.sh
```

RocketMQ NameServer external port: `localhost:19876`.

### Combine Observability and One Queue

```bash
COMPOSE_PROFILES=observability,mq-kafka \
AGENTSCOPE_STUDIO_ENABLED=true \
LANGFUSE_ENABLED=true \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka \
./docker-file/scripts/local-package-compose.sh
```

`COMPOSE_PROFILES` accepts comma-separated profile names. Pick only one MQ profile at a time so the backend queue type matches the started infrastructure.

## Inspect, Stop, and Clean Up

```bash
# Show container status
./docker-file/scripts/local-package-compose.sh ps

# Follow backend logs
./docker-file/scripts/local-package-compose.sh logs -f backend

# Stop and remove project containers and network
./docker-file/scripts/local-package-compose.sh down

# Stop containers and remove named volumes; this deletes database data
./docker-file/scripts/local-package-compose.sh down -v
```

## Development Verification

After changing Dockerfiles, `.dockerignore`, scripts, or `docker-compose.yml`, run:

```bash
./docker-file/scripts/verify-local-package-images.sh
```

Windows PowerShell:

```powershell
.\docker-file\scripts\verify-local-package-images.ps1
```

The script checks that:

- Backend and frontend Dockerfiles still copy only local artifacts.
- `.dockerignore` still allows only the jar and frontend `dist/`.
- `docker-compose.yml` still uses fixed image names.
- Docker helper scripts still live under `docker-file/scripts/`.

## Troubleshooting

- **Default observability stack checklist**: after startup, verify `http://localhost:3000` (frontend), API via the frontend proxy (not 502), `http://localhost:3100` (Langfuse), and `http://localhost:5173` (AgentScope Studio); `docker compose ps` should show `backend`, `langfuse-web`, and `agentscope-studio` as Up.
- **Backend `NoClassDefFoundError: io/socket/client/IO$Options`**: default Compose enables AgentScope Studio integration but the backend jar is missing the Socket.IO client or was not rebuilt. Run `mvn -pl data-agent-management -am package -DskipTests` and rebuild images; temporary workaround: [lightweight startup](#lightweight-startup-disable-observability).
- **Langfuse worker ZodError for `LANGFUSE_S3_EVENT_UPLOAD_BUCKET`, or web ClickHouse Zookeeper / `ON CLUSTER` errors**: Langfuse v3 requires `LANGFUSE_S3_*` and `CLICKHOUSE_CLUSTER_ENABLED=false`. Use the latest `docker-file/docker-compose.yml` and recreate Langfuse containers; temporary workaround: lightweight startup.
- `AI_DASHSCOPE_API_KEY` is not set: this is a Compose warning and does not block startup. Configure it before running model-dependent chat.
- Studio cannot be opened from Observability Center: confirm you did not use [lightweight startup](#lightweight-startup-disable-observability); wait for observability containers to become healthy.
- First startup is slow: Langfuse and AgentScope Studio images are pulled/built by default; use lightweight startup if you do not need them.
- Source code changed but the page still looks old: run `FORCE_IMAGE_BUILD=1 ./docker-file/scripts/local-package-compose.sh`; local frontend and backend packaging is forced by default.
- Docker build is fast but local packaging is slow: the slow part is local Maven or Vite packaging. First-time dependency downloads are expected; later runs reuse local caches.
- `docker compose ... up --build` fails with `failed to compute cache key` or `COPY ... not found`: local artifacts are missing. Complete jar and `dist/` builds per [Manual Startup from Repository Root](#manual-startup-from-repository-root-no-helper-scripts), or use the [Recommended Entry Point](#recommended-entry-point) helper scripts.
- Directly running `docker compose -f docker-file/docker-compose.yml up -d --build` works only when local artifacts already exist; it does not package jar / `dist/` automatically. Observability depends on `COMPOSE_PROFILES=observability` in `docker-file/.env` (provided by default). If Langfuse/Studio do not start, check whether `COMPOSE_PROFILES` was cleared or overridden.
