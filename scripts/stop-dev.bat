@echo off
chcp 65001 >nul
echo ============================================================
echo  树融创新微信扫码登录 — 停止开发服务
echo ============================================================

echo 停止后端 (端口 8080)...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
    taskkill /pid %%a /f 2>nul
)
echo 停止前端 (端口 5173)...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":5173" ^| findstr "LISTENING"') do (
    taskkill /pid %%a /f 2>nul
)
echo 停止完成
pause
