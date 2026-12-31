#!/bin/sh
# shots.sh "specs" "langs" "looks": draws app screens into $KOHAI_WORK/shots (see env.sh)
# a spec is NAME:Main:home, NAME:Page:people, NAME:Post:ID ... ; NAME is a state file saved by state.py
. "$(dirname "$0")/env.sh"
"$HERE/sync_shot.sh"
rm -f "$KOHAI_WORK"/shots/*.png
cd "$KOHAI_WORK/shotapp" && timeout "${SHOT_TIMEOUT:-900}" gradle -I "$KOHAI_WORK/mirror.gradle" --no-daemon -q testDebugUnitTest --tests '*Shots*' "-PshotsOnly=$1" "-PshotsEnd=${SHOT_END:-0}" "-PshotsTap=${SHOT_TAP:-}" "-PshotsServer=${SHOT_SERVER:-}" "-PshotsLang=${2:-he,en}" "-PshotsLooks=${3:-material:light,fluent:dark,nothing:light,liquid:dark}" > "$KOHAI_WORK/shot.log" 2>&1
echo EXIT $?; grep -E "^e:" "$KOHAI_WORK/shot.log" | head; ls "$KOHAI_WORK/shots" | wc -l
