#!/usr/bin/env bash
# Installs, runs, upgrades and removes the .deb and the .rpm, each in a clean container. Needs docker or podman.
set -euo pipefail
cd "$(dirname "$0")/.."
cpu=${1:?Usage: packaging/test-linux.sh <x64|arm64>}
docker=$(command -v docker || command -v podman)
run='test "$(scrum /examples/HelloWorld.scrum | head -c 5)" = Hello && scrum --version && test ! -e /opt/scrum/installers'
gone='test ! -e /opt/scrum && test ! -e /usr/bin/scrum'

try() { # image, install, install again, remove
    echo "=== $1"
    "$docker" run --rm -v "$PWD/target/release:/release:ro" -v "$PWD/development/examples:/examples:ro" "$1" \
        sh -euc "$2; $run; $3; $run; $4; $gone; echo DONE"
}
try debian:stable-slim "dpkg -i /release/scrum-linux-$cpu.deb" "dpkg -i /release/scrum-linux-$cpu.deb" "dpkg -r scrum-language" &
deb=$!
try fedora:latest "dnf install -y -q /release/scrum-linux-$cpu.rpm" "dnf reinstall -y -q /release/scrum-linux-$cpu.rpm" "dnf remove -y -q scrum-language" &
rpm=$!
wait $deb
wait $rpm
