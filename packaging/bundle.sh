#!/usr/bin/env bash
# Makes an SDK with its own Java inside, for the platform this runs on. Run "mvn package" first.
#
#   packaging/bundle.sh windows-x64     creates target/release/scrum-windows-x64.zip
#   packaging/bundle.sh linux-x64       creates target/release/scrum-linux-x64.tar.gz
set -euo pipefail
cd "$(dirname "$0")/.."
platform=${1:?Usage: packaging/bundle.sh <os>-<cpu>}

rm -rf target/bundle
mkdir -p target/bundle target/release
tar -xzf target/scrum-language-*-sdk.tar.gz -C target/bundle
sdk=$(basename target/bundle/scrum-*)

# What SCRUM uses of Java: the basics and the HTTP client for #INTENT.
jlink --add-modules java.base,java.net.http --strip-debug --no-header-files --no-man-pages --compress zip-6 \
    --output "target/bundle/$sdk/runtime"

if [[ $platform == windows-* ]]; then
    test -n "$("target/bundle/$sdk/bin/scrum.bat" --version)"
    jar --create --no-manifest --file "target/release/scrum-$platform.zip" -C target/bundle "$sdk"
else
    "target/bundle/$sdk/bin/scrum" --version
    tar -czf "target/release/scrum-$platform.tar.gz" -C target/bundle "$sdk"
fi
ls -l target/release
