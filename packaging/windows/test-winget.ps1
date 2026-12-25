# Installs, runs and removes a published release with winget, from its manifest. Needs administrator rights. Only for a
# computer that may be changed, such as the one of the GitHub workflow.
param([Parameter(Mandatory)][string]$Manifest)
$ErrorActionPreference = 'Stop'
$dir = "$env:LOCALAPPDATA\Programs\SCRUM"
if (Test-Path $dir) { throw "$dir already exists. This test is not for a computer that is in use." }

function Invoke-Winget {
    winget @args --disable-interactivity
    # The second code only means warnings: an older winget does not know the newest manifest version.
    if ($LASTEXITCODE -notin 0, -1978335192) { throw "winget $($args[0]) failed: $LASTEXITCODE" }
}
Invoke-Winget validate --manifest $Manifest
Invoke-Winget settings --enable LocalManifestFiles
$watch = Start-Job { Start-Sleep 25
  Get-CimInstance Win32_Process | Where-Object { $_.Name -match 'setup|scrum|smartscreen|consent|winget|WindowsPackage|cmd' } | ForEach-Object { "$($_.ProcessId) <$($_.ParentProcessId) $($_.Name) :: $($_.CommandLine)" }
  Get-Process | Where-Object MainWindowTitle | ForEach-Object { "WINDOW $($_.Name): $($_.MainWindowTitle)" }
  Get-ChildItem $env:TEMP -Recurse -Filter '*SCRUM*' -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName; Get-Content $_.FullName -Stream Zone.Identifier -ErrorAction SilentlyContinue; if ($_.Extension -eq '.log') { Get-Content $_.FullName -Tail 40 } }
  Test-Path "$env:LOCALAPPDATA\Programs\SCRUM\bin"
  Get-Process winget, scrum-setup* -ErrorAction SilentlyContinue | Stop-Process -Force
}
try { Invoke-Winget install --manifest $Manifest --scope user --silent --accept-package-agreements --accept-source-agreements } finally { Receive-Job $watch -Wait }
& "$dir\bin\scrum.bat" --test development\examples\Invoice.scrum
if ($LASTEXITCODE -ne 0) { throw 'SCRUM does not work after the installation' }
Invoke-Winget uninstall --manifest $Manifest --silent
for ($i = 0; $i -lt 30 -and (Test-Path "$dir\bin"); $i++) { Start-Sleep 1 }
if (Test-Path "$dir\bin") { throw 'winget did not remove SCRUM' }
Write-Host 'winget works'
