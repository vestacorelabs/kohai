#!/usr/bin/env bash
# Kohai: update to the newest release in one command, from the installed folder:
#   sudo ./update.sh
# Like Armonico: the newest GitHub release must carry the zip (kohai-vX.Y.zip, as the publisher names it, or
# kohai-server.zip, as make-release.sh named it before 1.0) and SHA256SUMS.
# The zip is checked against SHA256SUMS (and against the hash in the signed status file, when there is one).
# .env is kept, the folder is replaced, and install.sh runs (it takes a backup first). /var/lib/kohai is not touched.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
# shellcheck source=ui.sh
. ./ui.sh
[ "$(id -u)" -eq 0 ] || die "Run it with sudo: sudo ./update.sh"
for p in curl unzip python3; do command -v "$p" >/dev/null || { apt-get update -qq && apt-get install -y -qq "$p"; }; done
# A copy of the repository (git clone) updates with git: the newest code of its branch, then the install, which keeps
# .env and the data and takes a backup first. The release ZIP below is for an install from the ZIP.
if [ -d .git ] && command -v git >/dev/null; then
  OWNER="$(stat -c %U .git)"
  step "Updating the copy of the repository (git pull)"
  if [ "$OWNER" != "root" ]; then sudo -u "$OWNER" git pull --ff-only || die "git pull failed. Local changes in this folder? git status shows them."
  else git pull --ff-only || die "git pull failed. Local changes in this folder? git status shows them."; fi
  exec ./install.sh
fi
REPO="${KOHAI_REPO:-vestacorelabs/kohai}"
HERE="$(pwd)"; NAME="$(basename "$HERE")"; PARENT="$(dirname "$HERE")"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
CUR="$(sed -n 's/^VERSION = "\(.*\)".*/\1/p' app/version.py)"

API="${KOHAI_RELEASE_API:-https://api.github.com/repos/$REPO/releases/latest}"
TAG="$(curl -fsSL --proto '=https' --tlsv1.2 --max-time 30 "$API" \
      | python3 -c 'import json,sys; print(json.load(sys.stdin).get("tag_name",""))' 2>/dev/null)" || die "Could not reach GitHub."
[ -n "$TAG" ] || die "There is no release yet."
NEW="${TAG#v}"
kv "Installed" "$CUR"; kv "Newest" "$NEW"
if [ "$NEW" = "$CUR" ]; then
  # the same version, but GitHub may have put a newer Android app on it since the install (get-app.sh)
  app_sum() { sha256sum "web/app/kohai-$CUR.apk" 2>/dev/null | cut -d' ' -f1 || true; }
  A="$(app_sum)"; ./get-app.sh >/dev/null 2>&1 || true
  if [ "$A" != "$(app_sum)" ]; then ok "A newer Android app for this version. Putting it on the server."; exec ./install.sh; fi
  ok "Already up to date."; exit 0
fi

BASE="${KOHAI_RELEASE_BASE:-https://github.com/$REPO/releases/download}/$TAG"
ZIP=""
for z in "kohai-$TAG.zip" kohai-server.zip; do
  if curl -fsSL --proto '=https' --tlsv1.2 --max-time 300 -o "$TMP/$z" "$BASE/$z"; then ZIP="$z"; break; fi
done
[ -n "$ZIP" ] || die "The download of $TAG failed (no kohai-$TAG.zip or kohai-server.zip in the release)."
curl -fsSL --proto '=https' --tlsv1.2 --max-time 30 -o "$TMP/SHA256SUMS" "$BASE/SHA256SUMS" \
  || die "The release $TAG has no SHA256SUMS. Not updating."
( cd "$TMP" && grep " $ZIP\$" SHA256SUMS | sha256sum -c --status - ) \
  || die "$ZIP does not match SHA256SUMS. Not updating."
ok "$TAG downloaded, and it matches SHA256SUMS"
GOT="$(sha256sum "$TMP/$ZIP" | cut -d' ' -f1)"

# A signed status file that names a hash for this version must agree as well.
python3 - "$GOT" "$NEW" <<'PY' || die "The package does not match the signed status file. Not updating."
import base64, json, os, sys, urllib.request
got, new = sys.argv[1], sys.argv[2]
# release_key.pub is JSON {"ed25519": b64, ...} (app/licensing.py), or a bare base64 key in the first format. No key,
# no status file or no cryptography here: SHA256SUMS alone decides. A key and a status whose signature fails: stop
# (the JSON key never parsed, so the check never ran)
try:
    text = open("app/release_key.pub").read().strip()
    raw = json.loads(text)["ed25519"] if text.startswith("{") else text
    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey
    key = Ed25519PublicKey.from_public_bytes(base64.b64decode(raw))
    env = json.loads(urllib.request.urlopen(os.environ.get("KOHAI_STATUS_URL",
          "https://raw.githubusercontent.com/vestacorelabs/kohai/main/status.json"), timeout=20).read())
except Exception:
    sys.exit(0)
try:
    key.verify(base64.b64decode(env["sig"]), env["payload"].encode())
    p = json.loads(env["payload"])
except Exception:
    print("The status file's signature does not match the release key.", file=sys.stderr)
    sys.exit(1)
if p.get("latest") == new and p.get("sha256") and p["sha256"] != got:
    sys.exit(1)
PY

unzip -q "$TMP/$ZIP" -d "$TMP/x"
NEWDIR="$(find "$TMP/x" -mindepth 1 -maxdepth 1 -type d | head -1)"
[ -f "$NEWDIR/install.sh" ] || die "The package has no install.sh."
[ -f .env ] && cp .env "$NEWDIR/.env"
rm -rf "$PARENT/$NAME.old"; mv "$HERE" "$PARENT/$NAME.old"; mv "$NEWDIR" "$PARENT/$NAME"
cd "$PARENT/$NAME" && chmod +x install.sh update.sh make-release.sh && ./install.sh
note "The previous folder is kept as $PARENT/$NAME.old"
