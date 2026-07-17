# AGENT

## 项目定位

本仓库是一个单 GitHub 仓库管理的多端陪伴型社区应用，统一承载：

- Java 17 后端服务
- Web 主站
- Web 管理后台
- Windows 桌面客户端
- Android 客户端
- Docker / NAS 部署配置

## 强制执行原则

1. 项目采用单仓库管理，禁止将核心端代码私自拆到独立仓库。
2. 技术栈固定为：
   - 后端: Java 17 + Spring Boot
   - Web: Vue 3 + Element Plus
   - Windows: Tauri + Vue 3
   - Android: Kotlin + Jetpack Compose
3. `G:\poetize` 仅作为后端业务迁移参考，前端不可直接照搬为正式实现。
4. 开发顺序固定：先后端与 Web，再桌面端，再 Android 端。
5. 所有实现必须优先满足 Docker / NAS 部署兼容性。
6. 新功能设计时必须说明影响端、影响接口、影响部署、影响测试范围。
7. 若涉及付费、会员、宠物能力升级，必须通过后端权益层控制，不允许纯前端控制。
8. 所有共享协议、接口约定、环境变量说明必须沉淀到 `shared/` 或 `docs/`。
9. 优先保证用户友好、轻量、清晰、低维护成本，不为炫技引入重依赖。

## 开发流程

1. 先阅读 `RULES.md`、相关模块文档与共享协议。
2. 修改接口前，先同步更新 `shared/openapi/openapi.yaml` 或对应文档。
3. 修改部署行为前，先同步更新 `deploy/` 与 `docs/deployment-nas.md`。
4. 提交前至少完成本模块的最小构建或静态检查。

## 目录职责

- `server/`: 统一 API 与核心业务
- `web-app/`: 用户前台
- `web-admin/`: 后台管理端
- `desktop-app/`: Windows 客户端
- `android-app/`: Android 客户端
- `shared/`: 共享协议、视觉与接口规范
- `deploy/`: Compose、Nginx 与环境配置
- `docker/`: 镜像构建定义
- `docs/`: 架构与部署文档
- `scripts/`: 本地开发与运维辅助脚本
