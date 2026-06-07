# Docker Compose Local Startup Guide

This document explains how to start the DataAgent Docker Compose stack from local build artifacts and how to use the profiles defined in `docker-compose.yml`.

## Recommended Entry Point

Run this from the repository root:

```bash
./docker-file/scripts/local-package-compose.sh
```

The script does three things:

1. Rebuilds the backend jar locally by default.
2. Rebuilds the frontend `dist/` locally by default.
3. Starts Docker Compose and runs `up -d --build` after local artifacts are updated.

Default URLs:

| Service | URL | Description |
|---------|-----|-------------|
| Frontend | http://localhost:3000 | DataAgent Web UI |
| Backend | http://localhost:8065 | Management API service |
| Management MySQL | container `mysql:3306` | Default backend database |
| Sample MySQL | container `mysql-data:3306` | Sample data source |
| Sample PostgreSQL | container `postgres-data:5432` | Sample data source |

## Script Options

Script path: `docker-file/scripts/local-package-compose.sh`

Common environment variables:

| Variable | Usage |
|----------|-------|
| `FORCE_LOCAL_PACKAGE=1` | Force backend jar and frontend `dist/` local rebuilds; this is the default |
| `FORCE_LOCAL_PACKAGE=0` | Use timestamp-based incremental packaging and skip Maven/Vite when artifacts are current |
| `FORCE_IMAGE_BUILD=1` | Force backend and frontend Docker image rebuilds |
| `SKIP_LOCAL_PACKAGE=1` | Skip local packaging and reuse existing jar / `dist/` |
| `SKIP_COMPOSE=1` | Package locally without starting Docker Compose |
| `MAVEN_SETTINGS=/path/settings.xml` | Override Maven settings; defaults to `docker-file/config/aliyun-settings.xml` |
| `COMPOSE_PROFILES=profile1,profile2` | Enable one or more Docker Compose profiles |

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

The script also forwards Docker Compose arguments:

```bash
./docker-file/scripts/local-package-compose.sh ps
./docker-file/scripts/local-package-compose.sh logs -f backend
./docker-file/scripts/local-package-compose.sh down
```

When no arguments are passed, the script decides whether to run `up -d` or `up -d --build`. When you pass `up`, `logs`, `down`, or other Compose arguments yourself, they are forwarded unchanged.

## Profiles

`docker-file/docker-compose.yml` uses profiles for optional components. By default, no profile is enabled; only frontend, backend, the management database, and sample data sources are started.

| Profile | Components | Required environment variables | Purpose |
|---------|------------|--------------------------------|---------|
| none | `frontend`, `backend`, `mysql`, `mysql-data`, `postgres-data` | Optional `AI_DASHSCOPE_API_KEY` | Default product experience |
| `observability` | `agentscope-studio`, `langfuse-*` | `AGENTSCOPE_STUDIO_ENABLED=true`, `LANGFUSE_ENABLED=true` | Local AgentScope Studio and Langfuse stack |
| `mq-kafka` | `kafka` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka` | Use Kafka as the runtime stream queue |
| `mq-rabbitmq` | `rabbitmq` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rabbitmq` | Use RabbitMQ as the runtime stream queue |
| `mq-rocketmq` | `rocketmq-namesrv`, `rocketmq-broker` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rocketmq` | Use RocketMQ as the runtime stream queue |

## Common Commands

### Default Startup

```bash
./docker-file/scripts/local-package-compose.sh
```

### Start Observability

```bash
COMPOSE_PROFILES=observability \
AGENTSCOPE_STUDIO_ENABLED=true \
LANGFUSE_ENABLED=true \
./docker-file/scripts/local-package-compose.sh
```

Observability URLs:

| Service | URL | Default account |
|---------|-----|-----------------|
| AgentScope Studio | http://localhost:5173 | No login required |
| Langfuse | http://localhost:3100 | `admin@dataagent.local` / `dataagent-local` |

### Use Kafka Queue

```bash
COMPOSE_PROFILES=mq-kafka \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka \
./docker-file/scripts/local-package-compose.sh
```

Kafka external port: `localhost:19092`.

### Use RabbitMQ Queue

```bash
COMPOSE_PROFILES=mq-rabbitmq \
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
COMPOSE_PROFILES=mq-rocketmq \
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

The script checks that:

- Backend and frontend Dockerfiles still copy only local artifacts.
- `.dockerignore` still allows only the jar and frontend `dist/`.
- `docker-compose.yml` still uses fixed image names.
- Docker helper scripts still live under `docker-file/scripts/`.

## Troubleshooting

- `AI_DASHSCOPE_API_KEY` is not set: this is a Compose warning and does not block startup. Configure it before running model-dependent chat.
- Studio cannot be opened from Observability Center: default startup does not enable the `observability` profile. Start with the observability command above.
- Source code changed but the page still looks old: run `FORCE_IMAGE_BUILD=1 ./docker-file/scripts/local-package-compose.sh`; local frontend and backend packaging is forced by default.
- Docker build is fast but local packaging is slow: the slow part is local Maven or Vite packaging. First-time dependency downloads are expected; later runs reuse local caches.
- Directly running `docker compose -f docker-file/docker-compose.yml up -d --build` works only if local jar / `dist/` already exist. The script is recommended because it checks and creates those artifacts first.
