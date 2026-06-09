## 1. Backend Studio 依赖与启动健壮性

- [x] 1.1 在 `data-agent-management/pom.xml` 添加 `io.socket:socket.io-client` 运行时依赖（版本与 `agentscope` 2.0.0-RC1 兼容）
- [x] 1.2 若仍出现 Reactor fatal：更新 `AgentScopeStudioManagerClientProvider`，在 `fail-fast=false` 时捕获 Studio 初始化中的 `Throwable` 并降级为 warn，不中断 Spring 上下文
- [x] 1.3 本地 `mvn -pl data-agent-management -am package -DskipTests` 并确认 jar 内存在 `io/socket/client/IO$Options`

## 2. Langfuse v3 Compose 配置

- [x] 2.1 更新 `docker-file/docker-compose.yml` 中 `&langfuse-env`：添加 `CLICKHOUSE_CLUSTER_ENABLED=false`
- [x] 2.2 将 legacy `S3_*` 变量替换为 `LANGFUSE_S3_EVENT_UPLOAD_*` 与 `LANGFUSE_S3_MEDIA_UPLOAD_*`（对齐上游 langfuse `docker-compose.yml`，MinIO endpoint 使用 compose 服务名/宿主机端口）
- [x] 2.3 确认 `langfuse-web` 与 `langfuse-worker` 共享更新后的 env anchor

## 3. 文档（中英文）

- [x] 3.1 `docs/DOCKER_COMPOSE.md`：常见问题增加 backend `IO$Options` 与 Langfuse Zod/ClickHouse 错误说明；增加默认 observability 栈验证清单
- [x] 3.2 `docs/DOCKER_COMPOSE-en.md`：与中文版对齐

## 4. 验证

- [x] 4.1 使用默认 `docker-file/.env`（`COMPOSE_PROFILES=observability`）执行 `docker compose -f docker-file/docker-compose.yml up -d --build`，确认 `backend`、`langfuse-web`、`agentscope-studio` 均为 Up（非 crash loop）
- [x] 4.2 访问 `http://localhost:3000` 且 API 代理非 502；`http://localhost:3100`（Langfuse）、`http://localhost:5173`（Studio）可连通
- [x] 4.3 轻量 opt-out（`COMPOSE_PROFILES=` + 关闭 Studio/Langfuse env）仍可启动核心栈
