import paramiko, os, time

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('39.104.27.195', username='root',
    key_filename=os.path.expanduser(r'~\.ssh\id_rsa_wechat'), timeout=15)

# Stop
ssh.exec_command('systemctl stop wechat-login 2>/dev/null')
time.sleep(2)

# Reset to MOCK_MODE=true (since we don't use WeChat QR API anymore)
stdin, stdout, stderr = ssh.exec_command(
    "sed -i 's/WECHAT_MOCK_MODE=.*/WECHAT_MOCK_MODE=true/' /opt/wechat-login/.env")
stdout.read()
time.sleep(1)

# Add /s/ proxy to Nginx config
stdin, stdout, stderr = ssh.exec_command('cat /etc/nginx/conf.d/yishu-huisuan.conf')
nginx_conf = stdout.read().decode()

# Add /s/ location before /wechat/ location
old = '  location /wechat/ {'
new = '  location /s/ {\n    proxy_pass http://127.0.0.1:5556/s/;\n    proxy_set_header Host $host;\n  }\n\n  location /wechat/ {'
nginx_conf = nginx_conf.replace(old, new)

sftp = ssh.open_sftp()
with sftp.file('/etc/nginx/conf.d/yishu-huisuan.conf', 'w') as f:
    f.write(nginx_conf)
sftp.close()

# Test nginx
stdin, stdout, stderr = ssh.exec_command('nginx -t 2>&1 && systemctl reload nginx 2>&1')
print('Nginx:', stdout.read().decode().strip())

# Start
ssh.exec_command('systemctl start wechat-login')
time.sleep(20)

# Test
stdin, stdout, stderr = ssh.exec_command(
    'curl -s -X POST http://127.0.0.1:5556/api/login/create '
    '-H "Content-Type: application/json" -d "{}"')
out = stdout.read().decode()
print('API:', out[:300])

# Test QR image
if 'sessionId' in out:
    import json
    data = json.loads(out)
    sid = data['sessionId']
    stdin, stdout, stderr = ssh.exec_command(
        f'curl -s -o /tmp/qr.png -w "%{{http_code}}" http://127.0.0.1:5556/api/qrcode/{sid}')
    print(f'QR HTTP: {stdout.read().decode().strip()}')

    # Check scan page
    stdin, stdout, stderr = ssh.exec_command(
        f'curl -s http://127.0.0.1:5555/s/{sid} | head -c 100')
    print(f'Scan page: {stdout.read().decode().strip()[:100]}')

ssh.close()
