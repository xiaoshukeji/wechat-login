import urllib.request, json

# Get token
r = urllib.request.urlopen(
    'https://api.weixin.qq.com/cgi-bin/token'
    '?grant_type=client_credential'
    '&appid=wxa5ea6f7443520fa7'
    '&secret=eb18a33881e656316ce7488a74d19a42')
token = json.loads(r.read())['access_token']
print(f'Token: {token[:20]}...')

# Create QR
body = json.dumps({
    'expire_seconds': 60,
    'action_name': 'QR_STR_SCENE',
    'action_info': {'scene': {'scene_str': 'test123'}}
}).encode()

req = urllib.request.Request(
    f'https://api.weixin.qq.com/cgi-bin/qrcode/create?access_token={token}',
    data=body,
    headers={'Content-Type': 'application/json'}
)
try:
    resp = urllib.request.urlopen(req)
    print(f'Status: {resp.status}')
    print(f'Body: {resp.read().decode()[:500]}')
except urllib.error.HTTPError as e:
    print(f'HTTP Error: {e.code}')
    print(f'Body: {e.read().decode()[:500]}')
