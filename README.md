# 树融创新统一登录接口接入文档

> **版本**: v2.0  
> **最后更新**: 2026-06-27  
> **适用对象**: 树融创新旗下各软件、网站、移动端H5  

---

## 目录

1. [系统概述](#1-系统概述)
2. [登录流程](#2-登录流程)
3. [快速开始](#3-快速开始)
4. [接口规范](#4-接口规范)
   - [4.1 创建登录二维码](#41-创建登录二维码)
   - [4.2 查询登录状态](#42-查询登录状态)
   - [4.3 验证码登录](#43-验证码登录)
   - [4.4 WebSocket 实时推送](#44-websocket-实时推送)
5. [接入方字段说明](#5-接入方字段说明)
6. [JWT Token 规范](#6-jwt-token-规范)
7. [前端接入示例](#7-前端接入示例)
8. [错误码参考](#8-错误码参考)
9. [部署说明](#9-部署说明)
10. [配置参考](#10-配置参考)

---

## 1. 系统概述

树融创新统一登录系统基于**微信公众号扫码关注**实现身份认证。用户扫码关注公众号后，系统下发 4 位数字验证码，验证通过即完成登录。

### 核心特性

| 特性 | 说明 |
|------|------|
| **统一入口** | 所有旗下产品共用同一套登录服务 |
| **轻量化** | 无需 Docker，JDK 21 + Node.js 20 + MySQL + Redis 即可运行 |
| **安全性** | redirectUri 白名单、clientId 校验、JWT 签名 |
| **接入方隔离** | 通过 `clientId` 区分不同系统，支持独立回跳和状态透传 |
| **实时推送** | WebSocket 即时通知扫码/登录状态变更 |

### 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3 + Java 21 + MyBatis Plus |
| 前端 | Vue 3 + Vite + Element Plus |
| 数据库 | MySQL 8 |
| 缓存 | Redis 7 |
| 认证 | JWT (HMAC-SHA256) |
| 实时通信 | WebSocket (STOMP-free, 原生) |

---

## 2. 登录流程

```mermaid
sequenceDiagram
    participant 用户浏览器
    participant 旗下系统前端
    participant 统一登录后端
    participant 微信公众号
    participant 用户微信

    旗下系统前端->>统一登录后端: POST /api/login/create {clientId, redirectUri, state}
    统一登录后端->>微信公众号: 生成带参数二维码
    统一登录后端-->>旗下系统前端: {sessionId, qrCodeUrl}
    旗下系统前端-->>用户浏览器: 展示二维码

    用户微信->>微信公众号: 扫码 / 关注
    微信公众号->>统一登录后端: POST /wechat/callback (subscribe/SCAN事件)
    统一登录后端->>微信公众号: 客服消息发送4位验证码
    微信公众号-->>用户微信: 推送验证码
    统一登录后端-->>用户浏览器: WebSocket推送 SCANNED

    用户浏览器->>统一登录后端: POST /api/login/verify {sessionId, code}
    统一登录后端-->>用户浏览器: {success:true, token:"xxx", clientId, redirectUri, state}
    用户浏览器->>旗下系统前端: 回跳 redirectUri?token=xxx&state=xxx
```

### 状态机

```
WAIT_SCAN ──(扫码)──▶ SCANNED ──(验证码正确)──▶ LOGIN_SUCCESS
    |                     |                          |
    └──(超时)──▶ EXPIRED  └──(超时/错误次数超标)──▶ EXPIRED
```

---

## 3. 快速开始

### 3.1 Windows 开发环境

**前置依赖**:
- JDK 21+
- Maven 3.9+
- Node.js 20+
- MySQL 8 (运行中)
- Redis 7 (运行中)

```bash
# 1. 初始化数据库
mysql -u root -p < sql/init.sql

# 2. 配置环境变量
copy .env.example .env
# 编辑 .env 填入本地 MySQL/Redis 连接信息

# 3. 一键启动
scripts/start-dev.bat

# 4. 停止
scripts/stop-dev.bat
```

启动后访问 `http://localhost:5173`，勾选模拟扫码即可本地联调。

### 3.2 Linux 生产环境

```bash
# 1. 配置
cp .env.example .env
vi .env   # 填入生产环境数据库、公众号、域名

# 2. 启动
chmod +x scripts/*.sh
./scripts/start.sh

# 3. 停止
./scripts/stop.sh
```

生产环境必须：
- `WECHAT_MOCK_MODE=false`
- `CORS_ALLOWED_ORIGINS` 仅包含正式域名
- `INTEGRATION_ALLOWED_REDIRECT_HOSTS` 仅包含树融创新正式域名
- 使用 Nginx 反向代理（生产建议配 HTTPS）

---

## 4. 接口规范

### 通用说明

- **Base URL**: `http://localhost:8080` (开发) / `https://login.shurong.cn` (生产示例)
- **Content-Type**: `application/json; charset=utf-8`
- **字符编码**: UTF-8

---

### 4.1 创建登录二维码

```
POST /api/login/create
```

#### 请求体

| 字段 | 类型 | 必填 | 最大长度 | 说明 |
|------|------|------|----------|------|
| `clientId` | string | 否 | 64 | 接入方应用标识，未传使用默认值 `shurong-web` |
| `redirectUri` | string | 否 | 512 | 登录成功后的回调地址，支持 HTTP/HTTPS，host 须在白名单内 |
| `state` | string | 否 | 256 | 透传状态值，登录成功时原样返回 |

#### 请求示例

```json
{
  "clientId": "shurong-crm",
  "redirectUri": "https://crm.shurong.cn/auth/callback",
  "state": "page%3Dorders%26id%3D9527"
}
```

#### 响应体

| 字段 | 类型 | 说明 |
|------|------|------|
| `sessionId` | string | 登录会话 ID，后续接口需要 |
| `qrCodeUrl` | string | 微信公众号二维码图片地址 |
| `clientId` | string | 实际生效的接入方标识 |
| `redirectUri` | string \| null | 登录成功后的回跳地址 |
| `state` | string \| null | 接入方透传状态 |

#### 响应示例

```json
{
  "sessionId": "a1b2c3d4e5f67890abcdef1234567890",
  "qrCodeUrl": "https://mp.weixin.qq.com/cgi-bin/showqrcode?ticket=gQH47joAAAAAAAAA...",
  "clientId": "shurong-crm",
  "redirectUri": "https://crm.shurong.cn/auth/callback",
  "state": "page%3Dorders%26id%3D9527"
}
```

---

### 4.2 查询登录状态

```
GET /api/login/status/{sessionId}
```

#### 路径参数

| 参数 | 类型 | 说明 |
|------|------|------|
| `sessionId` | string | 由创建接口返回的会话 ID |

#### 响应体

| 字段 | 类型 | 说明 |
|------|------|------|
| `status` | string | `WAIT_SCAN` / `SCANNED` / `LOGIN_SUCCESS` / `EXPIRED` |
| `token` | string \| null | 登录成功时返回 JWT，其他状态为 null |
| `clientId` | string \| null | 接入方应用标识 |
| `redirectUri` | string \| null | 回跳地址 |
| `state` | string \| null | 透传状态 |

#### 响应示例 (等待扫码)

```json
{
  "status": "WAIT_SCAN",
  "token": null,
  "clientId": "shurong-crm",
  "redirectUri": "https://crm.shurong.cn/auth/callback",
  "state": "page%3Dorders%26id%3D9527"
}
```

#### 响应示例 (登录成功)

```json
{
  "status": "LOGIN_SUCCESS",
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJvV3BGc3d...",
  "clientId": "shurong-crm",
  "redirectUri": "https://crm.shurong.cn/auth/callback",
  "state": "page%3Dorders%26id%3D9527"
}
```

> **轮询建议**: 每隔 2.5 秒轮询一次，收到 `LOGIN_SUCCESS` 或 `EXPIRED` 后停止。

---

### 4.3 验证码登录

```
POST /api/login/verify
```

#### 请求体

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `sessionId` | string | 是 | 登录会话 ID |
| `code` | string | 是 | 用户在公众号收到的 4 位数字验证码 |

#### 请求示例

```json
{
  "sessionId": "a1b2c3d4e5f67890abcdef1234567890",
  "code": "4837"
}
```

#### 响应体

| 字段 | 类型 | 说明 |
|------|------|------|
| `success` | boolean | 是否登录成功 |
| `token` | string | JWT Token |
| `clientId` | string \| null | 接入方应用标识 |
| `redirectUri` | string \| null | 回跳地址 |
| `state` | string \| null | 透传状态 |

#### 响应示例

```json
{
  "success": true,
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJvV3BGc3d...",
  "clientId": "shurong-crm",
  "redirectUri": "https://crm.shurong.cn/auth/callback",
  "state": "page%3Dorders%26id%3D9527"
}
```

#### 验证码规则

- 4 位纯数字，60 秒有效期
- 最多尝试 5 次，超限后会话自动失效
- 错误时返回剩余尝试次数

```json
// 错误响应 (HTTP 400)
{
  "code": 400,
  "message": "验证码错误，还可尝试 3 次"
}
```

---

### 4.4 WebSocket 实时推送

```
ws://login.shurong.cn/ws/login?sessionId={sessionId}
```

#### 连接参数

| 参数 | 说明 |
|------|------|
| `sessionId` | 登录会话 ID (URL query) |

#### 推送消息格式

与 [4.2 查询登录状态](#42-查询登录状态) 响应体格式一致：

```json
{"status":"WAIT_SCAN","token":null,"clientId":"shurong-crm","redirectUri":"...","state":"..."}
{"status":"SCANNED","token":null,"clientId":"shurong-crm","redirectUri":"...","state":"..."}
{"status":"LOGIN_SUCCESS","token":"eyJ...","clientId":"shurong-crm","redirectUri":"...","state":"..."}
{"status":"EXPIRED","token":null,"clientId":"shurong-crm","redirectUri":"...","state":"..."}
```

> **建议**: WebSocket 作为主要状态通道，HTTP 轮询作为降级兜底。两者并行使用即可。

---

## 5. 接入方字段说明

旗下各系统接入时需向管理员申请 `clientId`，并配置对应的 `redirectUri` 白名单。

### clientId (应用标识)

| 应用 | clientId | 说明 |
|------|----------|------|
| 树融官网 | `shurong-web` | 默认值，未传时使用 |
| 树融 CRM | `shurong-crm` | 客户管理系统 |
| 树融 App | `shurong-app` | 移动端 H5 |
| ... | 按需申请 | 联系管理员新增 |

### redirectUri (回跳地址)

- 仅允许 `http://` 或 `https://` 协议
- Host 必须在 `INTEGRATION_ALLOWED_REDIRECT_HOSTS` 白名单中
- 登录成功后，系统会将 `token` 和 `state` 追加到该 URL：

```
{redirectUri}?token={jwt}&state={state}
```

### state (透传状态)

- 用于接入方维护登录前上下文（如：来源页面路径、业务参数）
- 建议 URL Encode 后传入
- 系统不做任何解析，登录成功后原样返回

---

## 6. JWT Token 规范

### Token 结构

```
Header.Payload.Signature
```

- **算法**: HMAC-SHA256 (HS256)
- **有效期**: 默认 24 小时 (86400 秒)

### Payload 字段

| 字段 | 说明 |
|------|------|
| `sub` | 微信用户 openid |
| `sessionId` | 本次登录会话 ID |
| `clientId` | 接入方应用标识 |
| `iat` | 签发时间 (Unix timestamp) |
| `exp` | 过期时间 (Unix timestamp) |

### 接入方验证 Token

```java
// 示例：验证 token 是否签发给自己的 clientId
Claims claims = Jwts.parser()
    .verifyWith(secretKey)
    .build()
    .parseSignedClaims(token)
    .getPayload();

String clientId = claims.get("clientId", String.class);
if (!"shurong-crm".equals(clientId)) {
    throw new SecurityException("Token not issued for this client");
}
```

> **安全建议**: 接入方服务端必须验证 Token 中的 `clientId` 是否匹配自身标识，防止跨应用 token 滥用。

---

## 7. 前端接入示例

### 方式一：跳转到统一登录页 (推荐)

```html
<!-- 旗下系统任意页面，放置"微信登录"按钮 -->
<a href="https://login.shurong.cn/?clientId=shurong-crm&redirectUri=https://crm.shurong.cn/auth/callback&state=page%3Ddashboard">
  微信扫码登录
</a>
```

用户在统一登录页完成扫码验证后，浏览器自动回跳到 `redirectUri` 并携带 token。

### 方式二：iframe 嵌入

```html
<iframe
  src="https://login.shurong.cn/?clientId=shurong-crm&redirectUri=https://crm.shurong.cn/auth/callback&state=..."
  style="width:400px;height:500px;border:none;"
></iframe>

<script>
// 监听 iframe 登录成功回跳
window.addEventListener('message', (event) => {
  if (event.origin === 'https://login.shurong.cn' && event.data.token) {
    localStorage.setItem('jwt_token', event.data.token);
    // 继续业务逻辑
  }
});
</script>
```

### 方式三：直接调用 API

```typescript
// 1. 创建二维码
const { sessionId, qrCodeUrl } = await fetch('/api/login/create', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({
    clientId: 'shurong-crm',
    redirectUri: 'https://crm.shurong.cn/auth/callback',
    state: 'page=dashboard'
  })
}).then(r => r.json());

// 2. 展示二维码 + 轮询状态
const poll = setInterval(async () => {
  const { status, token, clientId, redirectUri, state } = await fetch(`/api/login/status/${sessionId}`).then(r => r.json());
  if (status === 'LOGIN_SUCCESS') {
    clearInterval(poll);
    // 3. 回跳到旗下系统
    window.location.href = `${redirectUri}?token=${token}&state=${state}`;
  }
  if (status === 'EXPIRED') {
    clearInterval(poll);
    alert('二维码已过期，请刷新');
  }
}, 2500);
```

---

## 8. 错误码参考

| HTTP 状态码 | message | 说明 |
|-------------|---------|------|
| 400 | `clientId 长度不能超过64` | 参数校验失败 |
| 400 | `redirectUri 长度不能超过512` | 参数校验失败 |
| 400 | `state 长度不能超过256` | 参数校验失败 |
| 400 | `验证码错误，还可尝试 N 次` | 验证码不匹配 |
| 400 | `验证码错误次数过多，请刷新二维码后重试` | 超过最大尝试次数 |
| 400 | `验证码已过期，请刷新二维码后重试` | 会话超时 |
| 400 | `请先使用微信扫码关注公众号` | 状态顺序错误 |
| 400 | `当前二维码已被使用，请刷新后重试` | 并发冲突 |
| 400 | `redirectUri 不在允许的回跳域名白名单中` | 安全拦截 |
| 403 | `clientId 未授权接入` | 应用未注册 |
| 403 | `真实微信模式下不能使用模拟扫码` | 模拟接口禁用 |
| 500 | `推送登录状态失败` | 服务端内部错误 |

---

## 9. 部署说明

### 9.1 架构图

```
                              ┌─────────────────┐
                              │   微信公众号平台   │
                              │  (回调 + 客服消息) │
                              └────────┬────────┘
                                       │
  ┌──────────┐    HTTPS     ┌──────────▼──────────┐
  │ 用户浏览器 │◄───────────▶│   Nginx (反向代理)    │
  └──────────┘              └──────────┬──────────┘
                                       │
                    ┌──────────────────┼──────────────────┐
                    │                  │                  │
              ┌─────▼─────┐    ┌──────▼──────┐    ┌──────▼──────┐
              │  前端静态页  │    │ Spring Boot │    │  WebSocket  │
              │  (Nginx)   │    │   :8080     │    │   :8080     │
              └───────────┘    └──────┬──────┘    └─────────────┘
                                      │
                           ┌──────────┼──────────┐
                     ┌─────▼─────┐    │    ┌─────▼─────┐
                     │   MySQL 8  │    │    │  Redis 7  │
                     │   :3306   │    │    │   :6379   │
                     └───────────┘    │    └───────────┘
                                      │
                           树融创新内部网络
```

### 9.2 环境要求

| 组件 | Windows 开发 | Linux 生产 |
|------|-------------|-----------|
| JDK | 21+ | 21+ |
| Maven | 3.9+ | 3.9+ |
| Node.js | 20+ | 20+ (仅构建) |
| MySQL | 8.0 | 8.0 |
| Redis | 7.0+ | 7.0+ |

### 9.3 部署步骤 (Linux)

```bash
# 1. 安装依赖
apt install -y openjdk-21-jdk maven mysql-server redis-server nginx

# 2. 初始化数据库
mysql -u root -p < sql/init.sql

# 3. 配置环境
cp .env.example .env
vi .env  # 修改数据库密码、JWT密钥、公众号配置

# 4. 构建并启动
./scripts/start.sh

# 5. 配置 Nginx (参考 nginx/wechat-login.conf)
# 6. （建议）配置 HTTPS 证书 (Let's Encrypt / 商业证书)
```

### 9.4 安全清单

- [ ] `JWT_SECRET` 已更换为强随机字符串（至少 32 字节）
- [ ] `WECHAT_MOCK_MODE=false`
- [ ] `INTEGRATION_ALLOWED_REDIRECT_HOSTS` 仅包含树融创新正式域名
- [ ] （建议）Nginx 已配置 HTTPS
- [ ] MySQL/Redis 密码为强密码
- [ ] 公众号服务器地址已配置为 `https://login.shurong.cn/wechat/callback`
- [ ] 防火墙仅开放 80/443 端口

---

## 10. 配置参考

### 完整环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `SERVER_PORT` | `8080` | 后端服务端口 |
| `APP_PUBLIC_BASE_URL` | `http://localhost:8080` | 对外服务地址 |
| `MYSQL_URL` | `jdbc:mysql://localhost:3306/wechat_login?...` | 数据库连接 |
| `MYSQL_USERNAME` | `wechat` | 数据库用户名 |
| `MYSQL_PASSWORD` | `wechat_password` | 数据库密码 |
| `REDIS_HOST` | `localhost` | Redis 地址 |
| `REDIS_PORT` | `6379` | Redis 端口 |
| `REDIS_PASSWORD` | (空) | Redis 密码 |
| `JWT_SECRET` | — | **必改**: JWT 签名密钥 |
| `JWT_EXPIRATION_SECONDS` | `86400` | Token 有效期 (秒) |
| `INTEGRATION_DEFAULT_CLIENT_ID` | `shurong-web` | 默认接入方标识 |
| `INTEGRATION_ALLOWED_CLIENT_IDS` | `shurong-web` | 允许的 clientId 列表 (逗号分隔) |
| `INTEGRATION_ALLOWED_REDIRECT_HOSTS` | `localhost,127.0.0.1` | redirectUri 域名白名单 |
| `WECHAT_APP_ID` | — | **必填**: 公众号 AppId |
| `WECHAT_APP_SECRET` | — | **必填**: 公众号 AppSecret |
| `WECHAT_TOKEN` | — | **必填**: 回调 Token |
| `WECHAT_MOCK_MODE` | `true` | 模拟模式 (开发=true, 生产=false) |
| `WECHAT_QR_EXPIRE_SECONDS` | `60` | 二维码有效期 |
| `LOGIN_CODE_EXPIRE_SECONDS` | `60` | 验证码有效期 |
| `LOGIN_MAX_VERIFY_ATTEMPTS` | `5` | 最大验证尝试次数 |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | CORS 允许来源 |

---

> **技术支持**: 联系树融创新技术部  
> **微信公众号配置指南**: 参见 `docs/wechat-platform.md`  
> **部署详细说明**: 参见 `docs/deployment.md`
