import urllib.request, json

# Step 1: Get token
print('=== Get Token ===')
r = urllib.request.urlopen(
    'https://api.weixin.qq.com/cgi-bin/token'
    '?grant_type=client_credential'
    '&appid=wxa5ea6f7443520fa7'
    '&secret=eb18a33881e656316ce7488a74d19a42')
data = json.loads(r.read())
token = data.get('access_token', 'NO_TOKEN')
print(f"Token: {token[:30] if token else 'FAILED: ' + str(data)}")

if not token:
    exit()

# Step 2: Create QR
print('\n=== Create QR (QR_STR_SCENE) ===')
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
    result = json.loads(resp.read())
    print(f"SUCCESS: {json.dumps(result, ensure_ascii=False)[:300]}")
except urllib.error.HTTPError as e:
    body = e.read().decode()
    print(f"HTTP {e.code}: {body[:500]}")
