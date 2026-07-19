# 发卡商城迁移说明

## 来源与边界

商城业务模型依据 `G:\fakawang`（异次元店铺）的 MIT 许可代码迁移，保留其业务含义，不在生产环境继续运行 PHP。正式实现统一使用本仓库的 Spring Boot、Vue 3、MySQL 8、现有 Bearer Token 和 `app_user`。

原项目著作权与 MIT 许可信息见 `G:\fakawang\LICENSE`；本仓库对迁移部分保留来源说明。开设公开数字商品交易服务前，部署者仍需自行确认经营、支付、备案、税务及所售商品合规性。

## 功能映射

| 原功能 | 新模块 |
| --- | --- |
| 首页、分类、商品详情 | `/shop` 与 `/api/app/shop/storefront` |
| 游客购买、会员购买、联系方式、查询密码 | `shop_order` 与订单创建/查询接口 |
| 自动发卡、手动发货、插件发货、预选卡密 | `shop_product.delivery_way`、`shop_card`、后台订单发货 |
| 会员价、等级价、批发、秒杀、限购、自定义控件 | `shop_product` 对应价格、时间、数量及 JSON 配置字段；后端最终校验 |
| 优惠券、使用寿命、商品/分类范围 | `shop_coupon` |
| 余额、硬币、积分、账单、充值、提现 | `shop_account`、`shop_bill`、`shop_recharge`、`shop_cash` |
| 商户等级、分站、独立域名、供货权限 | `shop_business_level`、`shop_business` |
| 三级分销 | `shop_account.parent_user_id`、订单推广人及三档返利设置 |
| 共享店铺/远程供货 | `shop_shared_store` 与商品共享字段 |
| 支付插件 | `shop_payment_method.handler` 与 `plugin_config`；密钥只存服务端 |
| 后台操作记录 | `shop_admin_log` |

## 数据库升级

升级已有数据库前先执行备份，然后运行：

```powershell
$env:MYSQL_PWD = "你的数据库密码"
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" --default-character-set=utf8mb4 -h 127.0.0.1 -u root companion -e "source G:/Poetize-Companion-Pet/deploy/sql/init-shop-mysql8.sql"
```

如果商城表已经存在，再执行增量脚本以加入三种支付入口、支付结果通知和邮件发件箱：

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" --default-character-set=utf8mb4 -h 127.0.0.1 -u root companion -e "source G:/Poetize-Companion-Pet/deploy/sql/upgrade-shop-payment-notice-mysql8.sql"
```

不要通过 PowerShell 的 `Get-Content | mysql` 管道导入包含中文的 SQL；Windows 管道编码可能把中文永久写成问号。NAS 环境可在 MySQL 客户端中使用 `source`，或将文件以只读方式挂载后执行。

## 管理顺序

1. 后台进入“发卡商城”，先建立分类；分类图标直接上传 JPG、PNG、GIF 或 WebP 图片。
2. 建立商品并选择自动、手动或插件发货。
3. 自动发货商品通过“卡密”页批量导入，格式为 `卡号----密码` 或每行一条独立密钥。
4. 在“支付”中启用商品支付方式并填写服务端插件配置。
5. 上架商品后在主站 `/shop` 完成真实下单和订单查询测试。

易支付、支付宝、微信三个入口都使用易支付兼容协议，`handler` 填写 `EPAY`。各入口的 `plugin_config` 分别配置支付渠道，示例：

```json
{
  "gateway": "https://pay.example.com",
  "pid": "你的商户ID",
  "key": "你的商户密钥",
  "type": "alipay"
}
```

- 易支付入口：`type` 使用服务商支持的默认渠道代码。
- 支付宝入口：`type` 填写 `alipay`。
- 微信入口：`type` 填写 `wxpay`。
- `gateway` 填易支付服务商网关根地址，系统会跳转到其 `/submit.php` 支付页。
- `pid` 和 `key` 必须来自支付服务商后台，不能使用示例值。

用户必须登录并填写有效邮箱后才能下单。支付平台异步回调验签成功后，系统自动发放卡密，并把订单号、商品、金额、支付方式、支付时间和卡密同时写入“互动消息”与邮件发件箱。邮件由后台“验证码服务配置”中的 SMTP 邮箱配置发送；发送失败会自动重试，且不会重复创建同一订单的通知。

系统按易支付字段排序后使用 MD5 验签，同时核对商户 ID、`TRADE_SUCCESS`、订单号和精确金额；重复通知采用订单状态实现幂等。未支付订单 15 分钟过期，下一次访问商城或下单时会释放锁定卡密与优惠券。

支付异步通知必须以支付平台服务端签名为准，不允许前端直接把订单改成已支付。支付密钥、共享店铺 App Key、短信及邮件密钥不得进入前端构建产物或 Git。
