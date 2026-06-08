## 1. Docker Compose 主文档（中文）

- [x] 1.1 在 `docs/DOCKER_COMPOSE.md`「推荐入口」前或后新增「平台与脚本」小节：bash / PowerShell 脚本路径对照表（compose + verify）
- [x] 1.2 更新「脚本参数」：脚本位置列出 `.sh` 与 `.ps1`；环境变量表增加 PowerShell 写法说明（`$env:NAME = 'value'`，会话级）
- [x] 1.3 在「示例」中新增 consolidated PowerShell 代码块：默认启动、`SKIP_COMPOSE`、`FORCE_IMAGE_BUILD`、`SKIP_LOCAL_PACKAGE`、`FORCE_LOCAL_PACKAGE=0`、observability profile、compose 透传、`verify-local-package-images.ps1`
- [x] 1.4 新增「Windows 说明」短节：ExecutionPolicy（`RemoteSigned` 或 `-ExecutionPolicy Bypass -File`）；Git Bash / WSL 可继续用 `.sh`
- [x] 1.5 更新「开发校验」：补充 PowerShell 校验命令
- [x] 1.6 新增「无脚本启动（仓库根目录）」：三步流程（Maven 打 jar → npm 构建 dist → `docker compose -f docker-file/docker-compose.yml up -d --build`），含 bash 与 PowerShell 完整命令；说明 Dockerfile 只复制本地产物，不可单独执行 compose build
- [x] 1.7 更新「常见问题」：将 `COPY ... not found` / cache key 失败与缺少 jar、`dist/` 关联，并链接到 1.6 或推荐脚本入口

## 2. Docker Compose 主文档（英文）

- [x] 2.1 对 `docs/DOCKER_COMPOSE-en.md` 应用与 1.1–1.7 等价的结构与内容（英文表述）

## 3. Quick Start（中英文）

- [x] 3.1 在 `docs/QUICK_START.md` §5 默认启动命令旁增加 PowerShell 一行，并链接到 DOCKER_COMPOSE 的平台小节与无脚本启动小节
- [x] 3.2 在 §5.2 排障 bullets 中为四条 env 提示补充 PowerShell 等价写法或「详见 DOCKER_COMPOSE」链接
- [x] 3.3 对 `docs/QUICK_START-en.md` 应用与 3.1–3.2 等价的更新

## 4. Advanced Features（可选轻量）

- [x] 4.1 在 `docs/ADVANCED_FEATURES.md` 观测栈两处 bash 命令旁增加指向 DOCKER_COMPOSE 平台/PowerShell 示例的链接（或简短 PowerShell 块）
- [x] 4.2 对 `docs/ADVANCED_FEATURES-en.md` 做同等更新

## 5. 验证

- [x] 5.1 通读六份文档，确认中英文结构一致、链接有效、脚本路径与 `docker-file/scripts/` 实际文件一致
- [x] 5.2 确认未改动 bash 示例语义，仅新增 Windows 平台说明、PowerShell 示例与无脚本根目录启动说明
- [x] 5.3 对照截图场景验证：仅执行 `docker compose ... up --build` 时文档是否明确提示需先完成 jar/dist 构建
