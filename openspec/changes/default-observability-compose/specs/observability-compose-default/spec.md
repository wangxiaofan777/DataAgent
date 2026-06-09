## ADDED Requirements

### Requirement: Default Compose startup enables observability profile

The local-package-compose scripts SHALL enable Docker Compose profile `observability` by default when `COMPOSE_PROFILES` is not already set by the operator.

#### Scenario: Operator runs default startup script

- **WHEN** a user runs `local-package-compose.sh` or `local-package-compose.ps1` without setting `COMPOSE_PROFILES`
- **THEN** Docker Compose SHALL activate the `observability` profile and start Langfuse and AgentScope Studio services

#### Scenario: Operator opts out of observability

- **WHEN** a user sets `COMPOSE_PROFILES` to empty before running the startup script
- **THEN** Docker Compose SHALL NOT activate the `observability` profile

### Requirement: Backend observability flags default on in Compose

The Docker Compose backend service configuration SHALL default `LANGFUSE_ENABLED` and `AGENTSCOPE_STUDIO_ENABLED` to `true`.

#### Scenario: Backend container starts with compose defaults

- **WHEN** the backend service starts via Docker Compose without overriding observability env vars
- **THEN** `LANGFUSE_ENABLED` and `AGENTSCOPE_STUDIO_ENABLED` SHALL be `true`

### Requirement: Lightweight opt-out is documented

Documentation SHALL describe how to start the core stack only without Langfuse, Studio, or observability profile.

#### Scenario: Reader needs minimal stack

- **WHEN** a reader follows the lightweight opt-out documentation
- **THEN** they SHALL find commands to disable `observability` profile and observability env flags
