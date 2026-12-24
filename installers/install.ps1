# Installs SCRUM for the current user. No administrator rights and no Java needed.
#
#   irm https://github.com/janvanwassenhove/scrum/releases/latest/download/install.ps1 | iex
#
# From an extracted SDK, run installers\install.bat (or this script). It then installs that SDK instead of
# downloading. Works in Windows PowerShell 5.1 and newer. It throws instead of using "exit", because that would
# close the window of someone who used the command above.
param(
    [string]$Dir = $(if ($env:SCRUM_INSTALL_DIR) { $env:SCRUM_INSTALL_DIR } else { "$env:LOCALAPPDATA\Programs\SCRUM" }),
    [string]$Version = 'latest',
    [switch]$NoPath,
    [switch]$Uninstall
)

function Test-Scrum([string]$Folder) { Test-Path "$Folder\lib\scrum*.jar" }

# Only what the SDK put there: the folder may hold programs of the user.
function Remove-ScrumFiles([string]$Folder) {
    foreach ($item in 'bin', 'lib', 'runtime', 'examples', 'docs', 'installers', 'LICENSE', 'README.md', 'ROADMAP.md', 'uninstall.bat', 'uninstall.ps1') {
        $path = Join-Path $Folder $item
        if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path -Recurse -Force -ErrorAction Stop }
    }
}

# Works on the raw registry value, so that entries such as %USERPROFILE%\bin stay as they are.
function Set-ScrumPath([string]$Bin, [switch]$Remove) {
    $key = [Microsoft.Win32.Registry]::CurrentUser.OpenSubKey('Environment', $true)
    try {
        $old = [string]$key.GetValue('Path', '', 'DoNotExpandEnvironmentNames')
        $entries = @($old -split ';' | Where-Object { $_ -and $_.TrimEnd('\') -ne $Bin })
        if (-not $Remove) { $entries = @($Bin) + $entries }
        $new = $entries -join ';'
        if ($new -ne $old) {
            $key.SetValue('Path', $new, 'ExpandString')
            [Environment]::SetEnvironmentVariable('SCRUM_INSTALLER', $null, 'User') # tells running programs about the change
        }
    } finally { $key.Close() }
}

function Get-ScrumSdk([string]$Version, [string]$Temp) {
    [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
    $releases = if ($env:SCRUM_RELEASES_URL) { $env:SCRUM_RELEASES_URL } else { 'https://github.com/janvanwassenhove/scrum/releases' }
    $base = if ($Version -eq 'latest') { "$releases/latest/download" } else { "$releases/download/v$($Version.TrimStart('v'))" }
    try { Invoke-WebRequest "$base/SHA256SUMS.txt" -OutFile "$Temp\SHA256SUMS.txt" -UseBasicParsing }
    catch { throw "SCRUM IMPEDIMENT: cannot download SCRUM $Version from $base (this installer needs version 2.1.0 or newer). $_" }

    $sums = @{}
    Get-Content "$Temp\SHA256SUMS.txt" | ForEach-Object { $hash, $name = $_ -split '[ *]+', 2; if ($name) { $sums[$name.Trim()] = $hash } }
    $file = 'scrum-windows-x64.zip' # also runs on Windows for ARM
    if (-not [Environment]::Is64BitOperatingSystem -or -not $sums[$file]) { $file = 'scrum-portable.zip' }

    Write-Host "Downloading $file..."
    Invoke-WebRequest "$base/$file" -OutFile "$Temp\$file" -UseBasicParsing
    if (-not $sums[$file] -or (Get-FileHash "$Temp\$file" -Algorithm SHA256).Hash -ne $sums[$file]) {
        throw 'SCRUM IMPEDIMENT: the download is damaged (checksum mismatch). Nothing was changed.'
    }
    Expand-Archive "$Temp\$file" "$Temp\sdk"
    (Get-ChildItem "$Temp\sdk" -Directory | Select-Object -First 1).FullName
}

function Install-Scrum([string]$Dir, [string]$Version, [bool]$NoPath, [bool]$Uninstall, [string]$ScriptFolder) {
    $ErrorActionPreference = 'Stop'
    $ProgressPreference = 'SilentlyContinue' # the progress bar makes downloads very slow in PowerShell 5.1
    $Dir = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Dir).TrimEnd('\')

    if (Test-Path -LiteralPath "$Dir\unins000.exe") {
        throw "SCRUM IMPEDIMENT: SCRUM in $Dir comes from the setup wizard. Remove it in Installed apps, or upgrade it with a newer scrum-setup-windows-x64.exe."
    }
    if ($Uninstall) {
        if (-not (Test-Scrum $Dir)) { throw "SCRUM IMPEDIMENT: there is no SCRUM installation in $Dir. Use -Dir if it is somewhere else." }
        Remove-ScrumFiles $Dir
        if (Get-ChildItem -LiteralPath $Dir -Force) { Write-Host "Kept $Dir, because it contains other files." } else { Remove-Item -LiteralPath $Dir }
        if (-not $NoPath) { Set-ScrumPath "$Dir\bin" -Remove }
        Write-Host "SCRUM is removed. Your settings in $HOME\.scrum are kept."
        return
    }
    if ((Test-Path -LiteralPath $Dir) -and (Get-ChildItem -LiteralPath $Dir -Force) -and -not (Test-Scrum $Dir)) {
        throw "SCRUM IMPEDIMENT: $Dir is not empty and is not a SCRUM installation. Choose another folder with -Dir."
    }

    $temp = Join-Path ([IO.Path]::GetTempPath()) "scrum-$([Guid]::NewGuid())"
    New-Item -ItemType Directory $temp | Out-Null
    try {
        $sdk = if ($ScriptFolder) { Split-Path -Parent $ScriptFolder }
        if (-not $sdk -or -not (Test-Path "$sdk\lib\scrum.jar")) { $sdk = Get-ScrumSdk $Version $temp }

        if (-not (Test-Path "$sdk\runtime")) {
            $java = (cmd /c 'java -version 2>&1') -join ' '
            if ($java -notmatch 'version "(\d+)' -or [int]$Matches[1] -lt 25) {
                throw 'SCRUM IMPEDIMENT: this package has no Java inside. Install Java 25 or newer first: https://adoptium.net'
            }
        }
        $started = & "$sdk\bin\scrum.bat" --version
        if ($LASTEXITCODE -ne 0) { throw 'SCRUM IMPEDIMENT: SCRUM does not start on this computer. Nothing was changed.' }

        if ($sdk -ne $Dir) {
            try { Remove-ScrumFiles $Dir } catch { throw "SCRUM IMPEDIMENT: cannot replace the old version. Close running SCRUM programs and try again. $_" }
            New-Item -ItemType Directory $Dir -Force | Out-Null
            Copy-Item "$sdk\*" $Dir -Recurse -Force
        }
    } finally { Remove-Item -LiteralPath $temp -Recurse -Force -ErrorAction SilentlyContinue }

    if (-not $NoPath) {
        Set-ScrumPath "$Dir\bin"
        $env:Path = "$Dir\bin;$env:Path"
    }
    Write-Host ''
    Write-Host $started[0] -ForegroundColor Green
    Write-Host "Installed in $Dir"
    Write-Host "Try it:  scrum `"$Dir\examples\HelloWorld.scrum`""
    if (-not $NoPath) { Write-Host 'Terminals that are already open need a restart to find the scrum command.' }
}

Install-Scrum $Dir $Version $NoPath $Uninstall $PSScriptRoot
