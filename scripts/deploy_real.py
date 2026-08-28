import paramiko, os, time

PROJECT = r'f:\Desktop\Vibecoding\WeXinLogin\wechat-login'
SERVER = '39.104.27.195'
JAR = os.path.join(PROJECT, 'backend', 'target', 'wechat-login-1.0.0.jar')
SSH_KEY = os.path.expanduser(r'~\.ssh\id_rsa_wechat')

print('=== Upload JAR ===')
ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect(SERVER, username='root', key_filename=SSH_KEY, timeout=15)

sftp = ssh.open_sftp()
sftp.put(JAR, '/opt/wechat-login/wechat-login.jar')
sftp.close()
print('JAR uploaded')

print('=== Set REAL mode ===')
# Stop
ssh.exec_command('systemctl stop wechat-login 2>/dev/null || true')
ssh.exec_command('pkill -9 -f wechat-login.jar 2>/dev/null || true')
time.sleep(3)

# Fix .env via inline sed
stdin, stdout, stderr = ssh.exec_command(
    "sed -i 's/WECHAT_MOCK_MODE=.*/WECHAT_MOCK_MODE=false/' /opt/wechat-login/.env")
stdout.read()
time.sleep(1)

stdin, stdout, stderr = ssh.exec_command('grep MOCK /opt/wechat-login/.env')
print('Mode:', stdout.read().decode().strip())

print('=== Start ===')
ssh.exec_command('systemctl start wechat-login')
time.sleep(20)

print('=== Test ===')
stdin, stdout, stderr = ssh.exec_command(
    'curl -s --max-time 15 -X POST http://127.0.0.1:5556/api/login/create '
    '-H "Content-Type: application/json" -d "{}"')
out = stdout.read().decode()
print('API:', out[:500])

stdin, stdout, stderr = ssh.exec_command('ss -tlnp | grep 5556')
print('Port:', stdout.read().decode().strip() or 'DOWN')

# Check logs
stdin, stdout, stderr = ssh.exec_command(
    "grep -i 'WeChat QR\\|errcode\\|ticket\\|access_token' /opt/wechat-login/logs/app.log | tail -5")
print('Logs:', stdout.read().decode()[:500])

ssh.close()
