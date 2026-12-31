#!/usr/bin/env bash
# Kohai: the newest signed Android app of this version, from the GitHub release, for the server's /app page.
# GitHub builds and signs the app by itself when its code changes (.github/workflows/android.yml) and puts it on the
# release with its SHA-256, so nobody replaces a file by hand. install.sh and make-offline.sh run this before the
# server image is built. The package itself holds no app, unless make-offline.sh built it. With no connection, or no
# app on the release, an app that is already here stays in use.
# It is kept beside that one under its own name, so a git clone stays clean for the next "git pull".
# The SHA-256 comes from the same release, so it only shows the file arrived whole. What shows it is Kohai's app is the
# certificate it is signed with (tools/apkcert.py): an APK signed with any other key is not used. A fork that signs
# with its own key sets KOHAI_APK_CERT to that certificate's SHA-256.
set -uo pipefail
cd "$(dirname "$(readlink -f "$0")")" || exit 1
VER="$(sed -n 's/^VERSION = "\(.*\)".*/\1/p' app/version.py)"; [ -n "$VER" ] || exit 1
URL="${KOHAI_APP_URL:-https://github.com/${KOHAI_REPO:-vestacorelabs/kohai}/releases/download/v$VER}/kohai-android-$VER.apk"
OUT="web/app/kohai-$VER.apk"; mkdir -p web/app
CERT="${KOHAI_APK_CERT:-7dc26c92576fd41e0430aa9552db73bb8a5920aabce206679877c9480ca74a13}"
ours() { python3 tools/apkcert.py "$1" "$CERT"; }
for f in web/app/kohai-*.apk; do [ "$f" = "$OUT" ] || rm -f "$f"; done   # the app of an older version
SUM="$(curl -fsSL --connect-timeout 5 --max-time 15 "$URL.sha256" 2>/dev/null | cut -d' ' -f1)"
printf '%s' "$SUM" | grep -qE '^[0-9a-f]{64}$' || { echo "No app on the release, or no connection: the app was not downloaded."; exit 1; }
if echo "$SUM  $OUT" | sha256sum -c --status 2>/dev/null && ours "$OUT"; then echo "The newest app is already here."; exit 0; fi
if curl -fsSL --connect-timeout 5 --max-time 90 "$URL" -o "$OUT.part" && echo "$SUM  $OUT.part" | sha256sum -c --status; then
  ours "$OUT.part" || { rm -f "$OUT.part" "$OUT"; echo "The app on the release is not signed with Kohai's certificate, so it is not used."; exit 1; }
  chmod 644 "$OUT.part" && mv "$OUT.part" "$OUT" && echo "The newest app: $OUT"; exit 0
fi
rm -f "$OUT.part"; echo "The app did not download whole, so it is not used."; exit 1
