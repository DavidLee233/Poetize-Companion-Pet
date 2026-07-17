# Companion Monorepo

一个面向 `GitHub 单仓库 + 极空间 NAS Docker 部署` 的多端陪伴型社区应用骨架工程。

## 技术栈

- 后端: Java 17 + Spring Boot
- Web 主站: Vue 3 + Vite + Element Plus
- Web 管理后台: Vue 3 + Vite + Element Plus
- Windows 客户端: Tauri + Vue 3
- Android 客户端: Kotlin + Jetpack Compose
- 部署: Docker Compose + Nginx + MySQL + Redis

## 仓库结构

```text
.
|- AGENT.md
|- RULES.md
|- docs/
|- deploy/
|- docker/
|- scripts/
|- shared/
|- server/
|- web-app/
|- web-admin/
|- desktop-app/
`- android-app/
```

## 快速开始

## 编码约定

- 仓库统一使用 `UTF-8`
- 建议使用支持 UTF-8 的编辑器配置打开项目
- Windows 下建议优先使用仓库内 `scripts/` 的 UTF-8 启动脚本，避免终端中文输出乱码

### 1. 后端

```bash
cd server
mvn spring-boot:run
```

### 2. Web 主站

```bash
cd web-app
npm install
npm run dev
```

### 3. Web 管理后台

```bash
cd web-admin
npm install
npm run dev
```

### 4. Docker 本地联调

```bash
cp deploy/.env.example deploy/.env
docker compose -f deploy/docker-compose.yml up --build
```

### 5. Windows UTF-8 启动脚本

```bat
scripts\run-server-utf8.cmd
scripts\run-web-app-utf8.cmd
scripts\run-web-admin-utf8.cmd
```

## 一期目标

- 统一 monorepo 结构
- 统一账号、博客、评论、照片墙、音乐、宠物与会员接口边界
- 预留 NAS 部署、外网访问、客户端接入能力
- 避免旧项目 Vue2 代码继续成为正式前端基础

更多约束见 [AGENT.md](/G:/Poetize-Companion-Pet/AGENT.md) 与 [RULES.md](/G:/Poetize-Companion-Pet/RULES.md)。
