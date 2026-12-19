#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf build/desktop
mkdir -p build/desktop dist
javac --release 17 -encoding UTF-8 -d build/desktop core/*.java desktop/*.java
jar --create --date=2026-12-19T00:00:00Z --file dist/ZamLink.jar --main-class org.zamcan.zamlink.Main -C build/desktop . ui
