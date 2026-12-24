#!/usr/bin/env bash
# Writes the winget manifest and the Homebrew formula for a release. docs/RELEASE-PROCESS.md says what to do with them.
#
#   packaging/manifests.sh 2.2.0 <folder with SHA256SUMS.txt> <output folder>
set -euo pipefail
version=${1:?Usage: packaging/manifests.sh <version> <folder with SHA256SUMS.txt> <output folder>}
sums=$2/SHA256SUMS.txt
out=$3
repo=https://github.com/janvanwassenhove/scrum
base=$repo/releases/download/v$version
id=janvanwassenhove.SCRUM

sum() { grep "[ *]$1\$" "$sums" | cut -d ' ' -f 1 | grep -E '^[0-9a-f]{64}$' || { echo "No checksum for $1" >&2; exit 1; }; }
setup=$(sum scrum-setup-windows-x64.exe)
portable=$(sum scrum-portable.tar.gz)

mkdir -p "$out/winget" "$out/homebrew"
cat >"$out/winget/$id.yaml" <<YAML
# yaml-language-server: \$schema=https://aka.ms/winget-manifest.version.1.28.0.schema.json
PackageIdentifier: $id
PackageVersion: $version
DefaultLocale: en-US
ManifestType: version
ManifestVersion: 1.28.0
YAML
cat >"$out/winget/$id.installer.yaml" <<YAML
# yaml-language-server: \$schema=https://aka.ms/winget-manifest.installer.1.28.0.schema.json
PackageIdentifier: $id
PackageVersion: $version
InstallerType: inno
UpgradeBehavior: install
FileExtensions:
- scrum
Commands:
- scrum
Installers:
- Architecture: x64
  Scope: user
  InstallerUrl: $base/scrum-setup-windows-x64.exe
  InstallerSha256: ${setup^^}
  InstallerSwitches:
    Custom: /CURRENTUSER
- Architecture: x64
  Scope: machine
  InstallerUrl: $base/scrum-setup-windows-x64.exe
  InstallerSha256: ${setup^^}
  InstallerSwitches:
    Custom: /ALLUSERS
  ElevationRequirement: elevatesSelf
ManifestType: installer
ManifestVersion: 1.28.0
YAML
cat >"$out/winget/$id.locale.en-US.yaml" <<YAML
# yaml-language-server: \$schema=https://aka.ms/winget-manifest.defaultLocale.1.28.0.schema.json
PackageIdentifier: $id
PackageVersion: $version
PackageLocale: en-US
Publisher: Jan Van Wassenhove
PublisherUrl: https://github.com/janvanwassenhove
PublisherSupportUrl: $repo/issues
PackageName: SCRUM
PackageUrl: $repo
License: GPL-3.0
LicenseUrl: $repo/blob/master/LICENSE
ShortDescription: The SCRUM programming language, with epics, user stories and acceptance criteria.
Tags:
- interpreter
- programming-language
- scrum
ReleaseNotesUrl: $repo/releases/tag/v$version
ManifestType: defaultLocale
ManifestVersion: 1.28.0
YAML
# The portable SDK works on every Mac and on Linux, with the Java of Homebrew.
cat >"$out/homebrew/scrum-language.rb" <<RUBY
class ScrumLanguage < Formula
  desc "Programming language with epics, user stories and acceptance criteria"
  homepage "$repo"
  url "$base/scrum-portable.tar.gz"
  version "$version"
  sha256 "$portable"
  license "GPL-3.0-only"

  depends_on "openjdk"

  def install
    libexec.install "bin", "lib", "examples", "docs"
    (bin/"scrum").write_env_script libexec/"bin/scrum", PATH: "#{Formula["openjdk"].opt_bin}:\$PATH"
  end

  test do
    (testpath/"hello.scrum").write "SAY \"Hello\"\n"
    assert_equal "Hello", shell_output("#{bin}/scrum hello.scrum").strip
  end
end
RUBY
echo "Written to $out"
