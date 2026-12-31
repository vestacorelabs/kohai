#!/usr/bin/env bash
# Kohai: update to the newest release in one command, from the installed folder:
#   sudo ./update.sh
# It always downloads the newest GitHub release and installs it, also when the version number is the same: a release
# can be published again under its number, with fixes. The release carries kohai-vX.Y.zip and SHA256SUMS, and the zip
# is checked against SHA256SUMS, and SHA256SUMS against its signature when this installation has the key
# (app/update_key.pem). .env is kept, the folder is replaced, and install.sh runs (it takes a backup first).
# /var/lib/kohai is not touched. If install.sh fails, the previous folder is kept for the next try.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
# shellcheck source=ui.sh
. ./ui.sh
[ "$(id -u)" -eq 0 ] || die "Run it with sudo: sudo ./update.sh"
for p in curl unzip python3 openssl; do command -v "$p" >/dev/null || { apt-get update -qq && apt-get install -y -qq "$p"; }; done
# A copy of the repository (git clone) takes the release too. "git pull" cannot follow a release that was published
# again as one new commit. Work that was not committed, and files git does not know, are never moved aside without a word.
if [ -d .git ] && command -v git >/dev/null; then
  OWNER="$(stat -c %U .git)"
  CHANGED="$(sudo -u "$OWNER" git status --porcelain --untracked-files=normal 2>/dev/null | head -5 || true)"
  [ -z "$CHANGED" ] || die "There are local changes in this folder, so it was not replaced: $(printf '%s' "$CHANGED" | tr -s ' \n' ' '). Keep them (git commit or git stash) and run it again, or run sudo ./install.sh to install this copy as it is."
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
# never an older version: the data was already brought to the newer one
[ "$(printf '%s\n%s\n' "$NEW" "$CUR" | sort -V | tail -1)" = "$NEW" ] \
  || die "The release on GitHub ($NEW) is older than the installed version ($CUR). Nothing was changed."
step "Installing $TAG"

BASE="${KOHAI_RELEASE_BASE:-https://github.com/$REPO/releases/download}/$TAG"
ZIP="kohai-$TAG.zip"
curl -fsSL --proto '=https' --tlsv1.2 --max-time 300 -o "$TMP/$ZIP" "$BASE/$ZIP" \
  || die "The download of $TAG failed (no $ZIP in the release, or the connection broke). Nothing was changed."
curl -fsSL --proto '=https' --tlsv1.2 --max-time 30 -o "$TMP/SHA256SUMS" "$BASE/SHA256SUMS" \
  || die "The release $TAG has no SHA256SUMS. Not updating."
( cd "$TMP" && grep -E "[ *]$ZIP\$" SHA256SUMS | sha256sum -c --status - ) \
  || die "$ZIP does not match SHA256SUMS. Not updating."
ok "$TAG downloaded, and it matches SHA256SUMS"
# SHA256SUMS comes from the same place as the package, so by itself it shows only that the file arrived whole.
# An installation that carries the maintainer's key (app/update_key.pem) takes only a release signed with it.
if [ -f app/update_key.pem ]; then
  curl -fsSL --proto '=https' --tlsv1.2 --max-time 30 -o "$TMP/SHA256SUMS.sig" "$BASE/SHA256SUMS.sig" \
    || die "The release $TAG is not signed (no SHA256SUMS.sig). Not updating."
  base64 -d "$TMP/SHA256SUMS.sig" > "$TMP/sig.bin" 2>/dev/null \
    && openssl pkeyutl -verify -pubin -inkey app/update_key.pem -rawin -in "$TMP/SHA256SUMS" -sigfile "$TMP/sig.bin" >/dev/null 2>&1 \
    || die "The release $TAG is not signed with the key of this installation. Not updating."
  ok "The release is signed with the key of this installation"
fi

# Unpacked next to the installed folder, on the same disk: a full disk stops here, before anything is moved,
# and the swap below is a rename that cannot stop half way.
STAGE="$PARENT/.$NAME.update"; rm -rf "$STAGE"; mkdir "$STAGE"
trap 'rm -rf "$TMP" "$STAGE"' EXIT
unzip -q "$TMP/$ZIP" -d "$STAGE" || die "The package did not unpack (is the disk full?). Nothing was changed."
NEWDIR="$(find "$STAGE" -mindepth 1 -maxdepth 1 -type d | head -1)"
[ -n "$NEWDIR" ] && [ -f "$NEWDIR/install.sh" ] || die "The package has no install.sh. Nothing was changed."
[ -f .env ] && cp -p .env "$NEWDIR/.env"
# a copy of the repository is set aside once under a name of its own, so a later update does not delete it
OLD="$PARENT/$NAME.old"; [ -d "$HERE/.git" ] && OLD="$PARENT/$NAME.git-copy.old"
cd "$PARENT"
if [ -f "$HERE/.install-failed" ]; then
  # the last install did not finish: keep the folder that worked before it, and set this one aside
  BACK="$PARENT/$NAME.failed"; rm -rf "$BACK"
else
  BACK="$OLD"; rm -rf "$OLD"
fi
mv "$HERE" "$BACK"
mv "$NEWDIR" "$PARENT/$NAME" || { mv "$BACK" "$HERE"; die "The new folder could not be put in place. The installed one is back as it was."; }
cd "$PARENT/$NAME"
chmod +x ./*.sh 2>/dev/null || true
if ./install.sh; then
  note "The previous folder is kept as $OLD"
else
  touch .install-failed
  die "install.sh stopped (see above). The previous folder is kept as $OLD, and the next update keeps it too."
fi
