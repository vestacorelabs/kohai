#!/usr/bin/env bash
# Kohai: build the two files of a GitHub release, like Armonico:
#   ./make-release.sh            -> release/kohai-vX.Y.zip and release/SHA256SUMS (the names the publisher uses)
# The app's source (android/) stays out of the server's file: the built app is already in web/app/kohai.apk.
# Upload both to a release whose tag is "v" + the version in app/version.py (for example v1.0).
# update.sh refuses a release without SHA256SUMS, or one whose hash does not match.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
VER="$(sed -n 's/^VERSION = "\(.*\)".*/\1/p' app/version.py)"
[ -n "$VER" ] || { echo "No version in app/version.py"; exit 1; }
OUT="$(pwd)/release"; NAME="$(basename "$(pwd)")"
rm -rf "$OUT"; mkdir -p "$OUT"
( cd .. && zip -q -r -X "$OUT/kohai-v$VER.zip" "$NAME" \
    -x "$NAME/release/*" "$NAME/dist/*" "$NAME/data/*" "$NAME/backups/*" "$NAME/.env" "$NAME/**/__pycache__/*" \
       "$NAME/.pytest_cache/*" "$NAME/.git/*" "$NAME/android/*" "$NAME/shots/*" "$NAME/offline/*" "$NAME/*.old" "$NAME/app/release_key.pub" "$NAME/**/*.pem" "$NAME/**/*.key" )
( cd "$OUT" && sha256sum "kohai-v$VER.zip" > SHA256SUMS )
echo "Release v$VER:"
cat "$OUT/SHA256SUMS"
echo "Upload $OUT/kohai-v$VER.zip and $OUT/SHA256SUMS to the release tagged v$VER."
