#!/bin/sh
# Bundles the «Огляд ТЗ» 3D scene into ../src/main/assets/overview3d (needs node; three is pinned to 0.160.0).
set -e
cd "$(dirname "$0")"
[ -d node_modules/three ] || npm install --no-save three@0.160.0 esbuild@0.24.0
{ cat head.js; cat src/*.js; } > entry.js
npx esbuild entry.js --bundle --minify --charset=utf8 --format=iife --legal-comments=inline --target=chrome90 --outfile=../src/main/assets/overview3d/rz.js
cp index.html ../src/main/assets/overview3d/index.html
rm entry.js
