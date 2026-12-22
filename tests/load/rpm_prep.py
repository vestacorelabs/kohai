"""Signs in the demo people and writes their cookies and the data version for rpm.js.
  python3 tests/load/rpm_prep.py http://127.0.0.1:8611 PASSWORD > /tmp/rpm.json"""
import json, sys, httpx
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
out = []
for u in ("admin", "dana", "yossi", "noa", "ron"):
    c = httpx.Client(base_url=B, verify=False)
    r = c.post('/api/auth/login', json={'username': u, 'password': PW}, headers={'X-Kohai': '1'})
    if r.status_code == 200 and r.json().get('ok'):
        v = c.get('/api/state').json()['v']
        out.append({'cookie': '; '.join(f'{k}={v_}' for k, v_ in c.cookies.items()), 'v': v})
print(json.dumps(out))
