#!/usr/bin/env bash
# Makes a .pkg from the bundle, on a Mac. Run "packaging/bundle.sh macos-arm64" first.
#
#   packaging/macos.sh arm64     creates target/release/scrum-macos-arm64.pkg
set -euo pipefail
cd "$(dirname "$0")/.."
cpu=${1:?Usage: packaging/macos.sh <arm64>}
sdk=$(echo target/bundle/scrum-*)
version=${sdk#target/bundle/scrum-}
work=$PWD/target/macos

# SCRUM lives in /usr/local/scrum. /usr/local/bin is on the PATH of every Mac.
rm -rf "$work"
mkdir -p "$work/root/usr/local/bin" "$work/scripts" "$work/pages"
cp -R "$sdk" "$work/root/usr/local/scrum"
rm -rf "$work/root/usr/local/scrum/installers"
ln -s ../scrum/bin/scrum "$work/root/usr/local/bin/scrum"
cp packaging/macos/preinstall "$work/scripts/"
chmod +x "$work/scripts/preinstall"
cp LICENSE "$work/pages/LICENSE.txt"
cp packaging/macos/conclusion.html "$work/pages/"

pkgbuild --root "$work/root" --scripts "$work/scripts" --identifier com.mityjohn.scrum --version "${version%%-*}" \
    --install-location / "$work/scrum.pkg"
sed -e "s/@CPU@/$cpu/" -e "s/@VERSION@/$version/g" packaging/macos/distribution.xml >"$work/distribution.xml"
productbuild --distribution "$work/distribution.xml" --resources "$work/pages" --package-path "$work" \
    "target/release/scrum-macos-$cpu.pkg"
ls -l target/release
