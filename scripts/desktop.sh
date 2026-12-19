#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/desktop dist
javac --release 17 -encoding UTF-8 -d build/desktop core/*.java desktop/*.java
jar --create --file dist/ZamLink.jar --main-class org.zamcan.zamlink.Main -C build/desktop . ui
