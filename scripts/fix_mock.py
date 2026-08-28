import paramiko, os, time
ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('39.104.27.195', username='root',
    key_filename=os.path.expanduser(r'~\.ssh\id_rsa_wechat'), timeout=15)

# Fix .env
ssh.exec_command('systemctl stop wechat-login 2>/dev/null || true')
ssh.exec_command('pkill -9 -f wechat-login.jar 2>/dev/null || true')
time.sleep(3)

# Set mock mode via Python on server
fix_cmd = """python3 -c "
lines = open('/opt/wechat-login/.env').readlines()
with open('/opt/wechat-login/.env', 'w') as f:
    for l in lines:
        if l.startswith('WECHAT_MOCK_MODE='):
            f.write('WECHAT_MOCK_MODE=true\\n')
        else:
            f.write(l)
print('Fixed')
" """
stdin, stdout, stderr = ssh.exec_command(fix_cmd)
print('Fix:', stdout.read().decode().strip())

# Verify
stdin, stdout, stderr = ssh.exec_command('grep MOCK /opt/wechat-login/.env')
print('Mode:', stdout.read().decode().strip())

# Start
ssh.exec_command('systemctl start wechat-login')
time.sleep(22)

# Test
stdin, stdout, stderr = ssh.exec_command('curl -s -X POST http://127.0.0.1:5556/api/login/create -H "Content-Type: application/json" -d "{}"')
print('API:', stdout.read().decode().strip()[:300])

stdin, stdout, stderr = ssh.exec_command('ss -tlnp | grep 5556')
print('Port:', stdout.read().decode().strip())

ssh.close()
