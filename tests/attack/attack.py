"""Attacks against a running server, one at a time, each a few seconds long. While each one runs, a signed-in
person keeps working (GET /api/state), and the time of their requests shows whether the attack hurt them.

  python3 tests/attack/attack.py http://127.0.0.1:8611 USER PASSWORD [scenario ...]
Scenarios: flood slowloris loginflood deepjson bigheaders ranges uploads hostpath  (default: all)
Run only against your own test server.
"""
import asyncio, json, ssl, statistics, sys, time
from urllib.parse import urlparse
import httpx

B, USER, PW = sys.argv[1].rstrip('/'), sys.argv[2], sys.argv[3]
ONLY = sys.argv[4:]
U = urlparse(B)
HOST, PORT, TLS = U.hostname, U.port or (443 if U.scheme == 'https' else 80), U.scheme == 'https'
H = {'X-Kohai': '1'}
RES = []


def ck(name, ok, info=''):
    RES.append(bool(ok)); print(('PASS ' if ok else 'FAIL ') + name + (f'  [{info}]' if info else ''), flush=True)


def other_address():
    # the person at work comes from another address than the attack (127.0.0.2 on a local test server)
    return httpx.AsyncHTTPTransport(local_address='127.0.0.2', verify=False) if HOST == '127.0.0.1' else None


async def signed_in():
    c = httpx.AsyncClient(base_url=B, verify=False, timeout=20, transport=other_address())
    r = await c.post('/api/auth/login', json={'username': USER, 'password': PW}, headers=H)
    assert r.status_code == 200 and r.json().get('ok'), r.text
    return c


async def worker_times(c, stop):
    """A person at work: a request every 200 ms, while the attack runs."""
    times, fails = [], 0
    while not stop.is_set():
        t = time.perf_counter()
        try:
            r = await c.get('/api/state', headers={'X-Kohai-Poll': '1'})
            if r.status_code != 200:
                fails += 1
        except Exception:
            fails += 1
        times.append(time.perf_counter() - t)
        await asyncio.sleep(0.2)
    return times, fails


def summary(times):
    if not times:
        return 'no requests'
    s = sorted(times)
    return f'n={len(s)} median={statistics.median(s)*1000:.0f}ms p95={s[int(len(s)*.95)]*1000:.0f}ms max={s[-1]*1000:.0f}ms'


async def during(attack, secs):
    c = await signed_in()
    stop = asyncio.Event()
    w = asyncio.create_task(worker_times(c, stop))
    info = await asyncio.wait_for(attack(), secs + 30)
    stop.set()
    times, fails = await w
    await c.aclose()
    return info, times, fails


async def raw_conn():
    if TLS:
        ctx = ssl.create_default_context(); ctx.check_hostname = False; ctx.verify_mode = ssl.CERT_NONE
        return await asyncio.open_connection(HOST, PORT, ssl=ctx)
    return await asyncio.open_connection(HOST, PORT)


# ---------------------------------------------------------------- scenarios

async def flood():
    """4000 requests for the page from one address, 200 at a time, as fast as possible."""
    codes = {}
    async with httpx.AsyncClient(base_url=B, verify=False, timeout=20, limits=httpx.Limits(max_connections=200)) as c:
        async def one():
            try:
                r = await c.get('/api/health')
                codes[r.status_code] = codes.get(r.status_code, 0) + 1
            except Exception as e:
                codes[type(e).__name__] = codes.get(type(e).__name__, 0) + 1
        for _ in range(20):
            await asyncio.gather(*[one() for _ in range(200)])
    return codes


async def slowloris():
    """1500 connections that send half a request and a header every few seconds, held for 20 seconds."""
    conns, opened = [], 0
    for _ in range(1500):
        try:
            r, w = await asyncio.wait_for(raw_conn(), 3)
            w.write(f'GET / HTTP/1.1\r\nHost: {HOST}\r\n'.encode()); await w.drain()
            conns.append(w); opened += 1
        except Exception:
            break
    closed_by_server = 0
    for _ in range(4):
        await asyncio.sleep(5)
        for w in conns:
            try:
                w.write(b'X-a: b\r\n'); await w.drain()
            except Exception:
                closed_by_server += 1
    for w in conns:
        try:
            w.close()
        except Exception:
            pass
    return {'opened': opened, 'write-fails': closed_by_server}


async def loginflood():
    """600 sign-in tries with wrong passwords from one address."""
    codes = {}
    async with httpx.AsyncClient(base_url=B, verify=False, timeout=30, limits=httpx.Limits(max_connections=100)) as c:
        async def one(i):
            r = await c.post('/api/auth/login', json={'username': f'nobody{i % 50}', 'password': 'wrong-password-123456'}, headers=H)
            codes[r.status_code] = codes.get(r.status_code, 0) + 1
        for k in range(6):
            await asyncio.gather(*[one(k * 100 + i) for i in range(100)])
    return codes


async def deepjson():
    """Deeply nested JSON (500,000 levels) to the sign-in and to a save: refused, the server keeps running."""
    deep = '[' * 500000 + ']' * 500000
    out = {}
    async with httpx.AsyncClient(base_url=B, verify=False, timeout=30) as c:
        r = await c.post('/api/auth/login', content=deep, headers=dict(H, **{'Content-Type': 'application/json'}))
        out['login'] = r.status_code
    c2 = await signed_in()
    r = await c2.post('/api/state', content='{"base":1,"D":' + '{"a":' * 200000 + '1' + '}' * 200000 + '}',
                      headers=dict(H, **{'Content-Type': 'application/json'}))
    out['save'] = r.status_code
    out['alive'] = (await c2.get('/api/health')).status_code
    await c2.aclose()
    return out


async def bigheaders():
    """A request with 200 KB of headers, and one with 10,000 header lines."""
    out = {}
    for name, hdrs in (('big', 'X-Big: ' + 'a' * 200000 + '\r\n'), ('many', ''.join(f'X-{i}: v\r\n' for i in range(10000)))):
        try:
            r, w = await raw_conn()
            w.write(f'GET /api/health HTTP/1.1\r\nHost: {HOST}\r\n{hdrs}\r\n'.encode()); await w.drain()
            line = await asyncio.wait_for(r.readline(), 10)
            out[name] = line.decode(errors='replace').strip()[:30] or 'closed'
            w.close()
        except Exception as e:
            out[name] = type(e).__name__
    return out


async def ranges():
    """A Range header with thousands of parts, on the PDF.js file (public, large)."""
    async with httpx.AsyncClient(base_url=B, verify=False, timeout=20) as c:
        many = 'bytes=' + ','.join(f'{i}-{i}' for i in range(0, 20000, 2))
        r1 = await c.get('/pdfjs/pdf.worker.min.mjs', headers={'Range': many})
        r2 = await c.get('/pdfjs/pdf.worker.min.mjs', headers={'Range': 'bytes=0-0,' * 99 + '0-0'})
    return {'10000-parts': r1.status_code, '100-parts': r2.status_code, 'size': len(r2.content)}


async def uploads():
    """30 video uploads at once by one person, and a 'video' of 10 MB of zeros with a video signature."""
    c = await signed_in()
    codes = {}

    async def one():  # noqa: the same person, many at once
        r = await c.post('/api/upload/video', content=b'\x00\x00\x00\x18ftypmp42' + b'\x00' * 2_000_000,
                         headers=dict(H, **{'Content-Type': 'application/octet-stream', 'X-File-Name': 'a.mp4'}))
        codes[r.status_code] = codes.get(r.status_code, 0) + 1
    await asyncio.gather(*[one() for _ in range(30)])
    await c.aclose()
    return codes


async def hostpath():
    out = {}
    async with httpx.AsyncClient(base_url=B, verify=False, timeout=10) as c:
        out['evil-host'] = (await c.get('/api/health', headers={'Host': 'evil.example'})).status_code
        out['traversal'] = (await c.get('/fonts/..%2f..%2fapp%2fconfig.py')).status_code
        out['pdfjs-traversal'] = (await c.get('/pdfjs/..%2f..%2fapp%2fconfig.py')).status_code
        out['media-guess'] = (await c.get('/api/media/AAAAAAAAAAAAAAAAAAAAAA')).status_code
        out['no-csrf-save'] = (await c.post('/api/state', json={})).status_code
    return out


SCEN = {
    'flood': (flood, 30, lambda i: i.get(429, 0) > 0 and not any(str(k).startswith('5') for k in i)),
    'slowloris': (slowloris, 25, lambda i: i['opened'] > 0),
    'loginflood': (loginflood, 30, lambda i: i.get(429, 0) > 0 and i.get(200, 0) == 0),
    'deepjson': (deepjson, 20, lambda i: i['login'] in (400, 413, 422) and i['save'] in (400, 413, 422) and i['alive'] == 200),
    'bigheaders': (bigheaders, 15, lambda i: all(not v.startswith('HTTP/1.1 200') for v in i.values())),
    'ranges': (ranges, 15, lambda i: i['10000-parts'] in (200, 400, 416, 431) and i['size'] < 200000),
    'uploads': (uploads, 30, lambda i: i.get(200, 0) <= 1 and i.get(500, 0) == 0),
    'hostpath': (hostpath, 10, lambda i: i['evil-host'] == 400 and i['traversal'] == 404 and i['pdfjs-traversal'] == 404
                 and i['media-guess'] in (401, 404) and i['no-csrf-save'] == 403),
}


async def main():
    for name, (fn, secs, good) in SCEN.items():
        if ONLY and name not in ONLY:
            continue
        info, times, fails = await during(fn, secs)
        ok_user = fails == 0 and times and sorted(times)[int(len(times) * .95)] < 1.5
        ck(f'{name}: attack handled', good(info), json.dumps(info, default=str)[:200])
        ck(f'{name}: signed-in person kept working', ok_user, f'{summary(times)} fails={fails}')
    print(f'{sum(RES)}/{len(RES)} passed')

asyncio.run(main())
