#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/tests
javac --release 17 -encoding UTF-8 -d build/tests core/*.java desktop/*.java tests/*.java
cp -R ui build/tests/
node tests/ui.cjs
node tests/motion.cjs
