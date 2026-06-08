## ADDED Requirements

### Requirement: Documented default backend URL uses port 8888

User-facing Docker Compose and Quick Start documentation SHALL list the management backend at `http://localhost:8888` (replacing `8065`) wherever the default backend service URL is documented.

#### Scenario: Reader finds backend URL in Docker Compose guide

- **WHEN** a reader opens the Docker Compose startup documentation default service table
- **THEN** the backend entry SHALL show port `8888`

#### Scenario: Reader finds backend URL in Quick Start

- **WHEN** a reader follows Quick Start Docker Compose section
- **THEN** the backend service description SHALL reference `http://localhost:8888`
