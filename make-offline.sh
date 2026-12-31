#!/usr/bin/env bash
# Kohai: a package for a network with no internet at all (air-gapped). Run it on a machine WITH internet and Docker,
# from the unzipped folder:
#   sudo ./make-offline.sh
# It builds the server image, downloads both language models (checked against the same SHA-256 as install.sh), and
# writes ~/kohai-server-offline.zip: this folder plus offline/kohai-image.tar.gz and offline/models/.
# On the isolated machine (Docker already installed there), the usual commands then need nothing from outside:
#   cd ~ && rm -rf ~/kohai && unzip -q ~/kohai-server-offline.zip -d ~ && cd ~/kohai && sudo ./install.sh
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
# shellcheck source=ui.sh
. ./ui.sh
[ "$(id -u)" -eq 0 ] || die "Run it with sudo: sudo ./make-offline.sh"
command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1 || die "Docker is needed on this machine to build the package."
UI_LOG=/var/log/kohai-offline.log
VER="$(sed -n 's/^VERSION = "\(.*\)".*/\1/p' app/version.py)"
show_logo "$VER" "An offline package"
command -v zip >/dev/null 2>&1 || run "Installing zip" sh -c 'apt-get update -qq && apt-get install -y -qq zip'
mkdir -p offline/models/bge-m3 offline/models/minilm
cp /etc/ssl/certs/ca-certificates.crt host-ca.crt 2>/dev/null || : > host-ca.crt
run --soft "The newest Android app" ./get-app.sh || note "The Android app was not downloaded. An app that is already here stays; to add one: sudo kohai app FILE.apk"
# the image of this exact folder, with the same base and checks as install.sh
run "The Python base image" docker pull -q python:3.13-slim
BUILD_ARGS=()
for v in HTTP_PROXY HTTPS_PROXY NO_PROXY http_proxy https_proxy no_proxy; do val="${!v:-}"; [ -n "$val" ] && BUILD_ARGS+=(--build-arg "$v=$val"); done
run "The server image" docker build "${BUILD_ARGS[@]}" -t kohai:local .
run "Saving the image" sh -c 'docker save kohai:local | gzip -1 > offline/kohai-image.tar.gz'
get() {  # url, file, sha256
  if echo "$3  $2" | sha256sum -c --status 2>/dev/null; then return 0; fi
  curl -fsSL --connect-timeout 15 --retry 2 "$1" -o "$2.part" && echo "$3  $2.part" | sha256sum -c --status && mv "$2.part" "$2"
}
models() {
  local b="https://huggingface.co/Xenova/bge-m3/resolve/4de13258303883538bd53b696b452bf8099f0858"
  get "$b/onnx/model_quantized.onnx" offline/models/bge-m3/model.onnx 0826f8c1ab9edf1801db86c61919d4d108e8bfc0b809ec823ad366882ff0b77d || return 1
  get "$b/tokenizer.json" offline/models/bge-m3/tokenizer.json 6710678b12670bc442b99edc952c4d996ae309a7020c1fa0096dd245c2faf790 || return 1
  local m="https://huggingface.co/sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2/resolve/main"
  # the small model's file depends on the processor of the machine that will run it (as in install.sh)
  case "${KOHAI_OFFLINE_ARCH:-$(uname -m)}" in
    aarch64|arm64) get "$m/onnx/model_qint8_arm64.onnx" offline/models/minilm/model.onnx 783fea82d71a58179b830a4dbd2d58447e640609e98eedf9ffa12622d375a672 || return 1 ;;
    *)             get "$m/onnx/model_quint8_avx2.onnx" offline/models/minilm/model.onnx 98a01d88b7de996cdea58c32ca71208c09968d143798814b2ea09d3439dc334f || return 1 ;;
  esac
  get "$m/tokenizer.json" offline/models/minilm/tokenizer.json 2c3387be76557bd40970cec13153b3bbf80407865484b209e655e5e4729076b8 || return 1
}
run "The language models" models
U="${SUDO_USER:-root}"; H="$(getent passwd "$U" | cut -d: -f6)"; H="${H:-/root}"; OUT="$H/kohai-server-offline.zip"
NAME="$(basename "$(pwd)")"
run "The package" sh -c "cd .. && rm -f '$OUT' && zip -q -r -X -0 '$OUT' '$NAME' -x '$NAME/.env' '$NAME/host-ca.crt' '$NAME/data/*' '$NAME/**/__pycache__/*'"
chown "$U": "$OUT" 2>/dev/null || true
ok "The offline package: $OUT ($(du -h "$OUT" | cut -f1))"
note "Copy it to the isolated machine. Docker has to be installed there first (Docker's .deb packages, docs/installation.md, \"A network with no internet\")."
