"""300 people at once, 200 requests each (60,000 in all), with what the server costs while it happens.

Each person signs in, loads the page and the data, then makes the rest of the 200 requests with a short pause between them:
mostly checks for news (as an open page does), page changes, votes, comments and new posts. Every second the server's
CPU and memory are sampled from /proc, so the result says what a machine needs, not only how fast the answers were.

  python3 tests/load/mixed.py http://127.0.0.1:8612 [people] [requests_each] [pause_seconds]
"""
import asyncio
import json
import os
import random
import statistics
import subprocess
import sys
import time

import httpx

B = sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8612"
N = int(sys.argv[2]) if len(sys.argv) > 2 else 300
REQ = int(sys.argv[3]) if len(sys.argv) > 3 else 200
PAUSE = float(sys.argv[4]) if len(sys.argv) > 4 else 1.5
PW = "Load-Test-Pass-2026"
H = {"X-Kohai": "1", "Content-Type": "application/json"}
lat, codes = {}, {}


async def call(c, kind, method, path, **kw):
    t0 = time.time()
    try:
        r = await c.request(method, path, **kw)
        code = r.status_code
    except Exception:
        r, code = None, "exc"
    lat.setdefault(kind, []).append(time.time() - t0)
    codes.setdefault(kind, {}).setdefault(code, 0)
    codes[kind][code] += 1
    return r


async def person(i):
    async with httpx.AsyncClient(base_url=B, timeout=120, headers=H) as c:
        await asyncio.sleep(random.random() * float(os.environ.get("ARRIVE", "5")))
        r = await call(c, "login", "POST", "/api/auth/login", content=json.dumps({"username": f"user{i}", "password": PW}))
        if not r or r.status_code != 200:
            return
        await call(c, "page", "GET", "/", headers={"Accept-Encoding": "gzip"})
        r = await call(c, "load", "GET", "/api/state")
        if not r or r.status_code != 200:
            return
        j = r.json(); v, D = j["v"], j["D"]

        def merge(j):
            nonlocal v
            if "D" in j:
                D.clear(); D.update(j["D"])
            elif "P" in j:
                for k, x in j["P"].items():
                    if isinstance(x, dict) and "$ids" in x:
                        mp = {r["id"]: r for r in (D.get(k) or []) if isinstance(r, dict) and "id" in r}
                        mp.update(x["$upd"])
                        D[k] = [mp[i] for i in x["$ids"] if i in mp]
                    elif isinstance(x, dict) and "$sub" in x:
                        o = dict(D.get(k) or {}, **x["$sub"])
                        for z in x["$del"]:
                            o.pop(z, None)
                        D[k] = o
                    else:
                        D[k] = x
                for k in j.get("gone") or []:
                    D.pop(k, None)
            else:
                return
            v = j["v"]

        me = next(u for u in D["users"] if u["username"] == f"user{i}")
        for n in range(REQ - 3):
            await asyncio.sleep(random.random() * PAUSE * 2)
            x = random.random()
            if x < 0.60:
                r = await call(c, "poll", "GET", f"/api/state?have={v}", headers={**H, "X-Kohai-Poll": "1"})
                if r is not None and r.status_code == 200:
                    merge(r.json())
                continue
            if x < 0.75:
                await call(c, "page", "GET", random.choice(["/", "/?page=about", "/?page=profile", "/#saved"]), headers={"Accept-Encoding": "gzip"})
                continue
            pid = random.choice([p["id"] for p in D["extra"]])
            if x < 0.85:
                D["votes"] = dict(D.get("votes") or {}, **{pid: 1}); kind = "vote"; part = ["votes"]
            elif x < 0.95:
                D.setdefault("comments", {}).setdefault(pid, []).append([me["display"], f"comment {i}-{n}"]); kind = "comment"; part = ["comments"]
            else:
                D["extra"].insert(0, {"id": f"m{i}x{n}", "type": "question", "lang": "en", "title": f"Question from {i}", "body": "The printer does not answer",
                                      "tags": [], "unit": me["units"][0], "vis": "org", "by": me["display"], "d": "6.12.2026"}); kind = "post"; part = ["extra"]
            r = await call(c, kind, "POST", "/api/state", content=json.dumps({"base": v, "D": {k: D[k] for k in part}, "partial": 1}))
            if r is not None and r.headers.get("content-type", "").startswith("application/json"):
                merge(r.json())


def server_pid():
    port = B.rsplit(":", 1)[1].split("/")[0]
    return subprocess.check_output(["pgrep", "-f", f"uvicorn app.main:app --port {port}"]).split()[0].decode()


samples = []


async def sampler(pid, stop):
    tick = os.sysconf("SC_CLK_TCK")

    def cpu():
        f = open(f"/proc/{pid}/stat").read().rsplit(")", 1)[1].split()
        return (int(f[11]) + int(f[12])) / tick
    last, lt = cpu(), time.time()
    while not stop.is_set():
        await asyncio.sleep(1)
        c, t = cpu(), time.time()
        rss = int(open(f"/proc/{pid}/status").read().split("VmRSS:")[1].split()[0]) // 1024
        samples.append(((c - last) / (t - lt) * 100, rss)); last, lt = c, t
        if len(samples) % 30 == 0:
            done = sum(len(x) for x in lat.values())
            print(f"  .. {len(samples)} s: {done} requests, CPU {samples[-1][0]:.0f}%, memory {rss} MB", flush=True)


async def main():
    pid = server_pid()
    rss0 = int(open(f"/proc/{pid}/status").read().split("VmRSS:")[1].split()[0]) // 1024
    stop = asyncio.Event(); s = asyncio.create_task(sampler(pid, stop))
    t0 = time.time()
    await asyncio.gather(*[person(i) for i in range(2, 2 + N)])
    took = time.time() - t0; stop.set(); await s
    total = sum(len(x) for x in lat.values())
    cpus = sorted(x for x, _ in samples)
    print(f"{N} people x {REQ} requests: {total} requests in {took:.0f} s ({total / took:.0f} per second)")
    print(f"server CPU: average {statistics.mean(cpus):.0f}% of one core, p95 {cpus[int(len(cpus) * .95)]:.0f}%, max {cpus[-1]:.0f}%"
          f" | memory {rss0} MB before, {max(r for _, r in samples)} MB at most, {samples[-1][1]} MB at the end")
    for k in ("login", "page", "load", "poll", "vote", "comment", "post"):
        if k in lat:
            xs = sorted(lat[k])
            print(f"  {k:8} n={len(xs):6}  median {statistics.median(xs) * 1000:6.0f} ms  p95 {xs[int(.95 * len(xs))] * 1000:6.0f} ms  "
                  f"max {xs[-1] * 1000:6.0f} ms  codes {codes[k]}")

asyncio.run(main())
