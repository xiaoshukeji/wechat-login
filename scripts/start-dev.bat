@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

echo ============================================================
echo  树融创新微信扫码登录 — Windows 开发环境
echo ============================================================

cd /d "%~dp0.."

:: ---- 1. Check prerequisites ----
echo [1/4] 检查前提条件...

where java >nul 2>&1
if %errorlevel% neq 0 ( echo [ERROR] JDK 21+ 未找到; pause & exit /b 1 )
for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do echo   Java: %%v

where mvn >nul 2>&1
if %errorlevel% neq 0 ( echo [ERROR] Maven 未找到; pause & exit /b 1 )
echo   Maven: OK

echo   (无需 Redis — 使用内存会话存储)
echo   (前端无需 Node.js/npm — 纯静态 HTML)

:: ---- 2. MySQL ----
echo [2/4] 检查 MySQL...
where mysql >nul 2>&1
if %errorlevel% equ 0 (
    mysql -uwechat -pwechat_password -hlocalhost -e "SELECT 1" wechat_login >nul 2>&1
    if %errorlevel% equ 0 (echo   MySQL: OK) else (echo   WARN: MySQL 不可达)
) else ( echo   WARN: mysql CLI 未找到 )

:: ---- 3. Init DB ----
echo [3/4] 初始化数据库...
if exist "sql\init.sql" (
    mysql -uwechat -pwechat_password -hlocalhost < sql\init.sql 2>nul
    if %errorlevel% equ 0 (echo   OK) else (echo   已存在/跳过)
)

:: ---- 4. Start backend ----
echo [4/4] 启动后端 (mvn spring-boot:run)...
cd backend
start "wechat-login-backend" cmd /c "mvn spring-boot:run"
cd ..

echo.
echo ============================================================
echo  开发环境就绪!
echo  后端 API:  http://localhost:8080/api/
echo.
echo  前端 (另开终端):
echo    cd frontend\dist
echo    python -m http.server 5173
echo    http://localhost:5173
echo ============================================================
pause
