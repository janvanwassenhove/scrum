@echo off
setlocal
REM Releases a new SCRUM version: release.bat 2.2.0
REM Pushing the tag starts .github\workflows\release.yml, which builds and publishes everything. The Mac package follows by itself.
cd /d "%~dp0"
set "VERSION=%~1"
if "%VERSION%"=="" set /p "VERSION=Version (for example 2.2.0): "
echo %VERSION%| findstr /r /x "[0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]* [0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*-[a-z0-9.]*" >nul || (echo Not a version: %VERSION%& exit /b 1)

for /f %%b in ('git branch --show-current') do if not "%%b"=="master" (echo Releases are made from master, not from %%b.& exit /b 1)
git diff --quiet HEAD || (echo Commit or stash your changes first.& exit /b 1)
git rev-parse -q --verify "refs/tags/v%VERSION%" >nul && (echo Tag v%VERSION% already exists.& exit /b 1)

call mvn -q -B versions:set -DnewVersion=%VERSION% -DgenerateBackupPoms=false || exit /b 1
call mvn -B clean verify || (echo Build failed. Undo the version with: git checkout pom.xml& exit /b 1)

git diff --quiet HEAD || git commit -m "Release %VERSION%" pom.xml || exit /b 1
git tag -a "v%VERSION%" -m "SCRUM %VERSION%" || exit /b 1

set /p "PUSH=Push and publish v%VERSION%? (y/N) "
if /i not "%PUSH%"=="y" (echo Not pushed. Publish later with: git push origin master v%VERSION%& exit /b 0)
git push origin master "v%VERSION%" || exit /b 1
echo Follow the release on https://github.com/janvanwassenhove/scrum/actions
