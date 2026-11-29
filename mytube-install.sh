#!/usr/bin/env bash
# Builds the MyTube release (R8-optimized, signed with release.keystore) for 64-bit ARM phones only
# and installs it on the phone connected over adb as com.mytube.app. Usage: ./mytube-install.sh
set -e
cd "$(dirname "$0")"
./gradlew :app:assembleFossRelease -Pmytube.abis=arm64-v8a --console=plain
adb install -r app/build/outputs/apk/foss/release/app-foss-arm64-v8a-release.apk
