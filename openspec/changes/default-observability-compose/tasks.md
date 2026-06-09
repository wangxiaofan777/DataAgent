## 1. Docker Compose 与脚本

- [x] 1.1 `docker-compose.yml`：`LANGFUSE_ENABLED`、`AGENTSCOPE_STUDIO_ENABLED` 默认改为 `true`；更新顶部注释
- [x] 1.2 `local-package-compose.sh`：未设置时默认 `COMPOSE_PROFILES=observability` 并 export
- [x] 1.3 `local-package-compose.ps1`：未设置时默认 `$env:COMPOSE_PROFILES = 'observability'`

## 2. 文档（中英文）

- [x] 2.1 `docs/DOCKER_COMPOSE.md` / `-en.md`：默认服务表增加 Langfuse/Studio；说明观测栈默认启用与轻量 opt-out；更新 profile/FAQ
- [x] 2.2 `docs/QUICK_START.md` / `-en.md`：§5 说明默认含观测栈；§5.1 调整为补充说明或合并
- [x] 2.3 `docs/ADVANCED_FEATURES.md` / `-en.md`：更新「普通启动」与观测栈启动说明；无脚本流程补 `COMPOSE_PROFILES=observability`

## 3. 验证

- [x] 3.1 确认脚本未设置 `COMPOSE_PROFILES` 时会带上 `observability`
- [x] 3.2 确认文档 opt-out 示例：`COMPOSE_PROFILES=` + 关闭 env 标志
