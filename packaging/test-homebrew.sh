#!/usr/bin/env bash
# Installs, tests and removes the formula in the folder Formula with Homebrew, as a user would.
set -euo pipefail
cd "$(dirname "$0")/.."
export HOMEBREW_NO_AUTO_UPDATE=1 HOMEBREW_NO_ENV_HINTS=1
command -v brew >/dev/null || eval "$(/home/linuxbrew/.linuxbrew/bin/brew shellenv)"
name=janvanwassenhove/scrum

brew tap "$name" "$PWD"
cp Formula/scrum-language.rb "$(brew --repository "$name")/Formula/" # also when it is not committed yet
brew style "$name/scrum-language"
brew install "$name/scrum-language"
brew test "$name/scrum-language"
"$(brew --prefix)/bin/scrum" --version
"$(brew --prefix)/bin/scrum" --test development/examples/Invoice.scrum
brew uninstall scrum-language
brew untap "$name"
echo "Homebrew works"
