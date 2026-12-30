#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
python3 ios/engine/prepare.py
bash gradlew -p ios/engine renderJS --no-daemon
cp ios/engine/build/web/art.js ios/web/art.js
if [[ "$(uname)" == Darwin ]]; then
  /usr/bin/sips -z 1024 1024 app/src/main/ic_launcher-playstore.png --out ios/Assets.xcassets/AppIcon.appiconset/Icon.png >/dev/null
fi
