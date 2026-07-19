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

## 已实现功能

### 1. 账号与安全

- 账号密码、邮箱/短信验证码登录、注册、找回密码与个人密码修改
- 管理员重置用户密码、验证码发信/短信服务配置与测试发送
- GitHub、Gitee、Google、Linux.Do OAuth 关联登录；首次授权补充邮箱与手机号
- 随机默认头像、头像上传和个人资料设置

### 2. 社区内容与互动

- 文章广场、分类标签、文章检索、文章详情、代码块科技风样式与打赏入口
- 文章、照片点赞和评论；评论支持回复、物理删除及递归删除子回复
- 个人“互动消息”：文章/照片互动、评论回复、商城支付成功通知，可直接跳转内容
- 照片墙公开照片浏览、点赞、评论和后台上传审核管理

### 3. 音乐与网页陪伴角色

- 后台音乐资源管理与主站音乐播放、暂停、歌词显示
- 可拖动且仅当前页面会话记忆位置的网页陪伴角色
- 左键互动台词、右键菜单、播放控制、歌词开关和多形态角色切换

### 4. 宠物、会员与小游戏

- 宠物领养、装备展示及低级/中级/高级/付费级宠物体系
- 会员全宠物解锁、积分兑换可兑换宠物、付费专属宠物的后端权益控制
- 五款小游戏与独立排行榜；每个用户、每个游戏仅保留最高三条成绩
- 云端飞行跳跃参数优化与游戏成绩管理

### 5. 发卡商城

- 商品分类、图片图标上传、商品、卡密、优惠券、订单、会员资产和商户管理
- 自动/手动发货、库存锁定、订单查询和后台操作日志
- 易支付兼容的支付宝、微信支付及聚合支付入口；服务端异步验签后发卡
- 支付成功后向用户邮箱和互动消息发送订单、金额、支付时间及卡密信息

### 6. 管理后台与部署

- 文章、照片、用户、验证码服务、第三方登录、音乐、宠物、游戏与商城统一管理
- MySQL 8 增量迁移脚本、Docker Compose、Nginx 反向代理、NAS 部署配置
- UTF-8 编码约束、API 合约、支付与 OAuth 配置指南、邮件与部署说明

## 配置文档

- [部署与 NAS 配置](docs/deployment-nas.md)
- [邮箱与验证码服务](docs/email-verification.md)
- [第三方关联登录](docs/oauth-login.md)
- [发卡商城迁移说明](docs/shop-fakawang-port.md)
- [支付与第三方登录配置指南](docs/支付与第三方登录配置指南.md)

更多约束见 [AGENT.md](/G:/Poetize-Companion-Pet/AGENT.md) 与 [RULES.md](/G:/Poetize-Companion-Pet/RULES.md)。
