# Installing SCRUM

No Java and no administrator rights needed: SCRUM brings its own Java (about 20 MB to download).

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

Run `installers\uninstall.bat` or `installers/install.sh --uninstall` in the folder where SCRUM is installed. Your own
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

## Troubleshooting

- **`scrum` is not found**: open a new terminal. An editor with a built-in terminal needs a restart.
- **`UnsupportedClassVersionError`**: you use the portable version with an older Java. Use the file for your computer,
  or install Java 25 or newer.
- **An old version starts**: `where scrum` (Windows) or `which -a scrum` shows which one comes first in your PATH.
