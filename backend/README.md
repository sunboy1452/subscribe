# 悦管家后台 API

Java 21、Spring Boot 4.2.1、Spring Data JPA 与 MySQL。后台默认监听 `8080`，管理端开发服务器会把 `/api` 请求转发到这里。

## 本地启动

首次启动前复制 `.env.example` 为 `.env`，填写本机 MySQL 密码、后台初始账号密码和微信小程序密钥。密码至少 6 位。初始账号会作为“系统用户”写入 `employee_users`。`WX_APP_ID` 应与小程序 `manifest.json` 中的 AppID 相同；`WX_APP_SECRET` 只配置在后端环境变量中，不要写入小程序代码或提交到仓库。

```powershell
Copy-Item .env.example .env
# 编辑 .env，填写 DATABASE_PASSWORD 和 ADMIN_PASSWORD
mvn spring-boot:run
```

在 `backend` 目录运行以上命令。默认连接本机 `127.0.0.1:3306` 的 `yueguanji` 数据库，并在账号具备建库权限时自动创建数据库；JPA 首次启动会建立所需表。也可先执行 `sql/001-create-database.sql` 手动建库。如需更换端口、数据库地址或允许访问的管理端地址，可设置 `PORT`、`DATABASE_URL`、`DATABASE_USERNAME`、`DATABASE_PASSWORD`、`CORS_ALLOWED_ORIGINS`。

`.env` 已加入忽略规则，不要把密码提交到代码库。既有 `admin_accounts` 账号会在启动时迁移到 `employee_users`，登录与用户管理共用该表；旧表保留作迁移来源。普通用户不能登录后台。系统用户、订餐商户和预约商户必须配置后台账号、至少 6 位密码且账号处于启用状态才能登录。会话令牌以哈希形式保存在数据库，退出或过期后失效。

## API

所有成功响应使用 `{ "data": ... }`。除健康检查和登录外，接口需要 `Authorization: Bearer <token>`。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| `GET` | `/api/health` | 服务状态 |
| `POST` | `/api/auth/login` | 后台账号密码登录 |
| `GET` | `/api/auth/me` | 查询当前登录用户 |
| `POST` | `/api/auth/logout` | 撤销当前会话 |
| `POST` | `/api/mini/auth/wechat` | 使用 `wx.login` 返回的临时 code 按 OpenID 登录；首次登录时自动创建普通用户 |
| `POST` | `/api/mini/auth/phone` | 登录后使用微信手机号授权凭证更新当前用户手机号 |
| `GET` | `/api/mini/users/me` | 使用小程序会话查询当前用户资料 |
| `GET` | `/api/mini/products` | 查询所有已上架菜品，供小程序浏览 |
| `GET` | `/api/mini/product-types` | 查询菜品分类及分类图片，供小程序显示菜品图片 |
| `POST` | `/api/mini/auth/logout` | 撤销小程序会话 |
| `GET` | `/api/users` | 搜索及分页查询用户 |
| `GET` | `/api/users/{id}` | 查询用户 |
| `POST` | `/api/users` | 新增用户 |
| `PUT` | `/api/users/{id}` | 修改姓名、电话、类型和后台登录信息 |
| `PATCH` | `/api/users/{id}/status` | 启用或停用用户 |
| `DELETE` | `/api/users/{id}` | 删除用户 |
| `GET` | `/api/announcements` | 分页查询公告，支持 `keyword`、`type`、`status`、`page`、`pageSize` 筛选 |
| `GET` | `/api/announcements/{id}` | 查询公告详情（包含内容） |
| `POST` | `/api/announcements` | 新增公告，传入标题、类型、内容和状态 |
| `PUT` | `/api/announcements/{id}` | 修改公告标题、类型、内容和状态 |
| `PATCH` | `/api/announcements/{id}/status` | 发布或下线公告 |
| `DELETE` | `/api/announcements/{id}` | 删除公告 |

公告类型支持“食堂公告”“菜单通知”和“意见征集”；状态使用 `DRAFT`、`PUBLISHED`、`OFFLINE`。公告内容为必填，最多 20000 个字符。公告列表默认按创建时间倒序，单页最多返回 100 条。

用户列表支持 `keyword`、`status=enabled|disabled`、`userType`、`page`、`pageSize` 参数。用户类型可选“普通用户”“系统用户”“订餐商户”或“预约商户”。用户编号由后端自动生成；用户资料包含用户名称、真实姓名、头像地址、性别、邮箱和微信号。普通用户的后台登录账号和密码会被清空。密码以 BCrypt 哈希保存。

本地新数据库会载入管理端原有的五条演示用户记录，类型为“普通用户”。现有用户在新增用户类型后也会默认归为“普通用户”。微信登录以服务端换取的 OpenID 关联 `employee_users`，新账号自动加入用户管理并标为“普通用户”；手机号在登录后通过单独的微信授权接口保存，不作为 OpenID 账号匹配条件。会话令牌只返回给小程序，数据库保存令牌哈希。短信登录尚未配置短信服务。

小程序本地开发可在 `mini-program/.env` 中设置 `VITE_API_BASE_URL=http://localhost:8080`。真机和上线环境需要改成可从微信客户端访问的 HTTPS API 域名，并在微信公众平台配置 request 与 downloadFile 合法域名；菜品图片由 `<image>` 组件单独下载，也需要允许图片接口域名。
