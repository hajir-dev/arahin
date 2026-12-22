#!/bin/sh
set -eu
cd "$(dirname "$0")"
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
javac -encoding UTF-8 -d "$temp" Panduan.java Uji.java
java -cp "$temp" Uji
