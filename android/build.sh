#!/bin/bash
set -eu
cd "$(dirname "$0")"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/36.0.0:$PATH"
version=0.17.0
if [ ! -f debug.jks ]; then
  keytool -genkeypair -keystore debug.jks -storepass android -keypass android -alias local -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Arahin Local Debug"
fi
# Xiaomi publishes its SDK only inside this sample, linked from the interconnect page of its documentation.
sdk=libs/xms-wearable-lib_1.4_release.aar
if [ ! -f "$sdk" ]; then
  mkdir -p libs
  work=$(mktemp -d)
  curl -fsSL -o "$work/demo.zip" https://cdn.cnbj3-fusion.fds.api.mi-img.com/quickapp-vela/interconnect_dev_test_demo.zip
  unzip -p "$work/demo.zip" "interconnect_dev_test_demo/$sdk" > "$work/sdk.aar"
  echo "9c40fd1c5409bb948523d503af71e2978ae522c35636afe7d64f474c0f6bc195  $work/sdk.aar" | shasum -a 256 -c -
  mv "$work/sdk.aar" "$sdk"
  rm -r "$work"
fi
./gradlew --console plain checkNavigation assembleDebug "$@"
node ../watch/test.mjs
mkdir -p out
cp build/outputs/apk/debug/Arahin-debug.apk "out/Arahin-v$version.apk"
cp wear/build/outputs/apk/debug/wear-debug.apk "out/Arahin-WearOS-v$version.apk"
for apk in "out/Arahin-v$version.apk" "out/Arahin-WearOS-v$version.apk"; do apksigner verify --verbose "$apk"; done
