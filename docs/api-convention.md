# API Convention

## 基础路径

- 前台接口: `/api/app/**`
- 后台接口: `/api/admin/**`
- 健康检查: `/api/system/health`

## 响应结构

```json
{
  "code": 0,
  "message": "OK",
  "data": {}
}
```

## 认证约定

- 使用 Bearer Token
- 后续扩展 Refresh Token
- 会员、管理员权限均以后端鉴权为准

## 分页约定

请求参数：

- `page`
- `size`
- `sort`
- `order`

## 文档同步要求

接口新增或变更后，必须同步更新 `shared/openapi/openapi.yaml`。
