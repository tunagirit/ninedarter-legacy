#!/usr/bin/env bash
# CI: ./ci.sh build  or  ./ci.sh phone <version>
set -euo pipefail
cd "$(dirname "$0")"; mkdir -p out
if [ "$1" = build ]; then
  bash build.sh out/ninedarter-legacy-unsigned.apk
  openssl req -x509 -newkey rsa:2048 -nodes -keyout t.key -out t.crt -days 9000 -subj /CN=test -sha1 2>/dev/null
  node sign.mjs out/ninedarter-legacy-unsigned.apk out/test.apk t.key t.crt
  BT=$(ls -d "$ANDROID_HOME"/build-tools/3[5-9].* | grep -v rc | sort -V | tail -1); "$BT/apksigner" verify --min-sdk-version 2 -v out/test.apk | head -8
else
  bash test/phone.sh "$2" out/test.apk
fi
