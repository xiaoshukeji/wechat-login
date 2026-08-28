import paramiko, os
ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('39.104.27.195', username='root',
    key_filename=os.path.expanduser(r'~\.ssh\id_rsa_wechat'), timeout=15)

cmds = [
    'systemctl is-active wechat-login',
    'ss -tlnp | grep 5556',
    'curl -s --max-time 10 -X POST http://127.0.0.1:5556/api/login/create -H "Content-Type: application/json" -d "{}"',
    'tail -30 /opt/wechat-login/logs/app.log',
    'grep MOCK /opt/wechat-login/.env',
]
for cmd in cmds:
    print(f'\n=== {cmd[:60]} ===')
    stdin, stdout, stderr = ssh.exec_command(cmd, timeout=15)
    out = stdout.read().decode().strip()
    err = stderr.read().decode().strip()
    print(out[:600] if out else '(empty)')
    if err: print('ERR:', err[:200])

ssh.close()
