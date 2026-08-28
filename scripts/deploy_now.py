"""One-shot deploy to Alibaba Cloud server — no build on server."""
import paramiko, os, sys, time

PROJECT = r'f:\Desktop\Vibecoding\WeXinLogin\wechat-login'
SERVER = '39.104.27.195'
USER = 'root'
PASSWORD = 'Wanghanduo200910'
SSH_KEY = os.path.expanduser(r'~\.ssh\id_rsa_wechat')
JAR = os.path.join(PROJECT, 'backend', 'target', 'wechat-login-1.0.0.jar')
HTML = os.path.join(PROJECT, 'frontend', 'dist', 'index.html')
PORT_BACKEND = 5556
PORT_FRONTEND = 5555

def connect():
    ssh = paramiko.SSHClient()
    ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    # Try key first, fallback to password
    if os.path.exists(SSH_KEY):
        try:
            ssh.connect(SERVER, username=USER, key_filename=SSH_KEY, timeout=10, banner_timeout=10)
            print('Connected via SSH key')
            return ssh
        except:
            pass
    ssh.connect(SERVER, username=USER, password=PASSWORD, timeout=10, banner_timeout=10)
    print('Connected via password')
    return ssh

def run(ssh, cmd, desc='', timeout=30):
    if desc: print(f'  [{desc}]')
    stdin, stdout, stderr = ssh.exec_command(cmd, timeout=timeout)
    exit_code = stdout.channel.recv_exit_status()
    out = stdout.read().decode()
    err = stderr.read().decode()
    if err.strip():
        for l in err.strip().split('\n')[-3:]:
            if l.strip(): print(f'    {l.strip()[:150]}')
    if out.strip():
        for l in out.strip().split('\n')[-5:]:
            if l.strip(): print(f'    {l.strip()[:150]}')
    return out, exit_code

# ==========================================
print('='*60)
print(' 树融创新微信登录 — 部署到阿里云')
print(f' 目标: {SERVER}')
print('='*60)

# ---- Step 1: Connect ----
print('\n[1/7] 连接服务器...')
ssh = connect()

# Check state
out, _ = run(ssh, 'free -h | head -2; echo ---; df -h / | tail -1; echo ---; ss -tlnp | grep -E ":(' + str(PORT_BACKEND) + '|' + str(PORT_FRONTEND) + ')" || echo "Ports free"')
print(f'  {out.strip()}')

# Check existing nginx
out, _ = run(ssh, 'systemctl is-active nginx 2>&1; ls /etc/nginx/sites-enabled/ 2>&1')
print(f'  Nginx: {out.strip()[:200]}')

# ---- Step 2: Upload files ----
print('\n[2/7] 上传文件...')
sftp = ssh.open_sftp()

# Create dirs
ssh.exec_command('mkdir -p /opt/wechat-login/logs /var/www/wechat-login')

# Upload JAR
size_mb = os.path.getsize(JAR) / (1024*1024)
print(f'  上传 JAR ({size_mb:.1f} MB)...')
sftp.put(JAR, '/opt/wechat-login/wechat-login.jar')
print('  JAR 上传完成')

# Upload frontend
print('  上传前端 HTML...')
sftp.put(HTML, '/var/www/wechat-login/index.html')
sftp.close()
print('  前端上传完成')

# ---- Step 3: Create .env ----
print('\n[3/7] 创建环境配置...')
env_content = f"""SERVER_PORT={PORT_BACKEND}
APP_PUBLIC_BASE_URL=http://{SERVER}:{PORT_FRONTEND}

MYSQL_URL=jdbc:mysql://127.0.0.1:3306/wechat_login?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
MYSQL_USERNAME=wechat
MYSQL_PASSWORD=wechat_pwd_2026

JWT_SECRET=ShuRong2026!WeChatLogin@JWT_Secret_32b
JWT_EXPIRATION_SECONDS=86400

INTEGRATION_DEFAULT_CLIENT_ID=shurong-web
INTEGRATION_ALLOWED_CLIENT_IDS=shurong-web,shurong-app,shurong-crm
INTEGRATION_ALLOWED_REDIRECT_HOSTS={SERVER},localhost,127.0.0.1

WECHAT_APP_ID=wxa5ea6f7443520fa7
WECHAT_APP_SECRET=eb18a33881e656316ce7488a74d19a42
WECHAT_TOKEN=shurong_wechat_token_2026
WECHAT_MOCK_MODE=false
WECHAT_QR_EXPIRE_SECONDS=60

LOGIN_CODE_EXPIRE_SECONDS=60
LOGIN_MAX_VERIFY_ATTEMPTS=5

CORS_ALLOWED_ORIGINS=http://{SERVER}:{PORT_FRONTEND},http://{SERVER}
"""
sftp = ssh.open_sftp()
with sftp.file('/opt/wechat-login/.env', 'w') as f:
    f.write(env_content)
sftp.close()
print('  .env 已创建')

# ---- Step 4: Ensure MySQL schema ----
print('\n[4/7] 检查数据库...')
out, _ = run(ssh, 'mysql -u wechat -pwechat_pwd_2026 -e "SELECT COUNT(*) FROM login_session" wechat_login 2>&1')
if 'ERROR' in out or 'Unknown table' in out:
    print('  初始化数据库表...')
    sftp = ssh.open_sftp()
    sftp.put(os.path.join(PROJECT, 'sql', 'init.sql'), '/tmp/wechat_init.sql')
    sftp.close()
    run(ssh, 'mysql -u wechat -pwechat_pwd_2026 wechat_login < /tmp/wechat_init.sql 2>&1')
    print('  数据库表已创建')
else:
    print(f'  数据库就绪 (login_session 表存在)')

# ---- Step 5: systemd service ----
print('\n[5/7] 创建 systemd 服务...')
service = f"""[Unit]
Description=TreeRong WeChat Login
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/wechat-login
EnvironmentFile=/opt/wechat-login/.env
ExecStart=/usr/bin/java -Xms64m -Xmx128m -jar /opt/wechat-login/wechat-login.jar
Restart=on-failure
RestartSec=10
StandardOutput=append:/opt/wechat-login/logs/app.log
StandardError=append:/opt/wechat-login/logs/app.log

[Install]
WantedBy=multi-user.target
"""
sftp = ssh.open_sftp()
with sftp.file('/etc/systemd/system/wechat-login.service', 'w') as f:
    f.write(service)
sftp.close()

run(ssh, 'systemctl daemon-reload')
run(ssh, 'systemctl stop wechat-login 2>/dev/null; systemctl enable wechat-login; systemctl start wechat-login', '启动服务')
time.sleep(6)

# Check
out, _ = run(ssh, 'systemctl is-active wechat-login 2>&1')
status = out.strip()
print(f'  服务状态: {status}')

if 'active' not in status:
    print('  !!! 服务未启动，查看日志:')
    out, _ = run(ssh, 'journalctl -u wechat-login --no-pager -n 20')
    print(out[-800:])
    # Try to show app log
    out, _ = run(ssh, 'cat /opt/wechat-login/logs/app.log 2>&1 | tail -20')
    print(out[-500:])

# Test API
print('  测试 API...')
out, _ = run(ssh, f'curl -s -X POST http://127.0.0.1:{PORT_BACKEND}/api/login/create -H "Content-Type: application/json" -d "{{}}" 2>&1 || echo "API_FAILED"', timeout=15)
print(f'  API 响应: {out.strip()[:250]}')
if 'sessionId' in out:
    print('  ✅ API 正常')
else:
    print('  ⚠️ API 未正常响应')

# ---- Step 6: Nginx config ----
print(f'\n[6/7] 配置 Nginx (端口 {PORT_FRONTEND})...')
nginx_conf = f"""server {{
    listen {PORT_FRONTEND};
    server_name _;

    root /var/www/wechat-login;
    index index.html;

    location / {{
        try_files $uri $uri/ /index.html;
    }}

    location /api/ {{
        proxy_pass http://127.0.0.1:{PORT_BACKEND};
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }}

    location /wechat/ {{
        proxy_pass http://127.0.0.1:{PORT_BACKEND};
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }}

    location /ws/ {{
        proxy_pass http://127.0.0.1:{PORT_BACKEND};
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
    }}
}}
"""
sftp = ssh.open_sftp()
with sftp.file('/etc/nginx/sites-available/wechat-login', 'w') as f:
    f.write(nginx_conf)
sftp.close()

run(ssh, 'ln -sf /etc/nginx/sites-available/wechat-login /etc/nginx/sites-enabled/wechat-login', '启用站点')
out, _ = run(ssh, 'nginx -t 2>&1')
print(f'  Nginx 测试: {out.strip()[-150:]}')
run(ssh, 'systemctl reload nginx 2>&1 || nginx -s reload 2>&1', '重载 Nginx')

# ---- Step 7: Final verify ----
print(f'\n[7/7] 最终验证...')
time.sleep(2)
out, _ = run(ssh, f'curl -s -o /dev/null -w "%{{http_code}}" http://127.0.0.1:{PORT_FRONTEND}/ 2>&1')
print(f'  前端 HTTP: {out.strip()}')

out, _ = run(ssh, f'curl -s http://127.0.0.1:{PORT_FRONTEND}/api/login/create -X POST -H "Content-Type: application/json" -d "{{}}" 2>&1 | head -c 200')
print(f'  API 通过 Nginx: {out.strip()[:200]}')

ssh.close()

print(f"""
{'='*60}
  部署完成!
  🌐 前端: http://{SERVER}:{PORT_FRONTEND}
  📡 API:  http://{SERVER}:{PORT_FRONTEND}/api/
  📞 微信回调: http://{SERVER}:{PORT_FRONTEND}/wechat/callback
  🔧 后端端口: {PORT_BACKEND} (内部)
  
  微信公众号后台配置:
  URL: http://{SERVER}:{PORT_FRONTEND}/wechat/callback
  Token: shurong_wechat_token_2026
  加密方式: 明文模式
{'='*60}
""")
