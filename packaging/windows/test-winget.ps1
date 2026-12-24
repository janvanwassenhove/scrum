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
Invoke-Winget install --manifest $Manifest --scope user --silent --accept-package-agreements --accept-source-agreements
& "$dir\bin\scrum.bat" --test development\examples\Invoice.scrum
if ($LASTEXITCODE -ne 0) { throw 'SCRUM does not work after the installation' }
Invoke-Winget uninstall --manifest $Manifest --silent
for ($i = 0; $i -lt 30 -and (Test-Path "$dir\bin"); $i++) { Start-Sleep 1 }
if (Test-Path "$dir\bin") { throw 'winget did not remove SCRUM' }
Write-Host 'winget works'
