# Installing SCRUM

No Java and no administrator rights needed: SCRUM brings its own Java (about 20 MB to download).

## With a wizard

From version 2.2. Download the file for your computer from the
[latest release](https://github.com/janvanwassenhove/scrum/releases/latest) and open it:

| File | For |
|---|---|
| `scrum-setup-windows-x64.exe` | Windows, also on ARM. Only for you, or for everyone on the computer |
| `scrum-macos-arm64.pkg` | Macs with Apple silicon. Can follow some hours after a release |
| `scrum-linux-x64.deb`, `scrum-linux-arm64.deb` | Debian, Ubuntu: `sudo apt install ./scrum-linux-x64.deb` |
| `scrum-linux-x64.rpm`, `scrum-linux-arm64.rpm` | Fedora, openSUSE: `sudo dnf install ./scrum-linux-x64.rpm` |

On Windows the wizard also lets you run `.scrum` files with a double click. The window stays open until you press a key.

The files are not signed yet; see the [code signing policy](CODE-SIGNING.md). Windows shows *Windows protected your PC*: choose
*More info* and *Run anyway*. On a Mac, open *System Settings*, *Privacy & Security* and choose *Open Anyway*. The
checksum of every file is in `SHA256SUMS.txt`.

**Upgrade or repair:** open the newer file, or the same one again. **Remove:** in *Installed apps* on Windows, with
`sudo apt remove scrum-language` or `sudo dnf remove scrum-language`, and on a Mac with:

```sh
sudo rm -rf /usr/local/scrum /usr/local/bin/scrum && sudo pkgutil --forget com.mityjohn.scrum
```

## With one command

**Windows**, in PowerShell:

```powershell
irm https://github.com/janvanwassenhove/scrum/releases/latest/download/install.ps1 | iex
```

**Linux and macOS**:

```sh
curl -fsSL https://github.com/janvanwassenhove/scrum/releases/latest/download/install.sh | sh
```

Open a new terminal and check it with `scrum --version`.

The installer checks the download against its published checksum, puts SCRUM in your own profile and adds the `scrum`
command to your PATH. Run the same command again to **upgrade**. This works from version 2.1.0.

## With Homebrew

On every Mac, also with an Intel processor, and on Linux. Homebrew installs Java with it:

```sh
brew tap janvanwassenhove/scrum https://github.com/janvanwassenhove/scrum
brew install janvanwassenhove/scrum/scrum-language
```

Upgrade with `brew upgrade scrum-language` and remove with `brew uninstall scrum-language`.

## By hand

Download the file for your computer from the [releases](https://github.com/janvanwassenhove/scrum/releases), extract it
and run `installers\install.bat` (double-click) or `installers/install.sh`. No internet connection is needed.

You can also skip the installer: `bin\scrum.bat` or `bin/scrum` works from wherever you extracted it.

| File | For |
|---|---|
| `scrum-windows-x64.zip` | Windows, also on ARM |
| `scrum-linux-x64.tar.gz`, `scrum-linux-arm64.tar.gz` | Linux |
| `scrum-macos-arm64.tar.gz` | Macs with Apple silicon. Can follow some hours after a release; until then the installer uses the portable version |
| `scrum-portable.zip`, `scrum-portable.tar.gz` | Everything else. Needs [Java 25 or newer](https://adoptium.net) |

## Options

| Windows | Linux, macOS | |
|---|---|---|
| `-Dir D:\scrum` | `--dir ~/scrum` | Where to install. Default: `%LOCALAPPDATA%\Programs\SCRUM` or `~/.local/scrum` |
| `-Version 2.1.0` | `--version 2.1.0` | A specific version |
| `-NoPath` | `--no-path` | Do not change your PATH |
| `-Uninstall` | `--uninstall` | Remove SCRUM |

To use options without downloading the script first:

```powershell
& ([scriptblock]::Create((irm https://github.com/janvanwassenhove/scrum/releases/latest/download/install.ps1))) -Dir D:\scrum
```

```sh
curl -fsSL https://github.com/janvanwassenhove/scrum/releases/latest/download/install.sh | sh -s -- --dir ~/scrum
```

## Uninstall

Did you use the wizard? See [above](#with-a-wizard). Otherwise run `installers\uninstall.bat` or `installers/install.sh --uninstall` in the folder where SCRUM is installed. Your own
files in that folder and your settings in `~/.scrum` are kept.

## Coming from SCRUM 2.0 or older

The old installer could leave entries behind. Remove these by hand once:

- The old folder, for example `C:\scrum` or `/opt/scrum`, and the link `/usr/local/bin/scrum`.
- The old `...\bin` entries in your PATH, and `SCRUM_HOME`. SCRUM no longer needs that variable.

## Build from source

You need a JDK 25 or newer and Maven.

```bash
git clone https://github.com/janvanwassenhove/scrum.git
cd scrum
mvn package
development/scrum.sh development/examples/HelloWorld.scrum     # Windows: development\scrum.bat
packaging/bundle.sh linux-x64                                   # optional: an SDK with Java inside
```

After `bundle.sh`, `packaging/linux.sh x64`, `packaging/macos.sh arm64` or `packaging/windows/build.ps1` makes the installer.

## Troubleshooting

- **`scrum` is not found**: open a new terminal. An editor with a built-in terminal needs a restart.
- **`UnsupportedClassVersionError`**: you use the portable version with an older Java. Use the file for your computer,
  or install Java 25 or newer.
- **An old version starts**: `where scrum` (Windows) or `which -a scrum` shows which one comes first in your PATH. Did you
  install SCRUM both with the command and with a `.deb`, `.rpm` or `.pkg`? Remove one of them.
