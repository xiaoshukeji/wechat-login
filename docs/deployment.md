# 部署说明

## 本地开发启动

### Windows

```bash
# 1. 确保 MySQL 8 + Redis 7 已运行
# 2. 初始化数据库
mysql -u root -p < sql/init.sql

# 3. 配置
copy .env.example .env
# 编辑 .env 填入本地连接信息

# 4. 一键启动
scripts\start-dev.bat

# 5. 停止
scripts\stop-dev.bat
```

本地默认可把 `WECHAT_MOCK_MODE=true` 用于联调。前端访问 `http://localhost:5173`，后端接口在 `http://localhost:8080`。

### Linux

```bash
cp .env.example .env
vi .env   # 填入生产配置

chmod +x scripts/*.sh
./scripts/start.sh   # 构建 + 启动
./scripts/stop.sh    # 停止
```

## 生产部署要点

1. 域名必须启用 HTTPS，微信回调 URL 使用 `https://你的域名/wechat/callback`。
2. `.env` 中设置 `WECHAT_MOCK_MODE=false`。
3. 设置强随机 `JWT_SECRET`，长度不少于 32 字节。
4. MySQL 和 Redis 不建议暴露公网端口。
5. 使用 `nginx/wechat-login.conf` 反向代理 `/api`、`/wechat` 和 `/ws`。

## HTTPS 证书

可使用云厂商证书或 Certbot。证书路径写入 Nginx：

```nginx
ssl_certificate /etc/nginx/ssl/login.example.com.pem;
ssl_certificate_key /etc/nginx/ssl/login.example.com.key;
```
