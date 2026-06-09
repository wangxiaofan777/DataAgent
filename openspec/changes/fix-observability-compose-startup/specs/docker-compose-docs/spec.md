## ADDED Requirements

### Requirement: Observability startup failures are documented

Docker Compose documentation (Chinese and English) SHALL document troubleshooting for default observability stack startup failures, including backend `NoClassDefFoundError: io/socket/client/IO$Options` and Langfuse `LANGFUSE_S3_EVENT_UPLOAD_BUCKET` / ClickHouse Zookeeper migration errors.

#### Scenario: Reader diagnoses backend Studio classpath error

- **WHEN** a reader sees backend crash logs referencing `io/socket/client/IO$Options` after enabling the default observability profile
- **THEN** the documentation SHALL explain the cause (missing Socket.IO client / Studio integration) and point to the fix (rebuild backend with updated dependencies or use lightweight opt-out)

#### Scenario: Reader diagnoses Langfuse compose env errors

- **WHEN** a reader sees Langfuse worker ZodError for `LANGFUSE_S3_EVENT_UPLOAD_BUCKET` or web ClickHouse Zookeeper errors
- **THEN** the documentation SHALL explain Langfuse v3 env requirements and reference aligning compose with upstream or using lightweight opt-out

### Requirement: Default stack verification steps are documented

Docker Compose documentation SHALL include a short verification checklist for the default observability startup path.

#### Scenario: Reader confirms successful default startup

- **WHEN** a reader completes default `docker compose up` with observability enabled
- **THEN** the documentation SHALL list checks for frontend `http://localhost:3000`, backend/API via proxy, Langfuse `http://localhost:3100`, and Studio `http://localhost:5173`
