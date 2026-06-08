## 1. 后端配置

- [x] 1.1 将 `data-agent-management/src/main/resources/application.yml` 中 `server.port` 从 `8065` 改为 `8888`
- [x] 1.2 将 `data-agent-management/src/main/resources/application-h2.yml` 中 `server.port` 从 `8065` 改为 `8888`

## 2. 前端开发代理

- [x] 2.1 将 `data-agent-frontend/vite.config.js` 中 `/api`、`/nl2sql`、`/uploads` 的 proxy `target` 从 `8065` 改为 `8888`（`server.port` 保持 `3000`）

## 3. Docker 运行时

- [x] 3.1 更新 `docker-file/docker-compose.yml` 后端端口映射为 `8888:8888`
- [x] 3.2 更新 `docker-file/config/nginx.conf` 中 `proxy_pass http://backend:8065` 为 `backend:8888`
- [x] 3.3 更新 `docker-file/Dockerfile-backend` 的 `EXPOSE` 与 `HEALTHCHECK` 端口为 `8888`

## 4. 文档（中英文）

- [x] 4.1 更新 `docs/DOCKER_COMPOSE.md` 与 `docs/DOCKER_COMPOSE-en.md` 中后端默认地址为 `8888`
- [x] 4.2 更新 `docs/QUICK_START.md` 与 `docs/QUICK_START-en.md` 中后端地址为 `8888`
- [x] 4.3 更新 `docs/ADVANCED_FEATURES.md` 与 `docs/ADVANCED_FEATURES-en.md` 中直接访问后端的示例（SSE、MCP inspector 等）为 `8888`

## 5. 验证

- [x] 5.1 在仓库内 `rg 8065` 排查 scoped 文件，确认无遗漏（排除无关历史/archive）
- [x] 5.2 本地验证：后端监听 `8888`，前端 `3000` 代理 API 正常
