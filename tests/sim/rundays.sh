#!/bin/bash
# rundays.sh FROM TO : moves the clock to 08:30 of each simulated day and runs that day's work
for d in $(seq $1 $2); do
  t=$(python3 -c "import datetime,zoneinfo;print(datetime.datetime(2026,12,14,8,30,tzinfo=zoneinfo.ZoneInfo('Asia/Jerusalem')).timestamp()+($d-1)*86400)")
  echo $t > /tmp/sim_clock
  for i in $(seq 1 60); do grep -q "^$t" /tmp/sim_clock.done 2>/dev/null && break; sleep 0.5; done
  echo "day $d clock: $(cat /tmp/sim_clock.done)"
  timeout 280 python3 "$(dirname "$0")"/twoweeks.py http://127.0.0.1:8960 Sim-Admin-Pass-2026 $d $t > /tmp/simday_$d.json 2>/tmp/simday_$d.err
  python3 - $d <<'PY'
import json,sys
d=sys.argv[1]
try:
    o=json.load(open(f'/tmp/simday_{d}.json'))
except Exception as e:
    print('day',d,'CRASH',open(f'/tmp/simday_{d}.err').read()[-600:]); sys.exit()
print('day',d,'done',len(o['done']),'| failed',o['failed'],'| errors',o['errors'][:3],'| 5xx',o['server'][:3],'| 403',o['denied'][:3],'| notes',o['notes'])
PY
done
