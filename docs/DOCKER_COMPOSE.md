# Docker Compose 本地启动说明

本文说明如何用本地打包产物启动 DataAgent 的 Docker Compose 环境，以及 `docker-compose.yml` 中各个 profile 的用途。

## 推荐入口

从仓库根目录执行：

```bash
./docker-file/scripts/local-package-compose.sh
```

脚本会执行三件事：

1. 默认重新本地打包后端 jar。
2. 默认重新本地打包前端 `dist/`。
3. 启动 Docker Compose，并在本地产物更新后执行 `up -d --build` 重建运行镜像。

默认启动后访问：

| 服务 | 地址 | 说明 |
|------|------|------|
| 前端 | http://localhost:3000 | DataAgent Web 页面 |
| 后端 | http://localhost:8065 | 管理端 API 服务 |
| MySQL 管理库 | 容器内 `mysql:3306` | 后端默认管理库 |
| 示例 MySQL | 容器内 `mysql-data:3306` | 示例数据源 |
| 示例 PostgreSQL | 容器内 `postgres-data:5432` | 示例数据源 |

## 脚本参数

脚本位置：`docker-file/scripts/local-package-compose.sh`

常用环境变量：

| 变量 | 用法 |
|------|------|
| `FORCE_LOCAL_PACKAGE=1` | 强制重新本地打包后端 jar 和前端 `dist/`；这是默认值 |
| `FORCE_LOCAL_PACKAGE=0` | 按时间戳增量判断，本地产物未过期时跳过 Maven/Vite 打包 |
| `FORCE_IMAGE_BUILD=1` | 强制重新构建后端和前端 Docker 镜像 |
| `SKIP_LOCAL_PACKAGE=1` | 跳过本地打包，直接复用已有 jar 和 `dist/` |
| `SKIP_COMPOSE=1` | 只做本地打包，不启动 Docker Compose |
| `MAVEN_SETTINGS=/path/settings.xml` | 指定 Maven settings 文件；默认使用 `docker-file/config/aliyun-settings.xml` |
| `COMPOSE_PROFILES=profile1,profile2` | 启用一个或多个 Docker Compose profile |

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

脚本也可以透传 Docker Compose 参数：

```bash
./docker-file/scripts/local-package-compose.sh ps
./docker-file/scripts/local-package-compose.sh logs -f backend
./docker-file/scripts/local-package-compose.sh down
```

不传参数时，脚本会自动决定执行 `up -d` 还是 `up -d --build`。如果你手动传入 `up`、`logs`、`down` 等参数，脚本会原样透传给 Docker Compose。

## Profile 说明

`docker-file/docker-compose.yml` 使用 profile 控制可选组件。默认不启用任何 profile，只启动前端、后端、管理库和示例数据源。

| Profile | 启动组件 | 需要的环境变量 | 用途 |
|---------|----------|----------------|------|
| 无 | `frontend`、`backend`、`mysql`、`mysql-data`、`postgres-data` | 可选 `AI_DASHSCOPE_API_KEY` | 默认业务体验 |
| `observability` | `agentscope-studio`、`langfuse-*` | `AGENTSCOPE_STUDIO_ENABLED=true`、`LANGFUSE_ENABLED=true` | AgentScope Studio 和 Langfuse 本地观测栈 |
| `mq-kafka` | `kafka` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka` | 使用 Kafka 作为流式事件队列 |
| `mq-rabbitmq` | `rabbitmq` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rabbitmq` | 使用 RabbitMQ 作为流式事件队列 |
| `mq-rocketmq` | `rocketmq-namesrv`、`rocketmq-broker` | `DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=rocketmq` | 使用 RocketMQ 作为流式事件队列 |

## 常用启动方式

### 默认启动

```bash
./docker-file/scripts/local-package-compose.sh
```

### 启动观测栈

```bash
COMPOSE_PROFILES=observability \
AGENTSCOPE_STUDIO_ENABLED=true \
LANGFUSE_ENABLED=true \
./docker-file/scripts/local-package-compose.sh
```

观测栈地址：

| 服务 | 地址 | 默认账号 |
|------|------|----------|
| AgentScope Studio | http://localhost:5173 | 无需登录 |
| Langfuse | http://localhost:3100 | `admin@dataagent.local` / `dataagent-local` |

### 使用 Kafka 队列

```bash
COMPOSE_PROFILES=mq-kafka \
DATA_AGENT_AGENTSCOPE_STREAM_QUEUE_TYPE=kafka \
./docker-file/scripts/local-package-compose.sh
```

Kafka 对外端口：`localhost:19092`。

### 使用 RabbitMQ 队列

```bash
COMPOSE_PROFILES=mq-rabbitmq \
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
COMPOSE_PROFILES=mq-rocketmq \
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

该脚本会检查：

- 后端和前端 Dockerfile 是否仍然只复制本地产物。
- `.dockerignore` 是否仍然只放行 jar 和前端 `dist/`。
- `docker-compose.yml` 是否仍然使用固定镜像名。
- Docker helper 脚本是否仍位于 `docker-file/scripts/`。

## 常见问题

- `AI_DASHSCOPE_API_KEY` 未设置：这是 Compose 配置警告，不阻止页面启动。需要执行依赖模型的问答时再配置。
- 前端“观测中心”打不开 Studio：默认启动不会启动 `observability` profile，需要按“启动观测栈”方式启动。
- 刚改了后端或前端源码但页面没变化：执行 `FORCE_IMAGE_BUILD=1 ./docker-file/scripts/local-package-compose.sh`，默认会重新本地打包前后端。
- Docker build 很快但本地打包慢：慢的是本地 Maven 或 Vite 构建；首次构建依赖下载不可避免，后续会复用本地缓存。
- 直接执行 `docker compose -f docker-file/docker-compose.yml up -d --build`：可以，但不会先检查和生成本地 jar / `dist/`，推荐使用脚本入口。
