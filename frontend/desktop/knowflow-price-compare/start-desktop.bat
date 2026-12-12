@echo off
setlocal
cd /d "%~dp0"

set "APP_EXE=%~dp0dist-app\win-unpacked\Yu Price Compare Desktop.exe"

if not exist "%APP_EXE%" (
  echo Desktop exe not found.
  echo Please run: npm.cmd install ^&^& npm.cmd run pack:win
  pause
  exit /b 1
)

start "Yu Price Compare Desktop" "%APP_EXE%"

echo Yu Price Compare Desktop is starting.
echo Local API: http://127.0.0.1:17388/api/health
endlocal
