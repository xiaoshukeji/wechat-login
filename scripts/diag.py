import paramiko, os, time

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('39.104.27.195', username='root',
    key_filename=os.path.expanduser(r'~\.ssh\id_rsa_wechat'), timeout=10)

# Switch to real mode
print('=== Switch to real mode ===')
ssh.exec_command("sed -i 's/WECHAT_MOCK_MODE=true/WECHAT_MOCK_MODE=false/' /opt/wechat-login/.env")
ssh.exec_command('systemctl restart wechat-login')
time.sleep(12)

# Check status
stdin, stdout, stderr = ssh.exec_command('systemctl is-active wechat-login')
print('Service:', stdout.read().decode().strip())

# Trigger error
stdin, stdout, stderr = ssh.exec_command(
    'curl -s -X POST http://127.0.0.1:5556/api/login/create '
    '-H "Content-Type: application/json" -d "{}"')
print('API:', stdout.read().decode()[:500])

# Get all recent logs
print('\n=== JOURNAL (last 60s) ===')
stdin, stdout, stderr = ssh.exec_command(
    'journalctl -u wechat-login --no-pager --since "90 seconds ago" 2>&1')
print(stdout.read().decode()[-3000:])

# App log errors
print('\n=== APP LOG ERRORS ===')
stdin, stdout, stderr = ssh.exec_command(
    'grep -i "exception\|error\|caused by\|at com.example" /opt/wechat-login/logs/app.log 2>&1 | tail -20')
print(stdout.read().decode()[:2000])

# Switch back to mock
ssh.exec_command("sed -i 's/WECHAT_MOCK_MODE=false/WECHAT_MOCK_MODE=true/' /opt/wechat-login/.env")
ssh.exec_command('systemctl restart wechat-login')

ssh.close()
