#!/bin/sh
# crawl.sh SERVER "specs" [lang]: presses everything on the app's screens against a live server (Crawl.kt).
# A spec is USER:Main:home, USER:Page:people, USER:Post:ID. The presses write, so the server needs demo data of its own.
. "$(dirname "$0")/env.sh"
"$HERE/sync_shot.sh"
rm -f "$KOHAI_WORK/crawl.txt"
cd "$KOHAI_WORK/shotapp" && timeout "${SHOT_TIMEOUT:-900}" gradle -I "$KOHAI_WORK/mirror.gradle" --no-daemon -q testDebugUnitTest --tests '*Crawl*' "-PshotsServer=$1" "-PshotsOnly=$2" "-PshotsLang=${3:-en}" "-PshotsPass=${SHOT_PASS:-Demo-Pass-2026}" > "$KOHAI_WORK/crawl.log" 2>&1
echo EXIT $?; grep -E "^e:" "$KOHAI_WORK/crawl.log" | head; cat "$KOHAI_WORK/crawl.txt"
