"""200 sign-ins only, all within the same 2 seconds: how fast the server lets a crowd in."""
import asyncio, json, random, statistics, sys, time
import httpx
B = sys.argv[1]; N = int(sys.argv[2])
H = {"X-Kohai": "1", "Content-Type": "application/json"}
async def one(i, out):
    async with httpx.AsyncClient(base_url=B, timeout=120, headers=H) as c:
        await asyncio.sleep(random.random() * 2)
        t = time.time()
        r = await c.post("/api/auth/login", content=json.dumps({"username": f"user{i}", "password": "Load-Test-Pass-2026"}))
        out.append(((time.time() - t) * 1000, r.status_code))
async def main():
    out = []; t = time.time()
    await asyncio.gather(*[one(i, out) for i in range(2, N + 2)])
    ms = sorted(x for x, _ in out)
    print(f"{N} sign-ins in {time.time()-t:.1f} s, median {statistics.median(ms):.0f} ms, p95 {ms[int(len(ms)*.95)]:.0f} ms, codes { {c: sum(1 for _, x in out if x == c) for c in set(x for _, x in out)} }")
asyncio.run(main())
