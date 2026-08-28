import paramiko, os
ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('39.104.27.195', username='root', key_filename=os.path.expanduser(r'~\.ssh\id_rsa_wechat'), timeout=10)

# Read current config
stdin, stdout, stderr = ssh.exec_command('cat /etc/nginx/conf.d/yishu-huisuan.conf')
content = stdout.read().decode()

# Add wechat location block before the last "location /" block
old = '''  location / {
    try_files $uri $uri/ /index.html;
  }'''

new = '''  location /wechat/ {
    proxy_pass http://127.0.0.1:5556/wechat/;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
  }

  location / {
    try_files $uri $uri/ /index.html;
  }'''

if old in content:
    content = content.replace(old, new)
    
    # Write back
    sftp = ssh.open_sftp()
    with sftp.file('/etc/nginx/conf.d/yishu-huisuan.conf', 'w') as f:
        f.write(content)
    sftp.close()
    
    # Test & reload
    stdin, stdout, stderr = ssh.exec_command('nginx -t 2>&1 && nginx -s reload 2>&1 && echo OK')
    print(stdout.read().decode())
    err = stderr.read().decode()
    if err: print('ERR:', err[:200])
    
    # Test callback on port 80
    stdin, stdout, stderr = ssh.exec_command('curl -s "http://127.0.0.1:80/wechat/callback?signature=test&timestamp=123&nonce=456&echostr=WECHAT_OK"')
    out = stdout.read().decode()
    print(f'\nCallback test (port 80): {out.strip()}')
    print(f'Expected: WECHAT_OK -> {"PASS" if "WECHAT_OK" in out else "FAIL"}')
else:
    print('ERROR: Could not find location block to modify')
    print('Config content:')
    print(content)

ssh.close()
