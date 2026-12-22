#!/usr/bin/env bash
# Everything for signing the app on GitHub, in one run (WSL): makes the app's signing key with a random password,
# sets the 4 secrets of .github/workflows/android.yml in the repository, and saves the key and its password in
# Windows (Documents\Kohai signing key) as the backup. The only step left to a person: approving GitHub's sign-in
# in the browser, the first time.
set -euo pipefail

REPO="${KOHAI_REPO:-vestacorelabs/kohai}"
ALIAS="kohai"

# 1. the tools: gh (GitHub's command line, from GitHub's own package source) and keytool
if ! command -v gh >/dev/null; then
  echo "== Installing gh"
  sudo mkdir -p -m 755 /etc/apt/keyrings
  curl -fsSL https://cli.github.com/packages/githubcli-archive-keyring.gpg | sudo tee /etc/apt/keyrings/githubcli-archive-keyring.gpg >/dev/null
  sudo chmod go+r /etc/apt/keyrings/githubcli-archive-keyring.gpg
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/githubcli-archive-keyring.gpg] https://cli.github.com/packages stable main" \
    | sudo tee /etc/apt/sources.list.d/github-cli.list >/dev/null
  sudo apt-get update -qq && sudo apt-get install -y -qq gh
fi
command -v keytool >/dev/null || { echo "== Installing keytool"; sudo apt-get install -y -qq openjdk-17-jre-headless; }

# 2. GitHub sign-in, once: the code is copied, the browser opens, paste it and approve
if ! gh auth status >/dev/null 2>&1; then
  echo "== GitHub sign-in: the code is copied to the clipboard and the browser opens. Paste the code and approve."
  export BROWSER=explorer.exe GH_BROWSER=explorer.exe
  gh auth login --hostname github.com --git-protocol https --web --clipboard
fi
ME="$(gh api user --jq .login)"
echo "== Signed in to GitHub as $ME"
# the secrets live in the repository, so it has to exist: a new one starts private and empty (publishing pushes the
# code into it and makes it public)
if ! gh repo view "$REPO" >/dev/null 2>&1; then
  if [ "${REPO%%/*}" != "$ME" ] && ! gh api "orgs/${REPO%%/*}" >/dev/null 2>&1; then
    echo "$REPO is not reachable from the account $ME. Sign in as ${REPO%%/*}:  gh auth login --web"; exit 1
  fi
  echo "== $REPO does not exist yet: creating it (private, empty)"
  gh repo create "$REPO" --private --description "Kohai: a team's knowledge in one place. Site, server and Android app." >/dev/null
fi

# 3. the key, with a random password nobody has to type
WIN="$(wslpath "$(cmd.exe /c 'echo %USERPROFILE%' 2>/dev/null | tr -d '\r')")/Documents/Kohai signing key"
mkdir -p "$WIN"
KS="$WIN/vesta-core-labs-kohai.keystore"
if [ -f "$KS" ] && [ -f "$WIN/password.txt" ]; then
  echo "== Using the key already in $WIN"
  PW="$(cat "$WIN/password.txt")"
else
  echo "== Making the signing key"
  PW="$(head -c 48 /dev/urandom | base64 | tr -d '/+=\n' | head -c 32)"
  KS_PW="$PW" keytool -genkeypair -storetype PKCS12 -keystore "$KS" -alias "$ALIAS" -keyalg RSA -keysize 4096 \
    -validity 10000 -dname "CN=Vesta Core Labs, O=Vesta Core Labs, C=IL" -storepass:env KS_PW -keypass:env KS_PW >/dev/null 2>&1
  printf '%s' "$PW" > "$WIN/password.txt"
fi
KS_PW="$PW" keytool -list -keystore "$KS" -storepass:env KS_PW -alias "$ALIAS" >/dev/null 2>&1 \
  || { echo "The key in $WIN does not open with password.txt. Nothing was sent."; exit 1; }

# 4. the 4 secrets
echo "== Setting the secrets in $REPO"
base64 -w0 "$KS"     | gh secret set ANDROID_KEYSTORE_BASE64   --repo "$REPO"
printf '%s' "$PW"    | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$REPO"
printf '%s' "$ALIAS" | gh secret set ANDROID_KEY_ALIAS         --repo "$REPO"
printf '%s' "$PW"    | gh secret set ANDROID_KEY_PASSWORD      --repo "$REPO"
unset PW

echo
gh secret list --repo "$REPO" | grep ANDROID_ || true
echo "Done. The key and its password are saved in: Documents\\Kohai signing key (keep a copy of that folder)."
explorer.exe "$(wslpath -w "$WIN")" >/dev/null 2>&1 || true
