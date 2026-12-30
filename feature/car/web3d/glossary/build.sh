#!/bin/sh
# Bundles the moving pictures of «Словник водія» into ../../src/main/assets/glossary3d (needs node; three is pinned to 0.160.0).
set -e
cd "$(dirname "$0")"
[ -d node_modules/three ] || npm install --no-save three@0.160.0 esbuild@0.24.0
npx esbuild src/main.js --bundle --minify --charset=utf8 --format=iife --legal-comments=inline --target=chrome70 --outfile=../../src/main/assets/glossary3d/scenes.js
cp index.html ../../src/main/assets/glossary3d/index.html
