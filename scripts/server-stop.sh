#!/usr/bin/env bash
# ================================================================
# 树融创新微信扫码登录 — 服务器端停止脚本
# ================================================================
set -euo pipefail

echo "停止 TreeRong WeChat Login..."

if systemctl is-active --quiet wechat-login 2>/dev/null; then
    systemctl stop wechat-login
    echo "  已停止 wechat-login 服务"
else
    echo "  服务未运行"
fi

# 额外清理：杀掉可能残留的 Java 进程
PORT_PID=$(lsof -ti:5556 2>/dev/null || true)
if [ -n "$PORT_PID" ]; then
    kill "$PORT_PID" 2>/dev/null || true
    echo "  已清理端口 5556 残留进程"
fi

echo "停止完成"
