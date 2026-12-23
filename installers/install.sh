#!/bin/sh
# Installs SCRUM for the current user. No root and no Java needed.
#
#   curl -fsSL https://github.com/janvanwassenhove/scrum/releases/latest/download/install.sh | sh
#
# Options (with a pipe: ... | sh -s -- --dir ~/scrum):
#   --dir DIR        where to install (default: ~/.local/scrum)
#   --version X.Y.Z  a specific version instead of the latest
#   --no-path        do not touch ~/.local/bin or your shell profile
#   --uninstall      remove SCRUM again
#
# From an extracted SDK it installs that SDK instead of downloading.
set -eu

main() {
    dir=${SCRUM_INSTALL_DIR:-$HOME/.local/scrum}
    version=latest
    path=yes
    action=install
    while [ $# -gt 0 ]; do
        case $1 in
            --dir) [ $# -ge 2 ] || fail "--dir needs a folder"; dir=$2; shift ;;
            --version) [ $# -ge 2 ] || fail "--version needs a number"; version=${2#v}; shift ;;
            --no-path) path=no ;;
            --uninstall) action=uninstall ;;
            *) fail "unknown option $1" ;;
        esac
        shift
    done
    case $dir in /*) ;; *) dir=$(pwd)/$dir ;; esac

    if [ $action = uninstall ]; then
        uninstall
        return
    fi
    if [ -d "$dir" ] && [ -n "$(ls -A "$dir")" ] && ! is_scrum "$dir"; then
        fail "$dir is not empty and is not a SCRUM installation. Choose another folder with --dir."
    fi

    tmp=$(mktemp -d)
    trap 'rm -rf "$tmp"' EXIT
    here=
    case $0 in */install.sh | install.sh) here=$(cd "$(dirname "$0")/.." && pwd) ;; esac
    if [ -n "$here" ] && [ -f "$here/lib/scrum.jar" ]; then
        sdk=$here
    else
        download
    fi
    [ -d "$sdk/runtime" ] || check_java
    chmod +x "$sdk/bin/scrum"
    "$sdk/bin/scrum" --version >/dev/null || fail "SCRUM does not start on this computer. Nothing was changed."

    if [ "$sdk" != "$dir" ]; then
        remove_files
        mkdir -p "$dir"
        cp -R "$sdk/." "$dir/"
    fi
    [ $path = no ] || add_to_path

    echo
    "$dir/bin/scrum" --version | head -n 1
    echo "Installed in $dir"
    echo "Try it:  scrum \"$dir/examples/HelloWorld.scrum\""
    if [ $path = yes ] && [ "$(command -v scrum || true)" != "$HOME/.local/bin/scrum" ]; then
        echo "Open a new terminal first, so that it finds the 'scrum' command."
    fi
}

fail() {
    echo "SCRUM IMPEDIMENT: $*" >&2
    exit 1
}

is_scrum() {
    ls "$1"/lib/scrum*.jar >/dev/null 2>&1
}

download() {
    command -v curl >/dev/null 2>&1 || fail "curl is needed to download SCRUM"
    releases=${SCRUM_RELEASES_URL:-https://github.com/janvanwassenhove/scrum/releases}
    if [ "$version" = latest ]; then base=$releases/latest/download; else base=$releases/download/v$version; fi

    case $(uname -s) in Linux) os=linux ;; Darwin) os=macos ;; *) os=other ;; esac
    case $(uname -m) in x86_64 | amd64) cpu=x64 ;; arm64 | aarch64) cpu=arm64 ;; *) cpu=other ;; esac
    curl -fsSL "$base/SHA256SUMS.txt" -o "$tmp/SHA256SUMS.txt" ||
        fail "cannot download SCRUM $version from $base (this installer needs version 2.1.0 or newer)"
    file=scrum-$os-$cpu.tar.gz
    grep -q "[ *]$file\$" "$tmp/SHA256SUMS.txt" || file=scrum-portable.tar.gz # no bundled Java for this computer

    echo "Downloading $file..."
    curl -fL --progress-bar "$base/$file" -o "$tmp/$file" || fail "cannot download $base/$file"
    expected=$(grep "[ *]$file\$" "$tmp/SHA256SUMS.txt" | cut -d ' ' -f 1)
    if command -v sha256sum >/dev/null 2>&1; then
        actual=$(sha256sum "$tmp/$file" | cut -d ' ' -f 1)
    else
        actual=$(shasum -a 256 "$tmp/$file" | cut -d ' ' -f 1)
    fi
    [ -n "$expected" ] && [ "$expected" = "$actual" ] || fail "the download is damaged (checksum mismatch). Nothing was changed."

    mkdir "$tmp/sdk"
    tar -xzf "$tmp/$file" -C "$tmp/sdk" --strip-components=1
    sdk=$tmp/sdk
}

check_java() {
    command -v java >/dev/null 2>&1 || fail "there is no bundled Java for this computer. Install Java 25 or newer first: https://adoptium.net"
    major=$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)
    [ "${major:-0}" -ge 25 ] || fail "SCRUM needs Java 25 or newer, and this computer has Java ${major:-unknown}: https://adoptium.net"
}

# Only what the SDK put there: the folder may hold programs of the user.
remove_files() {
    for item in bin lib runtime examples docs installers LICENSE README.md ROADMAP.md uninstall.sh; do
        rm -rf "${dir:?}/$item"
    done
}

add_to_path() {
    mkdir -p "$HOME/.local/bin"
    link=$HOME/.local/bin/scrum
    if [ -e "$link" ] && [ ! -L "$link" ]; then
        fail "$link already exists and is not a link. Remove it, or use --no-path."
    fi
    ln -sf "$dir/bin/scrum" "$link"
    case :$PATH: in *":$HOME/.local/bin:"*) return ;; esac
    case ${SHELL:-} in
        */zsh) profile=$HOME/.zshrc ;;
        */bash) if [ "$(uname -s)" = Darwin ]; then profile=$HOME/.bash_profile; else profile=$HOME/.bashrc; fi ;;
        */fish) echo "Run once:  fish_add_path ~/.local/bin"; return ;;
        *) profile=$HOME/.profile ;;
    esac
    if ! grep -qs 'Added by the SCRUM installer' "$profile"; then
        # shellcheck disable=SC2016
        printf '\nexport PATH="$HOME/.local/bin:$PATH" # Added by the SCRUM installer\n' >>"$profile"
        echo "Added ~/.local/bin to your PATH in $profile"
    fi
}

uninstall() {
    is_scrum "$dir" || fail "there is no SCRUM installation in $dir. Use --dir if it is somewhere else."
    remove_files
    rmdir "$dir" 2>/dev/null || echo "Kept $dir, because it contains other files."
    link=$HOME/.local/bin/scrum
    if [ -L "$link" ] && [ "$(readlink "$link")" = "$dir/bin/scrum" ]; then rm "$link"; fi
    echo "SCRUM is removed. Your settings in ~/.scrum are kept."
}

main "$@" # last line, so that a half-downloaded script does nothing
