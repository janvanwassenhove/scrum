@echo off
REM Removes this SCRUM installation. "(goto)" ends this file first, because it is deleted by what follows.
(goto) 2>nul & powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0install.ps1" -Uninstall -Dir "%~dp0.." %*
