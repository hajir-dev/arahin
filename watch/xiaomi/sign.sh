#!/bin/bash
# The watch app must carry the same key as the phone app. The files stay on this computer.
set -eu
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
work=$(mktemp -d); trap 'rm -r "$work"' EXIT
"$JAVA_HOME/bin/keytool" -importkeystore -srckeystore ../../android/debug.jks -srcstorepass android -srcalias local -destkeystore "$work/key.p12" -deststoretype pkcs12 -deststorepass android -noprompt
umask 077
for kind in debug release; do
  mkdir -p "sign/$kind"
  openssl pkcs12 -in "$work/key.p12" -passin pass:android -nodes -nocerts | openssl pkcs8 -topk8 -nocrypt > "sign/$kind/private.pem"
  openssl pkcs12 -in "$work/key.p12" -passin pass:android -nokeys | openssl x509 > "sign/$kind/certificate.pem"
done
