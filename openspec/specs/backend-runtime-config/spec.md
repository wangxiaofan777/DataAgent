# backend-runtime-config

## Purpose

Default management backend listen port and related local development, Vite proxy, and Docker exposure settings for the DataAgent stack.

## Requirements

### Requirement: Management backend listens on port 8888

The data-agent-management Spring Boot application SHALL listen on port `8888` by default in its primary application configuration files.

#### Scenario: Local backend startup

- **WHEN** a developer starts the management backend with default configuration
- **THEN** the HTTP server SHALL bind to port `8888`

### Requirement: Frontend dev proxy targets backend port 8888

The frontend Vite development server SHALL proxy API-related paths to `http://localhost:8888` while the frontend itself continues to serve on port `3000`.

#### Scenario: Local frontend calls API during development

- **WHEN** the frontend dev server receives a request to `/api/*` on port `3000`
- **THEN** the request SHALL be forwarded to `http://localhost:8888`

### Requirement: Docker backend exposes port 8888

Docker packaging for the management backend SHALL expose and health-check port `8888`, and Compose SHALL publish host port `8888` to container port `8888`.

#### Scenario: Docker Compose backend access

- **WHEN** the backend service is started via Docker Compose with default port mappings
- **THEN** the management API SHALL be reachable at `http://localhost:8888` from the host

#### Scenario: Nginx proxies to backend container

- **WHEN** the frontend nginx container forwards API traffic to the backend service
- **THEN** it SHALL target `backend:8888`
