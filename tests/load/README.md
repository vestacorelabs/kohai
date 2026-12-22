# Load test

200 people sign in and work at the same time (polls, votes, comments, posts). Run against a test copy,
never against real data: `seed.py` writes 200 people and 300 posts into the database folder it is given.

```
export KOHAI_DATA=/tmp/loaddata KOHAI_TIMING=1 MALLOC_ARENA_MAX=2
python3 tests/load/seed.py
uvicorn app.main:app --port 8611 &
python3 tests/load/load.py http://127.0.0.1:8611 200 3              # everyone within 2 seconds (worst case)
ARRIVE=60 python3 tests/load/load.py http://127.0.0.1:8611 200 3    # arrivals spread over a minute
python3 tests/load/burst.py http://127.0.0.1:8611 200               # sign-ins only
```

Every seeded person's password is `Load-Test-Pass-2026`. `KOHAI_TIMING=1` adds `/api/timing`
(administrator only) with the time spent inside the server; leave it off in real use.
