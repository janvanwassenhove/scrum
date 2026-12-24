# Makes the setup wizard from the bundle: target\release\scrum-setup-windows-x64.exe
# Needs Inno Setup 6.3 or newer: winget install JRSoftware.InnoSetup
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$sdk = Get-ChildItem "$root\target\bundle" -Directory -Filter 'scrum-*' | Select-Object -First 1
if (-not $sdk) { throw 'Run "mvn package" and "packaging/bundle.sh windows-x64" first' }
$version = $sdk.Name -replace '^scrum-', ''

$places = "${env:ProgramFiles(x86)}\Inno Setup 6", "$env:ProgramFiles\Inno Setup 6", "$env:LOCALAPPDATA\Programs\Inno Setup 6"
$compiler = $places | ForEach-Object { "$_\ISCC.exe" } | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $compiler) { throw 'Inno Setup 6 is not installed: winget install JRSoftware.InnoSetup' }

& $compiler /Qp "/DAppVersion=$version" "/DNumericVersion=$(($version -split '-')[0])" "/DSdk=$($sdk.FullName)" `
    "/DOutput=$root\target\release" "$PSScriptRoot\setup.iss"
if ($LASTEXITCODE -ne 0) { throw 'The setup wizard is not made' }
Get-Item "$root\target\release\scrum-setup-windows-x64.exe"
