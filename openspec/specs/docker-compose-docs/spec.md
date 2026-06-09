# docker-compose-docs

## Purpose

User-facing documentation for starting the DataAgent Docker Compose stack from local build artifacts, including cross-platform helper scripts (bash and PowerShell), manual root-directory startup without scripts, environment variables, profiles, troubleshooting, and verification.

## Requirements

### Requirement: Platform script mapping is documented

The Docker Compose documentation SHALL include a platform mapping that identifies the bash and PowerShell entry scripts for local packaging and verification.

#### Scenario: Windows user finds the PowerShell compose script

- **WHEN** a reader opens the primary Docker Compose documentation
- **THEN** they SHALL find `docker-file/scripts/local-package-compose.ps1` listed as the Windows PowerShell entry alongside `local-package-compose.sh`

#### Scenario: Windows user finds the PowerShell verify script

- **WHEN** a reader opens the development verification section of the Docker Compose documentation
- **THEN** they SHALL find `docker-file/scripts/verify-local-package-images.ps1` listed alongside the bash verify script

### Requirement: PowerShell environment variable syntax is documented

The Docker Compose documentation SHALL document how to set the same environment variables used by the bash script when invoking the PowerShell script, including `FORCE_LOCAL_PACKAGE`, `FORCE_IMAGE_BUILD`, `SKIP_LOCAL_PACKAGE`, `SKIP_COMPOSE`, `MAVEN_SETTINGS`, and `COMPOSE_PROFILES`.

#### Scenario: Reader sets SKIP_COMPOSE on Windows

- **WHEN** a Windows user needs to package locally without starting Compose
- **THEN** the documentation SHALL show setting `$env:SKIP_COMPOSE = '1'` before running `local-package-compose.ps1`

### Requirement: Representative PowerShell examples are provided

The primary Docker Compose documentation (Chinese and English) SHALL include at least one consolidated PowerShell example block covering default startup, skip-compose packaging, force image rebuild, skip local package, incremental packaging mode, observability profile startup, compose argument passthrough, and running the verify script.

#### Scenario: Reader starts observability stack from PowerShell

- **WHEN** a Windows user follows the representative PowerShell examples
- **THEN** they SHALL find commands that set `COMPOSE_PROFILES`, `AGENTSCOPE_STUDIO_ENABLED`, and `LANGFUSE_ENABLED` and invoke `local-package-compose.ps1`

### Requirement: Quick Start references Windows entry

The Quick Start documentation (Chinese and English) SHALL include the PowerShell default startup command and link to the canonical Docker Compose documentation for full Windows usage.

#### Scenario: New user on Windows uses Quick Start

- **WHEN** a reader follows Quick Start section 5 for Docker Compose
- **THEN** they SHALL see both bash and PowerShell default startup commands

### Requirement: Windows-specific caveats are documented

The Docker Compose documentation SHALL note that PowerShell environment variables are session-scoped, that execution policy may require adjustment or `-ExecutionPolicy Bypass -File`, and that Git Bash or WSL users may continue using the bash scripts.

#### Scenario: Script blocked by execution policy

- **WHEN** a Windows user's PowerShell execution policy blocks script files
- **THEN** the documentation SHALL describe an approved workaround (e.g. `RemoteSigned` for CurrentUser or `-ExecutionPolicy Bypass -File`)

### Requirement: Manual startup from repo root without helper scripts is documented

The Docker Compose documentation SHALL describe how to start the stack from the repository root using explicit Maven, npm, and `docker compose` commands without invoking `local-package-compose.sh` or `local-package-compose.ps1`.

#### Scenario: Reader starts without helper scripts on Linux or macOS

- **WHEN** a reader prefers not to use helper scripts and works from the repo root
- **THEN** the documentation SHALL list ordered steps to produce the backend jar, produce frontend `dist/`, and run `docker compose -f docker-file/docker-compose.yml up -d --build`

#### Scenario: Reader starts without helper scripts on Windows PowerShell

- **WHEN** a Windows reader prefers not to use helper scripts and works from the repo root
- **THEN** the documentation SHALL provide PowerShell equivalents using `mvnw.cmd`, `npm`, and `docker compose` from the repo root

#### Scenario: Reader hits COPY not found during docker build

- **WHEN** a reader runs `docker compose ... up --build` before local artifacts exist
- **THEN** the documentation SHALL explain that Dockerfiles copy pre-built jar and `dist/` and SHALL point to the manual startup section or helper script as the fix

### Requirement: Documented default backend URL uses port 8888

User-facing Docker Compose and Quick Start documentation SHALL list the management backend at `http://localhost:8888` wherever the default backend service URL is documented.

#### Scenario: Reader finds backend URL in Docker Compose guide

- **WHEN** a reader opens the Docker Compose startup documentation default service table
- **THEN** the backend entry SHALL show port `8888`

#### Scenario: Reader finds backend URL in Quick Start

- **WHEN** a reader follows Quick Start Docker Compose section
- **THEN** the backend service description SHALL reference `http://localhost:8888`

### Requirement: Chinese and English documentation stay aligned

All documentation updates for this capability SHALL be applied to both Chinese and English counterparts with equivalent structure and coverage.

#### Scenario: English reader has same platform coverage as Chinese reader

- **WHEN** comparing `docs/DOCKER_COMPOSE.md` and `docs/DOCKER_COMPOSE-en.md` after the change
- **THEN** both SHALL contain the platform mapping, PowerShell env guidance, representative PowerShell examples, and manual root startup without helper scripts
