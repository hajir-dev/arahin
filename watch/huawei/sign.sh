#!/bin/bash
# Signs watch/out/Arahin-Huawei-unsigned.{hap,app}. The key material stays outside the repository.
# "sign.sh debug" signs watch/out/debug/Arahin-Huawei-unsigned.bin and packs it into a HAP for DevEco Assistant.
set -eu
cd "$(dirname "$0")/.."
mode="${1:-release}"
case "$mode" in
  release) keys=HuaweiRelease; folder=out ;;
  debug) keys=HuaweiDebug; folder=out/debug ;;
  *) echo "Pilihan: release atau debug" >&2; exit 1 ;;
esac
material="${ARAHIN_HUAWEI_KEYS:-$HOME/Library/Application Support/Arahin/$keys}"
sdk="${HOS_SDK_HOME:-$HOME/Library/Huawei/Sdk}"
out="${ARAHIN_HUAWEI_OUT:-$PWD/$folder}"
lib="$sdk/HarmonyOS-NEXT-DP0/base/toolchains/lib"
sign() { java -cp "$lib/hap-sign-tool.jar" huawei/Sign.java "$material" "$out" "$mode"; }
# The password comes from the macOS Keychain when it is stored there. Otherwise Sign.java asks for it.
entry=(-s Arahin-Huawei-Release -a arahin-watch)
if security find-generic-password "${entry[@]}" > /dev/null 2>&1; then
  set -o pipefail
  security find-generic-password "${entry[@]}" -w | sign
else
  sign
fi
if [ "$mode" = debug ]; then
  java -jar "$lib/app_packing_tool.jar" --mode hap --force true --bin-path "$out/Arahin-Huawei-signed.bin" --out-path "$out/Arahin-Huawei-debug.hap"
fi
