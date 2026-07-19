# 邮箱与短信验证码配置

管理员登录后台后，可在“验证码服务”菜单中配置邮箱 SMTP 和短信 Webhook，并分别发送测试验证码。授权码和 Token 使用服务器本地 AES-GCM 密钥加密入库，管理接口不会返回明文；输入框留空会保留原密钥。

已有部署先执行 `deploy/sql/init-verification-config-mysql8.sql`。保存后配置立即生效，无需重启服务。环境变量仍作为兼容回退方案；数据库中启用的后台配置优先级更高。

短信服务通过 HTTPS Webhook 对接任意实际短信供应商或企业短信网关。系统向 Webhook 发送 JSON：`phoneNumber`、`code`、`scene`，配置 Token 时同时发送 `Authorization: Bearer <Token>` 请求头。

验证码只通过真实通道发送，不在网页或接口中回显。登录、注册、找回密码和后台测试都会先写入持久化发送队列并立即返回，后台通常在 0.5 秒内开始投递；临时网络失败最多自动重试 3 次，服务重启不会丢失待发送任务。

## 短信服务商接入

短信配置支持两种模式：阿里云号码认证服务 PNVS 的“短信认证”，以及通用 Webhook。没有企业资质的个人开发者应选择阿里云 PNVS，它使用系统赠送签名与模板，无需自行申请资质、签名或模板。

### 阿里云 PNVS

1. 使用个人实名认证账号开通“号码认证服务 → 短信认证”。
2. 在短信认证参数配置中选择当前可用的系统赠送签名和配套模板。
3. 创建 RAM 子用户，仅授予 `dypns:SendSmsVerifyCode` 权限并生成 AccessKey。
4. 后台选择“阿里云短信认证 PNVS”，填写 RAM AccessKey ID、Secret、系统签名名称和模板 CODE。
5. 保存并启用短信通道，再发送测试短信。

项目通过 `SendSmsVerifyCode` 传入本站生成的六位验证码，参数固定为有效期 300 秒、间隔 60 秒、覆盖旧验证码并开启阿里云失败换路重试。AccessKey Secret 加密入库且不会通过管理接口回传。

### 通用 Webhook

Webhook 模式用于腾讯云、其他供应商或自建短信网关。适配器接收本项目的 `phoneNumber`、`code`、`scene`，再使用服务商 SDK 调用真实短信 API：

1. 完成腾讯云实名认证并开通短信服务。
2. 创建短信实名资质，申请国内短信签名并等待运营商报备。
3. 创建“验证码”正文模板，例如 `您的验证码是：{1}，5分钟内有效。`。
4. 创建短信应用并保存 `SdkAppId`、签名内容和模板 ID。
5. 创建仅具有短信发送权限的子账号密钥，不要使用主账号永久密钥。
6. 部署短信适配器，将服务商密钥、`SdkAppId`、签名和模板 ID 放在适配器环境变量中。
7. 把适配器 HTTPS 地址填入后台“短信 Webhook 地址”，把双方约定的随机长 Token 填入 Bearer Token。
8. 保存配置、启用短信通道，然后用“发送测试短信”验证三网手机号。

不能把腾讯云 `SecretId`、`SecretKey` 或云 API 地址直接填入 Webhook 输入框，必须先部署适配器。云密钥不得保存在主站前端代码中。

## QQ 邮箱发件

```env
APP_VERIFICATION_EMAIL_ENABLED=true
APP_VERIFICATION_EMAIL_FROM=your-account@qq.com
SPRING_MAIL_HOST=smtp.qq.com
SPRING_MAIL_PORT=465
SPRING_MAIL_USERNAME=your-account@qq.com
SPRING_MAIL_PASSWORD=your-qq-smtp-authorization-code
SPRING_MAIL_SMTP_AUTH=true
SPRING_MAIL_SMTP_SSL_ENABLE=true
SPRING_MAIL_SMTP_STARTTLS_ENABLE=false
SPRING_MAIL_SMTP_STARTTLS_REQUIRED=false
```

## Outlook 发件（可选）

Outlook 收取验证码不需要本节配置。Microsoft 当前推荐 OAuth2/Modern Auth；以下参数仅适用于管理员仍允许 SMTP AUTH 的账号或租户，不能使用时应接入 Microsoft OAuth2，不要退回到硬编码网页登录密码。

```env
APP_VERIFICATION_EMAIL_ENABLED=true
APP_VERIFICATION_EMAIL_FROM=your-account@outlook.com
SPRING_MAIL_HOST=smtp-mail.outlook.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=your-account@outlook.com
SPRING_MAIL_PASSWORD=your-outlook-app-password
SPRING_MAIL_SMTP_AUTH=true
SPRING_MAIL_SMTP_SSL_ENABLE=false
SPRING_MAIL_SMTP_STARTTLS_ENABLE=true
SPRING_MAIL_SMTP_STARTTLS_REQUIRED=true
```

## Gmail 发件

```env
APP_VERIFICATION_EMAIL_ENABLED=true
APP_VERIFICATION_EMAIL_FROM=your-account@gmail.com
SPRING_MAIL_HOST=smtp.gmail.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=your-account@gmail.com
SPRING_MAIL_PASSWORD=your-google-app-password
SPRING_MAIL_SMTP_AUTH=true
SPRING_MAIL_SMTP_SSL_ENABLE=false
SPRING_MAIL_SMTP_STARTTLS_ENABLE=true
SPRING_MAIL_SMTP_STARTTLS_REQUIRED=true
```

不要使用邮箱网页登录密码代替授权码或应用专用密码。包含真实凭据的 `.env` 文件不得提交到 GitHub。

`verification-config.key` 位于服务日志持久化目录。迁移或恢复数据库时必须同时备份该文件，否则已加密的 SMTP 授权码和短信 Token 无法解密。
