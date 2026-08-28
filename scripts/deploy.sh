#!/usr/bin/env bash
# ================================================================
# 树融创新微信扫码登录 — 本地构建 + 上传部署脚本
#
# 用法 (在本地开发机执行):
#   chmod +x deploy.sh
#   ./deploy.sh <服务器IP> [用户名]
#
# 示例:
#   ./deploy.sh 39.104.27.195 root
#
# 前提: 本地已安装 JDK 21 + Maven + SSH 密钥
# ================================================================
set -euo pipefail

SERVER="${1:-}"
USER="${2:-root}"

if [ -z "$SERVER" ]; then
    echo "用法: ./deploy.sh <服务器IP> [用户名]"
    echo "示例: ./deploy.sh 39.104.27.195 root"
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
cd "$PROJECT_DIR"

echo "============================================"
echo " 树融创新微信登录 — 本地构建 + 部署"
echo " 目标: ${USER}@${SERVER}"
echo "============================================"

# ---- Step 1: 构建后端 JAR ----
echo ""
echo "[1/4] 构建后端 JAR..."
cd backend
mvn package -DskipTests -q
JAR_FILE=$(ls target/*.jar | head -1)
echo "  JAR: $(basename $JAR_FILE) ($(du -h "$JAR_FILE" | cut -f1))"
cd ..

# ---- Step 2: 上传到服务器 ----
echo ""
echo "[2/4] 上传文件到服务器..."

# 创建目录
ssh ${USER}@${SERVER} "mkdir -p /opt/wechat-login/logs /var/www/wechat-login"

# 上传 JAR
echo "  上传 JAR..."
scp "$JAR_FILE" ${USER}@${SERVER}:/opt/wechat-login/

# 上传前端
echo "  上传前端..."
scp frontend/dist/index.html ${USER}@${SERVER}:/var/www/wechat-login/

# 上传启动脚本
echo "  上传脚本..."
scp scripts/server-start.sh scripts/server-stop.sh ${USER}@${SERVER}:/opt/wechat-login/
ssh ${USER}@${SERVER} "chmod +x /opt/wechat-login/server-*.sh"

# ---- Step 3: 初始化数据库 (首次) ----
echo ""
echo "[3/4] 初始化数据库..."
scp sql/init.sql ${USER}@${SERVER}:/tmp/wechat_init.sql
ssh ${USER}@${SERVER} "mysql -u root -e 'CREATE DATABASE IF NOT EXISTS wechat_login DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_unicode_ci' 2>/dev/null; mysql -u root -e \"CREATE USER IF NOT EXISTS wechat@localhost IDENTIFIED BY 'wechat_pwd_2026'\" 2>/dev/null; mysql -u root -e 'GRANT ALL PRIVILEGES ON wechat_login.* TO wechat@localhost; FLUSH PRIVILEGES' 2>/dev/null; mysql -u wechat -pwechat_pwd_2026 wechat_login < /tmp/wechat_init.sql 2>/dev/null && echo '  数据库就绪' || echo '  数据库可能已存在'"

# ---- Step 4: 启动服务 ----
echo ""
echo "[4/4] 启动服务..."
ssh ${USER}@${SERVER} "/opt/wechat-login/server-start.sh"

echo ""
echo "============================================"
echo "  部署完成!"
echo "  前端: http://${SERVER}:5555"
echo "  API:  http://${SERVER}:5555/api/"
echo "============================================"
