import paramiko, os, time
ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('39.104.27.195', username='root',
    key_filename=os.path.expanduser(r'~\.ssh\id_rsa_wechat'), timeout=10)

# Switch to real mode
print('=== Switch to REAL mode ===')
stdin, stdout, stderr = ssh.exec_command(
    "sed -i 's/WECHAT_MOCK_MODE=true/WECHAT_MOCK_MODE=false/' /opt/wechat-login/.env; "
    "grep MOCK_MODE /opt/wechat-login/.env")
print(stdout.read().decode().strip())

# Restart
print('\n=== Restarting ===')
ssh.exec_command('systemctl restart wechat-login')
time.sleep(12)

# Check
stdin, stdout, stderr = ssh.exec_command('systemctl is-active wechat-login')
status = stdout.read().decode().strip()
print(f'Service: {status}')

if 'active' not in status:
    stdin, stdout, stderr = ssh.exec_command('journalctl -u wechat-login --no-pager -n 15')
    print(stdout.read().decode())

# Test real QR
print('\n=== Test QR creation (real WeChat) ===')
stdin, stdout, stderr = ssh.exec_command(
    'curl -s -X POST http://127.0.0.1:5556/api/login/create '
    '-H "Content-Type: application/json" -d "{}"')
out = stdout.read().decode()
print(out[:500])

# Test callback still works
print('\n=== Test callback port 80 ===')
stdin, stdout, stderr = ssh.exec_command(
    'curl -s "http://127.0.0.1:80/wechat/callback'
    '?signature=test&timestamp=1&nonce=2&echostr=OK"')
out = stdout.read().decode().strip()
print(f'Response: {out}')

ssh.close()
