## ADDED Requirements

### Requirement: Studio WebSocket client is on the runtime classpath

When AgentScope Studio integration is enabled, the management backend fat jar SHALL include the Socket.IO Java client classes required by `io.agentscope.core.studio.StudioWebSocketClient`.

#### Scenario: Studio enabled backend starts in Compose

- **WHEN** the backend runs with `AGENTSCOPE_STUDIO_ENABLED=true` as in default Docker Compose configuration
- **THEN** the application SHALL NOT fail startup with `NoClassDefFoundError` for `io.socket.client.IO$Options`

### Requirement: Studio init failure does not abort startup when fail-fast is false

When `spring.ai.alibaba.data-agent.agentscope.studio.fail-fast` (or `AGENTSCOPE_STUDIO_FAIL_FAST`) is `false`, failures during Studio manager initialization—including errors thrown from reactive `.block()`—SHALL be logged and the application SHALL continue starting without terminating the Spring context.

#### Scenario: Studio WebSocket connect fails at init

- **WHEN** Studio initialization encounters a runtime or linkage error and `fail-fast` is `false`
- **THEN** the backend SHALL log a warning and complete application startup
- **AND** API and frontend proxy traffic SHALL remain available
