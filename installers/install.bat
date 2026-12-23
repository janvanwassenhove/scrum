@echo off
REM Double-click to install SCRUM. Options are passed on, for example: install.bat -Dir D:\scrum
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0install.ps1" %*
set "RESULT=%ERRORLEVEL%"
REM Keep the window open when this was started with a double-click.
echo %CMDCMDLINE% | findstr /i /c:"%~nx0" >nul && pause
exit /b %RESULT%
