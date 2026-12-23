@echo off
setlocal
REM Runs a SCRUM program. Installed as bin\scrum.bat; also works from the development folder.
for %%i in ("%~dp0..") do set "SCRUM_HOME=%%~fi"
set "SCRUM_JAR=%SCRUM_HOME%\lib\scrum.jar"
if exist "%~dp0scrum.jar" (
    set "SCRUM_HOME=%~dp0."
    set "SCRUM_JAR=%~dp0scrum.jar"
)
if not exist "%SCRUM_JAR%" (
    echo SCRUM is incomplete: %SCRUM_JAR% is missing. Install it again, or run "mvn package" in a source checkout. 1>&2
    exit /b 1
)

REM Prefer the Java that ships with SCRUM, then java on the PATH, then JAVA_HOME.
set "SCRUM_JAVA=%SCRUM_HOME%\runtime\bin\java.exe"
if exist "%SCRUM_JAVA%" goto run
set "SCRUM_JAVA=java"
where java >nul 2>&1 && goto run
set "SCRUM_JAVA=%JAVA_HOME%\bin\java.exe"
if exist "%SCRUM_JAVA%" goto run
echo SCRUM needs Java 25 or newer: https://adoptium.net 1>&2
exit /b 1

:run
"%SCRUM_JAVA%" -jar "%SCRUM_JAR%" %*
exit /b %ERRORLEVEL%
