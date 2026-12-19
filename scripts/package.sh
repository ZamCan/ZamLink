#!/usr/bin/env bash
# Packaging host: Linux x86-64, JDK 21, zip, unzip, Go.
set -euo pipefail
cd "$(dirname "$0")/.."
scripts/desktop.sh
root="$PWD"
stage=build/packages
mkdir -p "$stage"
case "$1" in
  linux)
    app="$stage/ZamLink-Linux"
    if [ ! -d "$app/runtime" ]; then
        mkdir -p "$app"
        jlink --add-modules java.desktop,jdk.httpserver,jdk.crypto.ec,java.naming,jdk.unsupported,java.management \
            --no-man-pages --no-header-files --strip-debug --compress=zip-6 --output "$app/runtime"
        "$app/runtime/bin/java" --version
        test -x "$app/runtime/bin/keytool"
    fi
    install -m755 desktop/ZamLink "$app/ZamLink"
    cp dist/ZamLink.jar desktop/START.txt "$app/"
    tar -C "$stage" -czf dist/ZamLink-Linux-x64.tar.gz ZamLink-Linux
    ;;
  windows)
    app="$stage/ZamLink-Windows"
    mkdir -p "$app"
    if [ ! -d "$app/runtime" ]; then
        : "${WINDOWS_JRE_ZIP:?Supply the verified Temurin 21.0.13.1+2 Windows x64 JRE ZIP}"
        checksum=e15ee1e54a5a3b38027a09cedfa87bc3348d7dd3ce50866dd3d9671d7fffc6c1
        echo "$checksum  $WINDOWS_JRE_ZIP" | sha256sum -c -
        unzip -qo "$WINDOWS_JRE_ZIP" -d "$stage"
        mv "$stage/jdk-21.0.13.1+2-jre" "$app/runtime"
    fi
    test -f "$app/runtime/bin/keytool.exe"
    GOOS=windows GOARCH=amd64 CGO_ENABLED=0 go build -trimpath -ldflags="-s -w -H windowsgui" -o "$app/ZamLink.exe" desktop/launcher_windows.go
    cp dist/ZamLink.jar desktop/START.txt "$app/"
    (cd "$stage"; zip -qr "$root/dist/ZamLink-Windows-x64.zip" ZamLink-Windows)
    ;;
  *) echo 'Use linux or windows' >&2; exit 2 ;;
esac
