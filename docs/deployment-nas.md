# NAS Deployment

## 音乐资源

- 后台上传的音频与封面保存在 `${UPLOAD_DIR}/music/`，由 Compose 的上传卷持久化。
- 单个音频文件最大 100MB，Nginx 请求体限制配置为 110MB。
- 首次升级已有数据库时执行 `deploy/sql/init-music-mysql8.sql` 创建音乐表。
- `/uploads/` 继续通过统一 Nginx 入口访问，浏览器可使用 HTTP Range 请求完成拖动进度和续播。

## 小游戏数据

- 首次升级已有数据库时执行 `deploy/sql/init-game-mysql8.sql`，创建玩法配置与成绩表。
- 已有游戏成绩的站点升级本规则时，可单独执行一次 `server/sql/mysql8-game-score-top3.sql` 清理每人每款游戏超过三条的旧记录。
- 游戏前端使用 Canvas 静态代码，不新增容器、端口或持久化卷。
- 成绩和玩法参数均存储在 MySQL，容器重启后随数据库卷保留。

## 宠物领养分级

- 新部署使用 `deploy/sql/init-pet-mysql8.sql` 创建宠物档位和永久兑换表。
- 从旧版宠物表升级时执行一次 `server/sql/mysql8-pet-adoption-tiers.sql`，执行前应先备份 MySQL。
- 升级只增加档位字段、九种宠物配置和 `user_pet_unlock`，不会清除现有宠物、会员或游戏成绩；旧版已选中的非付费宠物会自动登记为历史解锁。

## 互动消息

- 首次升级已有数据库时执行 `deploy/sql/init-notification-mysql8.sql` 创建互动消息表。
- 互动消息只存储业务引用、标题快照和评论文字，不新增文件卷或独立服务。

## 目标

将主站、后台、服务端、MySQL、Redis 通过 Docker Compose 部署到极空间 NAS，并由节点小宝映射到公网域名。

## 部署组成

- `nginx`: 统一入口，处理静态资源和反向代理
- `web-app`: 主站静态资源容器
- `web-admin`: 后台静态资源容器
- `server`: Spring Boot API 服务
- `mysql`: 业务数据库
- `redis`: 缓存、验证码与限流

## 目录挂载建议

- `deploy/volumes/mysql`
- `deploy/volumes/redis`
- `deploy/volumes/uploads`
- `deploy/volumes/logs`
- `deploy/volumes/backups`

## 公网访问建议

- 主站: `https://your-domain/`
- 后台: `https://your-domain/admin/`
- API: `https://your-domain/api/`

## 部署步骤

1. 复制 `deploy/.env.example` 为 `deploy/.env`
2. 按 NAS 实际路径修改挂载目录与域名
3. 构建镜像并执行 `docker compose -f deploy/docker-compose.yml up -d --build`
4. 将节点小宝映射到 Nginx 暴露端口

## 注意事项

- 上传文件必须写入挂载目录
- 数据库连接继续使用环境变量；邮箱与短信验证码既可在后台“验证码服务”中配置，也可使用环境变量作为回退
- 已有数据库升级时执行 `deploy/sql/init-verification-config-mysql8.sql`，并随日志卷备份 `verification-config.key`
- 启用 GitHub、Gitee、Gmail（Google）或 Linux.Do 登录前执行 `deploy/sql/init-oauth-login-mysql8.sql`，设置 `APP_PUBLIC_BASE_URL`，并按 `docs/oauth-login.md` 在后台填写平台应用凭据
- 已经执行过验证码配置初始化的站点，再执行一次 `deploy/sql/upgrade-verification-pnvs-mysql8.sql` 增加阿里云 PNVS 双模式字段
- 前端生产地址必须通过 Nginx 或环境变量生成
- 首次启用发卡商城前，备份数据库并执行 `deploy/sql/init-shop-mysql8.sql`；详细步骤见 `docs/shop-fakawang-port.md`。
- 商城商品图继续写入统一上传挂载目录，支付与共享货源密钥仅在服务端数据库或 NAS 环境变量中配置。
