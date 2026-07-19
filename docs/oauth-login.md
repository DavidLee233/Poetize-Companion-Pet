# 第三方关联登录

主站登录弹窗支持 GitHub、Gitee、Gmail（Google）和 Linux.Do。已绑定的第三方身份会直接创建本站会话；首次授权必须同时验证邮箱与中国大陆手机号，随后用第三方用户名自动创建本站用户名。若用户名已存在，服务端会追加平台标识和数字，避免覆盖已有账号。

## 数据库升级

已有 MySQL 8 部署先执行：

```bash
mysql -u root -p companion < deploy/sql/init-oauth-login-mysql8.sql
```

数据库备份时必须同时备份日志持久化目录内的 `verification-config.key`。OAuth Client Secret 与验证码服务密钥共用该 AES-GCM 主密钥；丢失密钥后已保存的 Secret 无法恢复。

## 公网地址

在 `deploy/.env` 设置站点对外的 HTTPS 根地址，末尾不要加 `/`：

```dotenv
APP_PUBLIC_BASE_URL=https://your-domain.example.com
```

修改后重建或重启 `server`。后台“第三方登录”会据此生成四个平台各自的回调地址。平台控制台中的回调地址必须与后台显示内容逐字一致。

## 平台配置

1. 在目标平台创建 OAuth/OIDC Web 应用。
2. 将后台卡片里的“平台回调地址”复制到平台控制台。
3. 将平台颁发的 Client ID、Client Secret 填入后台对应卡片。
4. 保存前打开“启用”。启用后主站登录弹窗的图标立即可用。

平台入口和授权范围：

- GitHub：OAuth Apps；范围为 `read:user user:email`。
- Gitee：第三方应用；范围为 `user_info emails`。
- Gmail：在 Google Cloud Console 创建 Web application 类型的 OAuth 2.0 Client；范围为 `openid profile email`。
- Linux.Do：在 Connect.Linux.Do 的“我的应用接入”中申请应用。

Client Secret 只在服务端换取令牌时使用，前端和公开接口不会获得明文。第三方 access token 在读取一次用户资料后立即丢弃，数据库只保存平台、不可变用户 ID、用户名、邮箱和头像快照。

## 回调地址示例

当 `APP_PUBLIC_BASE_URL=https://community.example.com` 时：

```text
https://community.example.com/api/app/auth/oauth/github/callback
https://community.example.com/api/app/auth/oauth/gitee/callback
https://community.example.com/api/app/auth/oauth/google/callback
https://community.example.com/api/app/auth/oauth/linux-do/callback
```

生产环境必须使用 HTTPS。授权状态使用 256 位随机值并只保存 SHA-256 摘要，10 分钟后失效；回调会校验平台、状态和有效期。
