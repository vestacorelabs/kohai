#!/usr/bin/env bash
# Kohai: build the two files of a GitHub release:
#   ./make-release.sh            -> release/kohai-vX.Y.zip, release/SHA256SUMS and, with the key, SHA256SUMS.sig
# The app's source (android/) stays out of the server's file: servers take the built app from the release (get-app.sh).
# A zip of the whole repository works as a release too: install.sh does not use android/.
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
# the one .pem that belongs in it: the public key that update.sh checks the next release with
( cd .. && [ -f "$NAME/app/update_key.pem" ] && zip -q -X "$OUT/kohai-v$VER.zip" "$NAME/app/update_key.pem" || true )
( cd "$OUT" && sha256sum "kohai-v$VER.zip" > SHA256SUMS )
# signed with the maintainer's key (python3 tools/release.py keygen, once): installations that carry
# app/update_key.pem update only to a release signed with it
KEYDIR="${KOHAI_RELEASE_DIR:-$HOME/.kohai-release}"
if [ -f "$KEYDIR/signing.key" ]; then
  python3 tools/release.py sign-file "$OUT/SHA256SUMS"
  [ -f app/update_key.pem ] || echo "app/update_key.pem is missing: python3 tools/release.py update-key, then build again."
else
  echo "Not signed: no key in $KEYDIR (python3 tools/release.py keygen, once)."
fi
echo "Release v$VER:"
cat "$OUT/SHA256SUMS"
echo "Upload everything in $OUT to the release tagged v$VER."
