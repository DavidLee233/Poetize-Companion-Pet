# Poetize 数据迁移说明

## 迁移范围

- 用户：`poetize_legacy.user -> companion.app_user`
- 分类：`poetize_legacy.sort -> companion.article_sort`
- 标签：`poetize_legacy.label -> companion.article_label`
- 文章：`poetize_legacy.article -> companion.blog_article`
- 评论：`poetize_legacy.comment -> companion.article_comment`

## 当前迁移策略

- 保留旧库主键，便于文章与评论关系稳定迁移
- 只迁移 `deleted = 0` 的文章
- 只迁移 `type = 'article'` 的评论
- 旧库 32 位 MD5 密码原样写入 `password_hash`
- 新后端登录兼容旧 MD5，并在首次登录成功后自动升级为 BCrypt
- 全程使用 `utf8mb4`，避免中文乱码

## 文件位置

- 初始化 SQL：`deploy/sql/init-companion-mysql8.sql`
- 迁移 SQL：`deploy/sql/migrate-poetize-to-companion.sql`
- 一键迁移脚本：`scripts/migrate-poetize-to-companion.cmd`
- 推荐迁移脚本：`scripts/migrate-poetize-to-companion.ps1`

## 默认数据库参数

- Host：`127.0.0.1`
- Port：`3306`
- User：`root`
- Database：
  - 源库：`poetize_legacy`
  - 目标库：`companion`

## 执行方式

```cmd
G:\Poetize-Companion-Pet\scripts\migrate-poetize-to-companion.cmd
```

更推荐直接执行 PowerShell 版：

```powershell
G:\Poetize-Companion-Pet\scripts\migrate-poetize-to-companion.ps1
```

如果你要覆盖默认 MySQL 参数，可以先设置环境变量：

```cmd
set MYSQL_HOST=127.0.0.1
set MYSQL_PORT=3306
set MYSQL_USER=root
set MYSQL_PASSWORD=123456
G:\Poetize-Companion-Pet\scripts\migrate-poetize-to-companion.cmd
```
