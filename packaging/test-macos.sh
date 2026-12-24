#!/usr/bin/env bash
# Installs, upgrades, runs and removes the .pkg. It needs sudo and is meant for the Mac of the GitHub workflow.
set -euo pipefail
cd "$(dirname "$0")/.."
pkg=target/release/scrum-macos-${1:?Usage: packaging/test-macos.sh <arm64>}.pkg
[ ! -e /usr/local/scrum ] || { echo "SCRUM is already installed. This test is not for a computer that is in use." >&2; exit 1; }

sudo installer -pkg "$pkg" -target /
/usr/local/bin/scrum development/examples/HelloWorld.scrum | grep Hello
sudo touch /usr/local/scrum/lib/old.jar /usr/local/scrum/mine.txt
sudo installer -pkg "$pkg" -target /
/usr/local/bin/scrum --version
[ ! -e /usr/local/scrum/lib/old.jar ] && [ -e /usr/local/scrum/mine.txt ]

sudo rm -rf /usr/local/scrum /usr/local/bin/scrum # as in docs/SDK-INSTALLATION.md
sudo pkgutil --forget com.mityjohn.scrum
echo DONE
