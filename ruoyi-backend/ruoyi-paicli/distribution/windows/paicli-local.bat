@echo off
setlocal
where pwsh >nul 2>nul
if errorlevel 1 (
  echo PowerShell 7 is required. Run paicli-local.ps1 with an approved PowerShell environment. 1>&2
  exit /b 2
)
pwsh -NoProfile -File "%~dp0paicli-local.ps1" %*
exit /b %errorlevel%
