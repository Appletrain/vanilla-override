@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\gradle-once.ps1" build
exit /b %errorlevel%
