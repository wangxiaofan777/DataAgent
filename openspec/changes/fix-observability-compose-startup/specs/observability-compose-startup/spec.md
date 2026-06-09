## ADDED Requirements

### Requirement: Langfuse v3 compose environment is complete

The Docker Compose Langfuse web and worker services SHALL provide Langfuse v3-required environment variables for single-node ClickHouse and MinIO, including `CLICKHOUSE_CLUSTER_ENABLED=false` and the `LANGFUSE_S3_EVENT_UPLOAD_*` and `LANGFUSE_S3_MEDIA_UPLOAD_*` families aligned with upstream Langfuse compose defaults.

#### Scenario: Langfuse worker starts with compose defaults

- **WHEN** `langfuse-worker` starts via Docker Compose with the `observability` profile and without operator overrides
- **THEN** required S3 event upload variables including `LANGFUSE_S3_EVENT_UPLOAD_BUCKET` SHALL be defined
- **AND** the worker process SHALL NOT exit with a Zod validation error for undefined S3 bucket configuration

#### Scenario: Langfuse web runs ClickHouse migrations on single node

- **WHEN** `langfuse-web` starts against the bundled single-node `langfuse-clickhouse` service
- **THEN** `CLICKHOUSE_CLUSTER_ENABLED` SHALL be `false`
- **AND** ClickHouse schema migrations SHALL NOT require Zookeeper or `ON CLUSTER` replication

### Requirement: Default observability stack reaches running services

When the operator starts Docker Compose with the default `observability` profile from `docker-file/.env` and default observability env flags, the stack SHALL reach a steady running state for core and observability services.

#### Scenario: Backend and Langfuse web stay up

- **WHEN** the operator runs `docker compose -f docker-file/docker-compose.yml up` with `COMPOSE_PROFILES=observability` and default backend observability env
- **THEN** `data-agent-backend` SHALL complete Spring Boot startup without crash loops
- **AND** `data-agent-langfuse-web` SHALL remain running (not exit with code 1)

#### Scenario: Published observability URLs respond

- **WHEN** the default observability stack has finished starting
- **THEN** Langfuse SHALL be reachable on host port `3100`
- **AND** AgentScope Studio SHALL be reachable on host port `5173`
