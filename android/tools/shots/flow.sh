#!/bin/sh
# flow.sh SERVER [PUBLIC_SERVER]: the app's own saves against a live server (Flow.kt). The tests write, so give them a server
# with fresh demo data of its own (tests/e2e/prep.py Demo-Pass-2026), over HTTPS, with the SHA-256 fingerprint of its
# certificate in $KOHAI_WORK/fp.txt. With PUBLIC_SERVER (prep_pub.py), its own fingerprint goes in $KOHAI_WORK/fp_pub.txt.
. "$(dirname "$0")/env.sh"
"$HERE/sync_shot.sh"
cd "$KOHAI_WORK/shotapp" && timeout "${SHOT_TIMEOUT:-900}" gradle -I "$KOHAI_WORK/mirror.gradle" --no-daemon -q testDebugUnitTest --tests '*Flow*' --tests '*Saves*' --tests '*Finds*' --tests '*Opens*' --tests '*Prints*' --tests '*StartTest*' --tests '*QuickSwitches*' --tests '*TagTest*' --tests '*KeyboardTest*' --tests '*TwinTest*' --tests '*LearnTest*' "-PshotsServer=$1" "-PshotsPub=${2:-}" "-PshotsPass=${SHOT_PASS:-Demo-Pass-2026}" > "$KOHAI_WORK/flow.log" 2>&1
echo EXIT $?
# signing up in the app runs on the main looper without the test rule, so it gets a run of its own
[ -n "${2:-}" ] && { timeout 300 gradle -I "$KOHAI_WORK/mirror.gradle" --no-daemon -q testDebugUnitTest --tests '*SignUp*' "-PshotsServer=$1" "-PshotsPub=$2" >> "$KOHAI_WORK/flow.log" 2>&1; echo SIGNUP EXIT $?; }
python3 - <<'PY'
import glob, html, re
for f in [x for x in glob.glob('app/build/test-results/testDebugUnitTest/*.xml') if 'Shots' not in x and 'CheckTable' not in x]:
    s = open(f).read()
    for m in re.finditer(r'<testcase name="([^"]+)"[^>]*?(/>|>(\s*<failure[^>]*>(.*?)</failure>)?)', s, re.S):
        print('FAIL' if m.group(3) else 'PASS', m.group(1), html.unescape(m.group(4)[:500]) if m.group(3) else '')
PY
