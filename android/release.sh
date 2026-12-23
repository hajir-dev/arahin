#!/bin/bash
# Builds the phone and Wear OS apps signed with the release key. The key stays outside the repository, its password in the macOS Keychain.
set -eu
cd "$(dirname "$0")"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/36.0.0:$PATH"
export ARAHIN_ANDROID_KEY="${ARAHIN_ANDROID_KEY:-$HOME/Library/Application Support/Arahin/AndroidRelease/arahin-android.p12}"
version=$(sed -n "s/^ *versionName '\(.*\)'/\1/p" build.gradle)
[ -f libs/xms-wearable-lib_1.4_release.aar ] || { echo "Jalankan build.sh sekali untuk mengunduh SDK Xiaomi" >&2; exit 1; }
ARAHIN_ANDROID_PASSWORD=$(security find-generic-password -s Arahin-Android-Release -a arahin-android -w)
export ARAHIN_ANDROID_PASSWORD
# No daemon, so no process keeps the password after the build.
./gradlew --no-daemon --console plain checkNavigation assembleRelease "$@"
unset ARAHIN_ANDROID_PASSWORD
mkdir -p out
cp build/outputs/apk/release/Arahin-release.apk "out/Arahin-v$version-release.apk"
cp wear/build/outputs/apk/release/wear-release.apk "out/Arahin-WearOS-v$version-release.apk"
# The Huawei watch app only accepts the phone app whose certificate is in phone.js.
want=$(sed -n "s/^export var FINGERPRINT = '\(.*\)'/\1/p" ../watch/entry/src/main/js/default/pages/index/phone.js)
for apk in "out/Arahin-v$version-release.apk" "out/Arahin-WearOS-v$version-release.apk"; do
  got=$(apksigner verify --print-certs "$apk" | sed -n 's/.*certificate SHA-256 digest: //p' | head -1 | tr a-f A-F)
  [ "$got" = "$want" ] || { echo "$apk: sertifikat $got tidak sama dengan phone.js" >&2; exit 1; }
  echo "$apk: $got"
done
