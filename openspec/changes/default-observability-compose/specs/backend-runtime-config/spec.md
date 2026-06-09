## ADDED Requirements

### Requirement: Compose defaults align with observability-on

When running under Docker Compose with default environment variable substitution, the management backend SHALL receive enabled Langfuse and AgentScope Studio integration flags.

#### Scenario: Compose backend without env overrides

- **WHEN** the backend container starts with compose file defaults only
- **THEN** Langfuse OTLP export configuration SHALL be enabled (`LANGFUSE_ENABLED=true`) with host and keys from compose defaults
