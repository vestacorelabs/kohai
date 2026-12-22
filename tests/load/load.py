"""Load test: 200 people sign in and work at the same time.

Each person: signs in, loads the data, then for a few rounds: polls, votes, comments, and sometimes
writes a post or answers a question. Reports latency per action, errors, and the server's memory.

  python3 load.py http://127.0.0.1:8611 [people] [rounds]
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

B = sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8611"
N = int(sys.argv[2]) if len(sys.argv) > 2 else 200
ROUNDS = int(sys.argv[3]) if len(sys.argv) > 3 else 3
PW = "Load-Test-Pass-2026"
H = {"X-Kohai": "1", "Content-Type": "application/json"}
lat = {}
codes = {}


def note(kind, t0, r):
    lat.setdefault(kind, []).append(time.time() - t0)
    codes.setdefault(kind, {}).setdefault(r.status_code if r is not None else "exc", 0)
    codes[kind][r.status_code if r is not None else "exc"] += 1


async def call(c, kind, method, path, **kw):
    t0 = time.time()
    try:
        r = await c.request(method, path, **kw)
    except Exception:
        note(kind, t0, None)
        return None
    note(kind, t0, r)
    return r


got = []


async def person(i, sent):
    async with httpx.AsyncClient(base_url=B, timeout=120, headers=H) as c:
        await asyncio.sleep(random.random() * float(os.environ.get('ARRIVE', '2')))  # spread of arrivals, seconds
        r = await call(c, "login", "POST", "/api/auth/login", content=json.dumps({"username": f"user{i}", "password": PW}))
        if not r or r.status_code != 200:
            return
        r = await call(c, "load", "GET", "/api/state")
        if not r or r.status_code != 200:
            return
        j = r.json()
        v, D = j["v"], j["D"]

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
        for rnd in range(ROUNDS):
            await asyncio.sleep(random.random() * 3)
            r = await call(c, "poll", "GET", f"/api/state?have={v}", headers={**H, "X-Kohai-Poll": "1"})
            if r is not None and r.status_code == 200:
                got.append(len(r.content))
                merge(r.json())
            posts = [p["id"] for p in D["extra"]]
            if not posts:
                continue
            pid = random.choice(posts)
            action = random.random()
            if action < 0.4:
                D["votes"] = dict(D.get("votes") or {}, **{pid: 1})
                kind = "vote"
            elif action < 0.8:
                D.setdefault("comments", {}).setdefault(pid, []).append([me["display"], f"הערה {i}-{rnd}"])
                kind = "comment"
            else:
                nid = f"n{i}x{rnd}"
                D["extra"].insert(0, {"id": nid, "type": "question", "lang": "he", "title": f"שאלה מ-{i}", "body": "למה המדפסת לא מגיבה?",
                                      "tags": [], "unit": me["units"][0], "vis": "org", "by": me["display"], "d": "3.12.2026"})
                kind = "post"
            # the page compares with what it got; here we know which part we changed (keeps the load generator light,
            # so it does not take the CPU the server needs on the same machine)
            part = {"vote": ["votes"], "comment": ["comments"], "post": ["extra"]}[kind]
            part = {k: D[k] for k in part}
            body = json.dumps({"base": v, "D": part, "partial": 1})
            sent.append(len(body))
            r = await call(c, kind, "POST", "/api/state", content=body)
            if r is not None and r.headers.get("content-type", "").startswith("application/json"):
                merge(r.json())


def rss():
    try:
        pid = subprocess.check_output(["pgrep", "-f", "uvicorn app.main"]).split()[0].decode()
        return int(open(f"/proc/{pid}/status").read().split("VmRSS:")[1].split()[0]) // 1024
    except Exception:
        return None


async def main():
    sent = []
    before = rss()
    t0 = time.time()
    await asyncio.gather(*[person(i, sent) for i in range(2, 2 + N)])
    took = time.time() - t0
    print(f"{N} people, {ROUNDS} rounds, {took:.1f} s, server memory {before} MB -> {rss()} MB, "
          f"save size median {statistics.median(sent) // 1024 if sent else 0} KB, poll answer median {statistics.median(got) // 1024 if got else 0} KB")
    for k in ("login", "load", "poll", "vote", "comment", "post"):
        if k in lat:
            xs = sorted(lat[k])
            p = lambda q: xs[min(len(xs) - 1, int(q * len(xs)))]  # noqa: E731
            print(f"  {k:8} n={len(xs):4}  median {statistics.median(xs) * 1000:6.0f} ms  p95 {p(.95) * 1000:6.0f} ms  "
                  f"max {xs[-1] * 1000:6.0f} ms  codes {codes[k]}")

asyncio.run(main())

async def timings():
    async with httpx.AsyncClient(base_url=B, timeout=60, headers=H) as c:
        await c.post("/api/auth/login", content=json.dumps({"username": "admin", "password": PW}))
        r = await c.get("/api/timing")
        if r.status_code == 200:
            print("time inside the server:")
            for k, x in sorted(r.json().items()):
                print(f"  {k:28} n={x['n']:4}  median {x['median_ms']:5} ms  p95 {x['p95_ms']:5} ms")

asyncio.run(timings())
