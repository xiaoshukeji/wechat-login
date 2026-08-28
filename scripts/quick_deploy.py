import paramiko, os, time

SSH_KEY = os.path.expanduser(r'~\.ssh\id_rsa_wechat')
JAR = r'f:\Desktop\Vibecoding\WeXinLogin\wechat-login\backend\target\wechat-login-1.0.0.jar'

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('39.104.27.195', username='root', key_filename=SSH_KEY, timeout=15)

# Kill old
print('Killing old...')
ssh.exec_command('systemctl stop wechat-login 2>/dev/null || true')
ssh.exec_command('pkill -9 -f wechat-login.jar 2>/dev/null || true')
time.sleep(3)

# Upload
print('Uploading...')
sftp = ssh.open_sftp()
sftp.put(JAR, '/opt/wechat-login/wechat-login.jar')
sftp.close()
print('Uploaded')

# Start
print('Starting...')
ssh.exec_command('systemctl start wechat-login')
time.sleep(20)

# Test
stdin, stdout, stderr = ssh.exec_command(
    'curl -s -X POST http://127.0.0.1:5556/api/login/create '
    '-H "Content-Type: application/json" -d "{}"')
out = stdout.read().decode()
print('API:', out[:250])

# Extract SID and test scan page
if 'sessionId' in out:
    import json
    d = json.loads(out)
    sid = d['sessionId']
    stdin, stdout, stderr = ssh.exec_command(f'curl -s http://127.0.0.1:5556/s/{sid} | head -c 300')
    print('Scan:', stdout.read().decode()[:300])
    
    # Check if code was generated
    stdin, stdout, stderr = ssh.exec_command('grep "MOCK.*send code" /opt/wechat-login/logs/app.log | tail -1')
    print('Code:', stdout.read().decode().strip())

ssh.close()
