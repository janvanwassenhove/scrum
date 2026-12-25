# Installs, upgrades, runs and removes SCRUM with the setup wizard. Only for a computer that may be changed, such as
# the one of the GitHub workflow: it refuses when SCRUM is already installed.
param([string]$Setup = 'target\release\scrum-setup-windows-x64.exe')
$ErrorActionPreference = 'Stop'
$dir = "$env:LOCALAPPDATA\Programs\SCRUM"
if (Test-Path $dir) { throw "$dir already exists. This test is not for a computer that is in use." }

function Get-UserPath { (Get-Item 'HKCU:\Environment').GetValue('Path', '', 'DoNotExpandEnvironmentNames') }
function Assert([bool]$Condition, [string]$What) { if (-not $Condition) { throw "NOT DONE: $What" }; Write-Host "DONE: $What" }
function Start-Installer([string]$File, [string[]]$Options) {
    (Start-Process $File (@('/VERYSILENT', '/SUPPRESSMSGBOXES', '/NORESTART') + $Options) -Wait -PassThru).ExitCode
}
$before = Get-UserPath
$info = (Get-Item $Setup).VersionInfo # a signature needs these
Assert ($info.ProductName.Trim() -eq 'SCRUM' -and $info.ProductVersion.Trim() -match '^\d+\.\d+\.\d+') "it says what it is: $($info.ProductName.Trim()) $($info.ProductVersion.Trim())"
$log = Join-Path ([IO.Path]::GetTempPath()) 'scrum-setup.log'

$full = Join-Path ([IO.Path]::GetTempPath()) 'not scrum'
New-Item -ItemType Directory "$full\docs" -Force | Out-Null
Set-Content "$full\docs\mine.txt" 'mine'
Assert ((Start-Installer $Setup '/CURRENTUSER', "/DIR=`"$full`"") -ne 0) 'it refuses a folder with other files'
Assert (Test-Path "$full\docs\mine.txt") 'and those files are still there'

if ((Start-Installer $Setup '/CURRENTUSER', "/LOG=`"$log`"") -ne 0) { Get-Content $log -Tail 40; throw 'The setup failed' }
Assert ((& "$dir\bin\scrum.bat" development\examples\HelloWorld.scrum) -match 'Hello') 'an example runs'
Assert (((Get-UserPath) -split ';')[0] -eq "$dir\bin") 'scrum is on the PATH'

$command = (Get-Item 'HKCU:\Software\Classes\SCRUM.Program\shell\open\command').GetValue('')
Assert ((Get-Item 'HKCU:\Software\Classes\.scrum').GetValue('') -eq 'SCRUM.Program') '.scrum files belong to SCRUM'
$program = Join-Path ([IO.Path]::GetTempPath()) 'double click & test.scrum'
Set-Content $program 'SAY "from a double click"'
# Runs exactly what Windows runs. The empty input ends the pause.
$temp = [IO.Path]::GetTempPath()
Set-Content "$temp\empty.txt" $null
Assert ($command -match '^"([^"]+)" (.*)$') 'the command is complete'
Start-Process $Matches[1] $Matches[2].Replace('%1', $program) -Wait -NoNewWindow -RedirectStandardInput "$temp\empty.txt" -RedirectStandardOutput "$temp\output.txt"
Assert ((Get-Content "$temp\output.txt" -Raw) -match 'from a double click') 'a double click runs the program'

Set-Content "$dir\mine.txt" 'mine'
Set-Content "$dir\lib\old.jar" 'from an older version'
Assert ((Start-Installer $Setup '/CURRENTUSER') -eq 0) 'installing again upgrades or repairs'
Assert (-not (Test-Path "$dir\lib\old.jar")) 'and removes what the old version left'
Assert (@((Get-UserPath) -split ';' | Where-Object { $_ -eq "$dir\bin" }).Count -eq 1) 'and scrum is on the PATH once'
Assert ((& "$dir\bin\scrum.bat" --version)[0] -match 'SCRUM') 'and it starts'

$entry = Get-ItemProperty 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\*' | Where-Object { $_.PSObject.Properties['DisplayName'] -and $_.DisplayName -like 'SCRUM *' }
Assert ($null -ne $entry) 'it is in "Installed apps"'
Start-Installer $entry.UninstallString.Trim('"') @() | Out-Null
for ($i = 0; $i -lt 30 -and (Test-Path "$dir\bin"); $i++) { Start-Sleep 1 } # the uninstaller continues in a copy of itself
Assert (-not (Test-Path "$dir\bin")) 'it can be removed'
Assert (Test-Path "$dir\mine.txt") 'and other files stay'
if ((Get-UserPath) -ne $before) { Write-Host "before: $before`nafter:  $(Get-UserPath)" }
Assert ((Get-UserPath) -eq $before) 'and the PATH is as before'
Assert (-not (Test-Path 'HKCU:\Software\Classes\SCRUM.Program')) 'and .scrum files are free again'
