"""The real server (app.main under uvicorn, real SQLite, real HTTP) with a clock the simulation moves forward.

  KOHAI_DATA=/tmp/sim python3 harness.py PORT

Writing an epoch to /tmp/sim_clock moves the server's clock there (time-machine, ticking from that moment), then runs
what the server's background loops would have run by then: the daily and weekly emails and a backup when one is due.
The result is written to /tmp/sim_clock.done.
"""
import os
import sys
import threading
import time

import time_machine
import uvicorn

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
from app import backup, db, main, notify  # noqa: E402

CLOCK, DONE = "/tmp/sim_clock", "/tmp/sim_clock.done"
trav = [None]


def jobs():
    name = main.brand()["name"]
    notify.weekly(name)
    notify.daily(name)
    if backup.due(time.time(), int(db.get_meta("last_backup", "0"))):
        backup.run_backup()


def watch():
    last = None
    while True:
        try:
            v = open(CLOCK).read().strip()
        except OSError:
            v = ""
        if v and v != last:
            # every hour between the last clock and the new one, as the server's loops would have woken (the nightly
            # backup at its hour, the daily and weekly emails at theirs), then the new time itself
            steps = [float(last) + 3600 * k for k in range(1, 49)] if last else []
            steps = [s for s in steps if s < float(v)] + [float(v)]
            err = ""
            for s in steps:
                if trav[0]:
                    trav[0].stop()
                trav[0] = time_machine.travel(s, tick=True)
                trav[0].start()
                try:
                    jobs()
                except Exception as e:  # reported to the simulation, which fails the day
                    err += repr(e) + " "
            last = v
            open(DONE, "w").write(v + " " + err)
        time.sleep(0.3)


for f in (CLOCK, DONE):
    if os.path.exists(f):
        os.remove(f)
threading.Thread(target=watch, daemon=True).start()
uvicorn.run(main.app, host="127.0.0.1", port=int(sys.argv[1]), log_level="warning")
