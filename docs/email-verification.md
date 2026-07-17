# 邮箱验证码配置

验证码邮件通过标准 SMTP 投递，收件地址支持 QQ 邮箱、Outlook、Gmail 以及其他符合邮箱格式的地址。收件邮箱不需要分别配置 SMTP；当前正式环境使用 QQ 邮箱统一发件。生产环境必须关闭调试验证码，并通过环境变量注入发件账号与授权码。

## QQ 邮箱发件

```env
APP_VERIFICATION_DEBUG_MODE=false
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
APP_VERIFICATION_DEBUG_MODE=false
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
APP_VERIFICATION_DEBUG_MODE=false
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
