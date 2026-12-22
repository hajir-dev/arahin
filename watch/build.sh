#!/bin/bash
# Builds the Amazfit and Xiaomi watch apps, and the Garmin app when the Connect IQ SDK is on the PATH.
set -eu
cd "$(dirname "$0")"
mkdir -p out
(cd zepp && npm install --ignore-scripts --no-audit --no-fund && npx zeus build < /dev/null)
cp zepp/dist/*.zab out/Arahin-Amazfit.zab
[ -f xiaomi/sign/debug/private.pem ] || bash xiaomi/sign.sh
(cd xiaomi && npm install --ignore-scripts --no-audit --no-fund && npx aiot build < /dev/null)
cp xiaomi/dist/*.debug.*.rpk out/Arahin-Xiaomi.rpk
if command -v monkeyc > /dev/null; then
  [ -f garmin/developer_key.der ] || openssl genrsa 4096 | openssl pkcs8 -topk8 -nocrypt -outform DER -out garmin/developer_key.der
  for device in fr255 fr255m fr265 fr965 venu3 vivoactive6; do
    monkeyc -f garmin/monkey.jungle -y garmin/developer_key.der -d "$device" -o "out/Arahin-Garmin-$device.prg"
  done
else
  echo "Garmin dilewati: monkeyc dari Connect IQ SDK belum ada"
fi
