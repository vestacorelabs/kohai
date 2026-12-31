#!/bin/sh
# check_table.sh TEXTS.json OUT.json: the app's content check on a list of texts (CheckTable.kt), for check_table.py
. "$(dirname "$0")/env.sh"
"$HERE/sync_shot.sh"
cd "$KOHAI_WORK/shotapp" && timeout "${SHOT_TIMEOUT:-900}" gradle -I "$KOHAI_WORK/mirror.gradle" --no-daemon -q testDebugUnitTest --tests '*CheckTable*' "-PcheckTexts=$1" "-PcheckOut=$2" > "$KOHAI_WORK/chk.log" 2>&1
