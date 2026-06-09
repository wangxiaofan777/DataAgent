# Docker Compose 本地启动说明

本文说明如何用本地打包产物启动 DataAgent 的 Docker Compose 环境，以及 `docker-compose.yml` 中各个 profile 的用途。

## 平台与脚本

| 平台 / Shell | 启动脚本 | 校验脚本 |
|--------------|----------|----------|
| Linux / macOS / Git Bash | `docker-file/scripts/local-package-compose.sh` | `docker-file/scripts/verify-local-package-images.sh` |
| Windows PowerShell | `docker-file\scripts\local-package-compose.ps1` | `docker-file\scripts\verify-local-package-images.ps1` |

Git Bash 或 WSL 用户继续使用 `.sh` 脚本即可。下文 bash 示例中的环境变量，在 PowerShell 中写作 `$env:变量名 = '值'`（当前终端会话有效）。

## 推荐入口

从仓库根目录执行：

```bash
./docker-file/scripts/local-package-compose.sh
```

Windows PowerShell：

```powershell
.\docker-file\scripts\local-package-compose.ps1
```

脚本会执行四件事：

1. 默认重新本地打包后端 jar。
2. 默认重新本地打包前端 `dist/`。
3. 默认启用 `observability` profile（Langfuse + AgentScope Studio），并打开 OTel 上报与 Studio 集成。
4. 启动 Docker Compose，并在本地产物更新后执行 `up -d --build` 重建运行镜像。

默认启动后访问：

| 服务 | 地址 | 说明 |
|------|------|------|
| 前端 | http://localhost:3000 | DataAgent Web 页面 |
| 后端 | http://localhost:8888 | 管理端 API 服务 |
| AgentScope Studio | http://localhost:5173 | AgentScope 调试前端（默认启用） |
| Langfuse | http://localhost:3100 | LLM trace 分析（默认启用，账号见下表） |
| MySQL 管理库 | 容器内 `mysql:3306` | 后端默认管理库 |
| 示例 MySQL | 容器内 `mysql-data:3306` | 示例数据源 |
| 示例 PostgreSQL | 容器内 `postgres-data:5432` | 示例数据源 |

Langfuse 本地默认账号：`admin@dataagent.local` / `dataagent-local`。

## 无脚本启动（仓库根目录）

helper 脚本等价于下面三步。若不想使用脚本，可在仓库根目录手动执行：

**bash / Git Bash：**

```bash
# 1. 打包后端 jar
./mvnw -pl data-agent-management -am package -DskipTests -Djacoco.skip=true -Dspotless.skip=true \
  -s docker-file/config/aliyun-settings.xml

# 2. 打包前端 dist
cd data-agent-frontend && npm ci && npm run build && cd ..

# 3. 启动 Docker Compose（含观测栈；也可依赖 docker-file/.env 默认 profile）
docker compose -f docker-file/docker-compose.yml up -d --build
```

若未使用 `docker-file/.env`，需显式设置：

```bash
COMPOSE_PROFILES=observability docker compose -f docker-file/docker-compose.yml up -d --build
```

**Windows PowerShell：**

```powershell
# 1. 打包后端 jar
.\mvnw.cmd -pl data-agent-management -am package -DskipTests -Djacoco.skip=true -Dspotless.skip=true `
  -s docker-file/config/aliyun-settings.xml

# 2. 打包前端 dist
Push-Location data-agent-frontend
npm ci
npm run build
Pop-Location

# 3. 启动 Docker Compose（含观测栈；也可依赖 docker-file/.env）
docker compose -f docker-file/docker-compose.yml up -d --build
```

**重要：** 前后端 Dockerfile 只复制本地产物（`data-agent-management/target/*.jar`、`data-agent-frontend/dist/`），不会在镜像构建阶段执行 Maven 或 npm。若跳过步骤 1、2 直接运行 `docker compose ... up --build`，会出现 `failed to compute cache key` 或 `COPY ... not found` 错误。推荐使用 [推荐入口](#推荐入口) 中的 helper 脚本，它会自动完成上述步骤。

## 脚本参数

脚本位置：

- bash：`docker-file/scripts/local-package-compose.sh`
- PowerShell：`docker-file/scripts/local-package-compose.ps1`

常用环境变量：

| 变量 | bash 用法 | PowerShell 用法 |
|------|-----------|-----------------|
| `FORCE_LOCAL_PACKAGE=1` | 强制重新本地打包后端 jar 和前端 `dist/`；这是默认值 | `$env:FORCE_LOCAL_PACKAGE = '1'` |
| `FORCE_LOCAL_PACKAGE=0` | 按时间戳增量判断，本地产物未过期时跳过 Maven/Vite 打包 | `$env:FORCE_LOCAL_PACKAGE = '0'` |
| `FORCE_IMAGE_BUILD=1` | 强制重新构建后端和前端 Docker 镜像 | `$env:FORCE_IMAGE_BUILD = '1'` |
| `SKIP_LOCAL_PACKAGE=1` | 跳过本地打包，直接复用已有 jar 和 `dist/` | `$env:SKIP_LOCAL_PACKAGE = '1'` |
| `SKIP_COMPOSE=1` | 只做本地打包，不启动 Docker Compose | `$env:SKIP_COMPOSE = '1'` |
| `MAVEN_SETTINGS` | 指定 Maven settings；默认 `docker-file/config/aliyun-settings.xml` | `$env:MAVEN_SETTINGS = 'D:\path\settings.xml'` |
| `COMPOSE_PROFILES` | 启用一个或多个 Docker Compose profile；脚本未设置时默认为 `observability` | `$env:COMPOSE_PROFILES = 'observability,mq-kafka'`；轻量模式：`$env:COMPOSE_PROFILES = ''` |

示例：

```bash
# 只生成本地产物，不启动容器
SKIP_COMPOSE=1 ./docker-file/scripts/local-package-compose.sh

# 显式强制重新打包并重建镜像
FORCE_LOCAL_PACKAGE=1 FORCE_IMAGE_BUILD=1 ./docker-file/scripts/local-package-compose.sh

# 按时间戳增量判断，源码没变时跳过本地打包
FORCE_LOCAL_PACKAGE=0 ./docker-file/scripts/local-package-compose.sh

# 复用已有本地产物，只重新启动容器
SKIP_LOCAL_PACKAGE=1 ./docker-file/scripts/local-package-compose.sh
```

PowerShell 常用示例（在仓库根目录执行，先设置环境变量再运行脚本）：

```powershell
# 默认启动
.\docker-file\scripts\local-package-compose.ps1

# 只生成本地产物，不启动容器
$env:SKIP_COMPOSE = '1'
.\docker-file\scripts\local-package-compose.ps1

# 显式强制重新打包并重建镜像
$env:FORCE_LOCAL_PACKAGE = '1'
$env:FORCE_IMAGE_BUILD = '1'
.\docker-file\scripts\local-package-compose.ps1

# 按时间戳增量判断
$env:FORCE_LOCAL_PACKAGE = '0'
.\docker-file\scripts\local-package-compose.ps1

# 复用已有本地产物，只重新启动容器
$env:SKIP_LOCAL_PACKAGE = '1'
.\docker-file\scripts\local-package-compose.ps1

# 轻量启动（关闭观测栈）
$env:COMPOSE_PROFILES = ''
$env:LANGFUSE_ENABLED = 'false'
$env:AGENTSCOPE_STUDIO_ENABLED = 'false'
.\docker-file\scripts\local-package-compose.ps1

# 透传 Docker Compose 参数
.\docker-file\scripts\local-package-compose.ps1 ps
.\docker-file\scripts\local-package-compose.ps1 logs -f backend
.\docker-file\scripts\local-package-compose.ps1 down

# 开发校验
.\docker-file\scripts\verify-local-package-images.ps1
```

## Windows 说明

- **执行策略**：若 PowerShell 阻止运行 `.ps1`，可执行 `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`，或使用 `powershell -ExecutionPolicy Bypass -File .\docker-file\scripts\local-package-compose.ps1`。
- **环境变量**：`$env:NAME = 'value'` 仅对当前 PowerShell 会话生效；设置后执行脚本，不要与 bash 的单行前缀写法混用。
- **Git Bash / WSL**：继续使用 `local-package-compose.sh` 即可，无需改用 `.ps1`。

脚本也可以透传 Docker Compose 参数：

```bash
./docker-file/scripts/local-package-compose.sh ps
./docker-file/scripts/local-package-compose.sh logs -f backend
./docker-file/scripts/local-package-compose.sh down
```

不传参数时，脚本会自动决定执行 `up -d` 还是 `up -d --build`。如果你手动传入 `up`、`logs`、`down` 等参数，脚本会原样透传给 Docker Compose。

## 轻量启动（关闭观测栈）

若不需要 Langfuse / Studio（节省内存与启动时间）：

```bash
COMPOSE_PROFILES= LANGFUSE_ENABLED=false AGENTSCOPE_STUDIO_ENABLED=false \
  ./docker-file/scripts/local-package-compose.sh
```

PowerShell：

```powershell
$env:COMPOSE_PROFILES = ''
$env:LANGFUSE_ENABLED = 'false'
$env:AGENTSCOPE_STUDIO_ENABLED = 'false'
.\docker-file\scripts\local-package-compose.ps1
```

## Profile 说明

`docker-file/docker-compose.yml` 使用 profile 控制可选组件。通过推荐脚本启动时，**默认启用 `observability` profile**（Langfuse + Studio）；队列类 profile 仍需手动追加。

| Profile | 启动组件 | 需要的环境变量 | 用途 |
|---------|----------|----------------|------|
| 无（轻量） | `frontend`、`backend`、`mysql`、`mysql-data`、`postgres-data` | 设置 `COMPOSE_PROFILES=` 并关闭观测 env | 最小业务栈 |
| `observability` | `agentscope-studio`、`langfuse-*` | 默认 `AGENTSCOPE_STUDIO_ENABLED=true`、`LANGFUSE_ENABLED=true` | AgentScope Studio 和 Langfuse 本地观测栈（脚本默认） |
| `mq-kafka` | `kafka` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka` | 使用 Kafka 作为流式事件队列 |
| `mq-rabbitmq` | `rabbitmq` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rabbitmq` | 使用 RabbitMQ 作为流式事件队列 |
| `mq-rocketmq` | `rocketmq-namesrv`、`rocketmq-broker` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rocketmq` | 使用 RocketMQ 作为流式事件队列 |

## 常用启动方式

### 默认启动（含观测栈）

```bash
./docker-file/scripts/local-package-compose.sh
```

### 使用 Kafka 队列

```bash
COMPOSE_PROFILES=observability,mq-kafka \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka \
./docker-file/scripts/local-package-compose.sh
```

Kafka 对外端口：`localhost:19092`。

### 使用 RabbitMQ 队列

```bash
COMPOSE_PROFILES=observability,mq-rabbitmq \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rabbitmq \
./docker-file/scripts/local-package-compose.sh
```

RabbitMQ 地址：

| 服务 | 地址 | 默认账号 |
|------|------|----------|
| AMQP | `localhost:5672` | `guest` / `guest` |
| 管理台 | http://localhost:15672 | `guest` / `guest` |

### 使用 RocketMQ 队列

```bash
COMPOSE_PROFILES=observability,mq-rocketmq \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rocketmq \
./docker-file/scripts/local-package-compose.sh
```

RocketMQ NameServer 对外端口：`localhost:19876`。

### 同时启用观测栈和队列

```bash
COMPOSE_PROFILES=observability,mq-kafka \
AGENTSCOPE_STUDIO_ENABLED=true \
LANGFUSE_ENABLED=true \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka \
./docker-file/scripts/local-package-compose.sh
```

`COMPOSE_PROFILES` 可以用逗号同时启用多个 profile。队列 profile 三选一即可，不建议同时启用多个 MQ profile，避免后端队列类型和实际组件不一致。

## 查看、停止和清理

```bash
# 查看容器状态
./docker-file/scripts/local-package-compose.sh ps

# 查看后端日志
./docker-file/scripts/local-package-compose.sh logs -f backend

# 停止并删除本项目容器和网络
./docker-file/scripts/local-package-compose.sh down

# 停止并删除容器、网络和具名 volume；会清理数据库数据
./docker-file/scripts/local-package-compose.sh down -v
```

## 开发校验

如果改动了 Dockerfile、`.dockerignore`、脚本或 `docker-compose.yml`，可以执行：

```bash
./docker-file/scripts/verify-local-package-images.sh
```

Windows PowerShell：

```powershell
.\docker-file\scripts\verify-local-package-images.ps1
```

该脚本会检查：

- 后端和前端 Dockerfile 是否仍然只复制本地产物。
- `.dockerignore` 是否仍然只放行 jar 和前端 `dist/`。
- `docker-compose.yml` 是否仍然使用固定镜像名。
- Docker helper 脚本是否仍位于 `docker-file/scripts/`。

## 常见问题

- **默认 observability 栈验证清单**：启动完成后可检查 `http://localhost:3000`（前端）、经前端代理的 API（非 502）、`http://localhost:3100`（Langfuse）、`http://localhost:5173`（AgentScope Studio）；`docker compose ps` 中 `backend`、`langfuse-web`、`agentscope-studio` 应为 Up。
- **backend 报 `NoClassDefFoundError: io/socket/client/IO$Options`**：默认启用了 AgentScope Studio 集成，但后端 jar 缺少 Socket.IO 客户端依赖或未重新打包。执行 `mvn -pl data-agent-management -am package -DskipTests` 后重建镜像；临时绕过见 [轻量启动](#轻量启动关闭观测栈)。
- **Langfuse worker 报 `LANGFUSE_S3_EVENT_UPLOAD_BUCKET` ZodError，或 web 报 ClickHouse Zookeeper / `ON CLUSTER` 错误**：Langfuse v3 需要 `LANGFUSE_S3_*` 与 `CLICKHOUSE_CLUSTER_ENABLED=false`。请使用仓库内最新 `docker-file/docker-compose.yml` 并 `docker compose up` 重建 Langfuse 容器；临时绕过见轻量启动。
- `AI_DASHSCOPE_API_KEY` 未设置：这是 Compose 配置警告，不阻止页面启动。需要执行依赖模型的问答时再配置。
- 前端“观测中心”打不开 Studio：确认未使用轻量启动；若 Langfuse/Studio 容器未就绪，等待 observability 栈启动完成或查看 `docker compose ps`。
- 首次启动较慢：默认会拉取/构建 Langfuse 与 AgentScope Studio 镜像，属预期行为；不需要时可使用 [轻量启动](#轻量启动关闭观测栈)。
- 刚改了后端或前端源码但页面没变化：执行 `FORCE_IMAGE_BUILD=1 ./docker-file/scripts/local-package-compose.sh`，默认会重新本地打包前后端。
- Docker build 很快但本地打包慢：慢的是本地 Maven 或 Vite 构建；首次构建依赖下载不可避免，后续会复用本地缓存。
- `docker compose ... up --build` 报 `failed to compute cache key` 或 `COPY ... not found`：说明本地产物尚未生成。先按 [无脚本启动（仓库根目录）](#无脚本启动仓库根目录) 完成 jar 和 `dist/` 构建，或使用 [推荐入口](#推荐入口) 中的 helper 脚本。
- 直接执行 `docker compose -f docker-file/docker-compose.yml up -d --build`：仅在本地产物已存在时可行；不会自动打包 jar / `dist/`。观测栈依赖 `docker-file/.env` 中的 `COMPOSE_PROFILES=observability`（已默认提供）；若 Langfuse/Studio 未启动，检查是否覆盖或清空了 `COMPOSE_PROFILES`。
