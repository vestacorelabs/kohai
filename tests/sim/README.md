# Two weeks of work, simulated

The real server (uvicorn, SQLite, HTTP) with a clock the simulation moves, a real SMTP inbox, and every role in its
own browser at the simulated date.

```bash
pip install time-machine aiosmtpd
python3 tests/sim/sink.py /tmp/smtp.log 2525 &                       # the test inbox
KOHAI_DATA=/tmp/sim python3 tests/e2e/prep_empty.py Sim-Admin-Pass-2026  # then set the org mail server to 127.0.0.1:2525, "none"
TZ=Asia/Jerusalem KOHAI_DATA=/tmp/sim KOHAI_STATUS_CHECK=0 python3 tests/sim/harness.py 8960 &
echo 1797229800 > /tmp/sim_clock                                    # 14.12.2026 08:30
python3 tests/sim/day1.py http://127.0.0.1:8960 Sim-Admin-Pass-2026  # day 1: tests/e2e/fullday.py, codes read from the inbox
bash tests/sim/rundays.sh 2 14                                       # days 2-14, each at 08:30 after the night's jobs
```

Each day prints what every role did, failed actions, page errors, server errors and refusals.
