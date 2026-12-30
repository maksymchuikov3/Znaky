#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
python3 ios/engine/prepare.py
bash gradlew -p ios/engine renderJS --no-daemon
cp ios/engine/build/web/art.js ios/web/art.js
