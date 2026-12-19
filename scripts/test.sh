#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/tests
javac --release 17 -encoding UTF-8 -d build/tests core/*.java desktop/*.java tests/*.java
java -cp build/tests org.zamcan.zamlink.SessionTest "$@"
