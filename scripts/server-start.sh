#!/usr/bin/env bash
# ================================================================
# 树融创新微信扫码登录 — 服务器端启动脚本
# 
# 用法 (在服务器上):
#   chmod +x server-start.sh
#   ./server-start.sh
#
# 前提: JAR 和 frontend/dist 已由本地 deploy.sh 上传到服务器
# ================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
cd "$PROJECT_DIR"

JAR_FILE=$(ls /opt/wechat-login/*.jar 2>/dev/null | head -1)
JAR_NAME=$(basename "$JAR_FILE")

echo "============================================"
echo " 树融创新微信登录 — 服务器启动"
echo "============================================"

# ---- 1. 检查 Java ----
echo "[1/6] 检查 Java..."
java -version 2>&1 | head -1 || { echo "ERROR: 请安装 JDK 21+"; exit 1; }

# ---- 2. 检查 MySQL ----
echo "[2/6] 检查 MySQL..."
mysql -u wechat -pwechat_pwd_2026 -e "SELECT 1" wechat_login 2>/dev/null || {
    echo "WARN: MySQL 连接失败，请确认数据库已初始化"
}

# ---- 3. 检查 JAR ----
echo "[3/6] 检查 JAR..."
if [ -z "$JAR_FILE" ]; then
    echo "ERROR: 未找到 JAR 文件 /opt/wechat-login/*.jar"
    echo "请先在本地执行: mvn package -DskipTests"
    echo "然后上传: scp backend/target/*.jar root@服务器:/opt/wechat-login/"
    exit 1
fi
echo "  JAR: $JAR_NAME ($(du -h "$JAR_FILE" | cut -f1))"

# ---- 4. 检查前端 ----
echo "[4/6] 检查前端..."
if [ ! -f /var/www/wechat-login/index.html ]; then
    echo "WARN: 前端文件不存在，将创建占位页面"
    mkdir -p /var/www/wechat-login
    echo "<h1>WeChat Login</h1>" > /var/www/wechat-login/index.html
fi

# ---- 5. 创建 systemd 服务 ----
echo "[5/6] 创建 systemd 服务..."
cat > /etc/systemd/system/wechat-login.service << SERVICEEOF
[Unit]
Description=TreeRong WeChat Login
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/wechat-login
ExecStart=/usr/bin/java -Xms64m -Xmx128m -jar /opt/wechat-login/${JAR_NAME} --server.port=5556
Restart=on-failure
RestartSec=10
StandardOutput=append:/opt/wechat-login/logs/app.log
StandardError=append:/opt/wechat-login/logs/app.log

[Install]
WantedBy=multi-user.target
SERVICEEOF

systemctl daemon-reload
systemctl stop wechat-login 2>/dev/null || true
systemctl enable wechat-login
systemctl start wechat-login
sleep 5

# ---- 6. 检查状态 ----
echo "[6/6] 检查状态..."
if systemctl is-active --quiet wechat-login; then
    echo "  Backend: RUNNING (port 5556)"
else
    echo "  Backend: FAILED"
    journalctl -u wechat-login --no-pager -n 10
    exit 1
fi

# 测试 API
API_TEST=$(curl -s -X POST http://127.0.0.1:5556/api/login/create \
    -H "Content-Type: application/json" -d "{}" 2>&1 || echo "FAILED")
if echo "$API_TEST" | grep -q "sessionId"; then
    echo "  API: OK"
else
    echo "  API: $API_TEST"
fi

# ---- Nginx 配置提示 ----
echo ""
echo "============================================"
echo "  后端已启动于 :5556"
echo ""
echo "  配置 Nginx 反向代理 (示例):"
echo "    server {"
echo "      listen 5555;"
echo "      root /var/www/wechat-login;"
echo "      location /api/ { proxy_pass http://127.0.0.1:5556; }"
echo "      location /wechat/ { proxy_pass http://127.0.0.1:5556; }"
echo "    }"
echo "============================================"
