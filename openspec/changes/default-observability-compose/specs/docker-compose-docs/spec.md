## ADDED Requirements

### Requirement: Default service table includes observability endpoints

Docker Compose documentation SHALL list Langfuse and AgentScope Studio in the default post-startup service table with ports `3100` and `5173`.

#### Scenario: Reader checks default URLs after startup

- **WHEN** a reader opens the Docker Compose guide default service table
- **THEN** they SHALL find Langfuse at `http://localhost:3100` and AgentScope Studio at `http://localhost:5173`

### Requirement: Documentation describes observability as default for script startup

Docker Compose and Quick Start documentation SHALL state that the recommended startup script enables observability (Langfuse + Studio) by default.

#### Scenario: New user reads Quick Start Docker section

- **WHEN** a reader follows Quick Start section 5
- **THEN** they SHALL learn that observability is on by default and how to opt out
