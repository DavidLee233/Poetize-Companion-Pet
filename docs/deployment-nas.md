# NAS Deployment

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
- 邮件、短信、数据库连接全部使用环境变量
- 前端生产地址必须通过 Nginx 或环境变量生成
