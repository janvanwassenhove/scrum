#!/usr/bin/env bash
# Makes a .deb and an .rpm from the bundle. Run "packaging/bundle.sh linux-x64" first. Needs dpkg-deb and rpmbuild.
#
#   packaging/linux.sh x64     creates target/release/scrum-linux-x64.deb and .rpm
set -euo pipefail
cd "$(dirname "$0")/.."
cpu=${1:?Usage: packaging/linux.sh <x64|arm64>}
case $cpu in x64) deb=amd64 rpm=x86_64 ;; arm64) deb=arm64 rpm=aarch64 ;; *) echo "Unknown cpu $cpu" >&2; exit 1 ;; esac

sdk=$(echo target/bundle/scrum-*)
version=${sdk#target/bundle/scrum-}
version=${version//-/\~} # 2.2.0-rc.1 comes before 2.2.0
work=$PWD/target/linux
summary="The SCRUM programming language, with its own Java"

# SCRUM lives in /opt/scrum, and /usr/bin/scrum is a link to it.
rm -rf "$work"
mkdir -p "$work/root/opt" "$work/root/usr/bin" "$work/root/usr/share/mime/packages"
cp -R "$sdk" "$work/root/opt/scrum"
rm -rf "$work/root/opt/scrum/installers" # the package manager does that
ln -s /opt/scrum/bin/scrum "$work/root/usr/bin/scrum"
cat >"$work/root/usr/share/mime/packages/scrum.xml" <<XML
<?xml version="1.0" encoding="UTF-8"?>
<mime-info xmlns="http://www.freedesktop.org/standards/shared-mime-info">
  <mime-type type="text/x-scrum">
    <comment>SCRUM program</comment>
    <sub-class-of type="text/plain"/>
    <glob pattern="*.scrum"/>
  </mime-type>
</mime-info>
XML
chmod -R u=rwX,go=rX "$work/root"

mkdir "$work/root/DEBIAN"
cat >"$work/root/DEBIAN/control" <<CONTROL
Package: scrum-language
Version: $version
Architecture: $deb
Maintainer: The SCRUM project <noreply@github.com>
Installed-Size: $(du -sk "$work/root/opt" | cut -f 1)
Depends: libc6
Section: interpreters
Priority: optional
Homepage: https://github.com/janvanwassenhove/scrum
Description: $summary
 A language that business and developers can both read, with epics, user stories
 and acceptance criteria.
CONTROL
dpkg-deb --root-owner-group --build "$work/root" "target/release/scrum-linux-$cpu.deb"
rm -rf "$work/root/DEBIAN"

cat >"$work/scrum.spec" <<SPEC
Name: scrum-language
Version: $version
Release: 1
Summary: $summary
License: GPL-3.0-only
URL: https://github.com/janvanwassenhove/scrum
AutoReqProv: no
Requires: glibc
%global __os_install_post %{nil}
%global debug_package %{nil}
%global _build_id_links none
%description
A language that business and developers can both read, with epics, user stories
and acceptance criteria.
%install
mkdir -p %{buildroot}
cp -a $work/root/. %{buildroot}/
%files
%defattr(-,root,root,-)
/opt/scrum
/usr/bin/scrum
/usr/share/mime/packages/scrum.xml
SPEC
rpmbuild -bb --quiet --target "$rpm" --define "_topdir $work/rpm" "$work/scrum.spec"
cp "$work"/rpm/RPMS/*/*.rpm "target/release/scrum-linux-$cpu.rpm"
ls -l target/release
